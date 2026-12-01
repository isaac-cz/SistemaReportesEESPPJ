package org.eesppj.sistemareportesapp.controller;

import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Notification;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.Duration;
import org.eesppj.sistemareportesapp.ui.*;
import org.eesppj.sistemareportesapp.util.SesionActual;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Contenedor de interfaz. Los módulos mantienen sus DAO y operaciones originales. */
public class MainController {
    @FXML private StackPane raiz, contenido;
    @FXML private VBox sidebar, marcaTextos, navegadores, notificaciones;
    @FXML private ToggleGroup menu;
    @FXML private Label lblPeriodoActual;
    @FXML private Button btnTema, btnContraer, btnSalir;
    @FXML private ModalPane modalPanel;
    private final Map<String, Vista> cache = new HashMap<>();
    private Vista actual;
    private String recursoActual;
    private boolean compacto;
    private record Vista(Parent nodo, Object controlador) { }
    private static final String RUTA = "/org/eesppj/sistemareportesapp/";

    @FXML private void initialize() {
        Navegacion.registrar(this);
        actualizarPeriodo();
        menu.getToggles().forEach(toggle -> {
            ToggleButton boton = (ToggleButton) toggle;
            boton.getProperties().put("texto", boton.getText());
            boton.setTooltip(new Tooltip(boton.getText()));
            boton.setOnAction(e -> abrir(boton.getUserData().toString(), boton.getProperties().get("texto").toString()));
        });
        if (SesionActual.haySesionActiva()) abrir("menu-principal.fxml", "Dashboard");
    }

    public void actualizarPeriodo() {
        String nombre=new org.eesppj.sistemareportesapp.dao.PeriodoDAO().activo().toString();
        lblPeriodoActual.setText(nombre);lblPeriodoActual.setTooltip(new Tooltip(nombre));
        lblPeriodoActual.setVisible(!compacto);lblPeriodoActual.setManaged(!compacto);
    }

    public Window ventana() { return raiz.getScene() == null ? null : raiz.getScene().getWindow(); }

    public void abrir(String recurso, String titulo) {
        if (!SesionActual.haySesionActiva()) return;
        String nombre = recurso.substring(recurso.lastIndexOf('/') + 1);
        if (nombre.equals("crud-inventario.fxml")) nombre = "inventarios.fxml";
        try {
            if (nombre.equals(recursoActual)) {
                if (actual.controlador() instanceof Refrescable vista) vista.refrescar();
                seleccionar(nombre); return;
            }
            // Solo el dashboard se conserva. Rehacer formularios mantiene su ciclo original.
            Vista siguiente = cache.get(nombre);
            if (siguiente == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(RUTA + nombre));
                siguiente = new Vista(loader.load(), loader.getController());
                if (nombre.equals("menu-principal.fxml")) cache.put(nombre, siguiente);
            } else if (siguiente.controlador() instanceof Refrescable vista) vista.refrescar();
            if (actual != null && actual.controlador() instanceof VistaModulo modulo) modulo.alSalir();
            cerrarFormulario();
            actual = siguiente; recursoActual = nombre;
            contenido.getChildren().setAll(actual.nodo());
            seleccionar(nombre);
            if (ventana() instanceof javafx.stage.Stage stage) stage.setTitle("Sistema de Reportes · " + titulo);
            FadeTransition entrada = new FadeTransition(Duration.millis(240), actual.nodo());
            entrada.setFromValue(0); entrada.setToValue(1); entrada.play();
        } catch (IOException | RuntimeException error) {
            error.printStackTrace();
            seleccionar(recursoActual);
            Alert alerta = Dialogos.alerta(Alert.AlertType.ERROR);
            alerta.setTitle("No se pudo abrir el módulo"); alerta.setHeaderText(titulo);
            alerta.setContentText(org.eesppj.sistemareportesapp.ui.Errores.mensaje(error)); alerta.showAndWait();
        }
    }

    private void seleccionar(String recurso) {
        menu.getToggles().stream().filter(t -> recurso != null && recurso.equals(((ToggleButton)t).getUserData()))
                .findFirst().ifPresent(menu::selectToggle);
    }

    @FXML private void cambiarTema() {
        boolean oscuro = Apariencia.alternarTema();
        btnTema.setText(compacto ? "" : oscuro ? "Modo claro" : "Modo oscuro");
        btnTema.setGraphic(new FontIcon(oscuro ? "fth-sun" : "fth-moon"));
    }

    @FXML private void contraerMenu() {
        compacto = !compacto;
        double ancho = compacto ? 76 : 248;
        Timeline transicion = new Timeline(new KeyFrame(Duration.millis(260),
                new KeyValue(sidebar.prefWidthProperty(), ancho, Interpolator.EASE_BOTH),
                new KeyValue(sidebar.minWidthProperty(), ancho, Interpolator.EASE_BOTH)));
        actualizarPeriodo();
        marcaTextos.setVisible(!compacto); marcaTextos.setManaged(!compacto);
        navegadores.getChildren().stream().filter(n -> n instanceof Label).forEach(n -> {
            n.setVisible(!compacto); n.setManaged(!compacto);
        });
        menu.getToggles().forEach(t -> {
            ToggleButton boton = (ToggleButton)t;
            boton.setText(compacto ? "" : boton.getProperties().get("texto").toString());
            boton.setAlignment(compacto ? Pos.CENTER : Pos.CENTER_LEFT);
        });
        btnContraer.setText(compacto ? "" : "Contraer menú");
        btnContraer.setGraphic(new FontIcon(compacto ? "fth-chevrons-right" : "fth-chevrons-left"));
        btnTema.setText(compacto ? "" : "Cambiar tema");
        btnSalir.setText(compacto ? "" : "Salir del sistema");
        btnSalir.setTooltip(new Tooltip("Salir del sistema"));
        transicion.play();
    }

    @FXML private void salir() {
        Vista dashboard = cache.get("menu-principal.fxml");
        if (dashboard != null) ((MenuController)dashboard.controlador()).cerrarAplicacion(null);
    }

    public void formulario(Node editor, String titulo) {
        if (modalPanel.isDisplay()) return;
        Label encabezado = new Label(titulo); encabezado.getStyleClass().add("page-title");
        Button cerrar = new Button(null, new FontIcon("fth-x")); cerrar.setAccessibleText("Cerrar formulario");
        cerrar.setTooltip(new Tooltip("Cerrar formulario")); cerrar.setOnAction(e -> cerrarFormulario());
        Region espacio = new Region(); HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox cabecera = new HBox(12, encabezado, espacio, cerrar); cabecera.setAlignment(Pos.CENTER_LEFT);
        ScrollPane scroll = new ScrollPane(editor); scroll.setFitToWidth(true); scroll.getStyleClass().add("page-scroll");
        VBox panel = new VBox(20, cabecera, scroll); VBox.setVgrow(scroll, Priority.ALWAYS);
        panel.getStyleClass().add("drawer"); panel.setPrefWidth(640); panel.setMaxWidth(640);
        panel.setMaxHeight(Double.MAX_VALUE);
        modalPanel.setAlignment(Pos.TOP_RIGHT); modalPanel.setPersistent(true);
        modalPanel.usePredefinedTransitionFactories(Side.RIGHT, Duration.millis(320), Duration.millis(220));
        modalPanel.show(panel);
        modalPanel.displayProperty().addListener(new javafx.beans.value.ChangeListener<>() {
            @Override public void changed(javafx.beans.value.ObservableValue<? extends Boolean> obs, Boolean old, Boolean visible) {
                if (!visible) {
                    scroll.setContent(null); modalPanel.displayProperty().removeListener(this);
                }
            }
        });
    }

    public void cerrarFormulario() { modalPanel.hide(true); }

    public void aviso(String mensaje) {
        Notification aviso = new Notification(mensaje, new FontIcon("fth-check-circle"));
        aviso.getStyleClass().addAll("success", "toast"); aviso.setMaxWidth(380); aviso.setPrefWidth(380);
        aviso.setOnClose(e -> notificaciones.getChildren().remove(aviso));
        notificaciones.getChildren().add(aviso);
        PauseTransition tiempo = new PauseTransition(Duration.seconds(4));
        tiempo.setOnFinished(e -> notificaciones.getChildren().remove(aviso)); tiempo.play();
    }
}
