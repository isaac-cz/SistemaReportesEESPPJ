package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Navegacion;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Tablas;
import org.eesppj.sistemareportesapp.ui.VistaModulo;

import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.ProveedorDAO;
import org.eesppj.sistemareportesapp.model.Proveedor;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class ProveedorController implements Initializable, VistaModulo {

    @FXML private VBox rootPane;
    @FXML private VBox editorFormulario;
    @FXML private TextField txtRuc, txtSenores, txtDireccion, txtCiudad, txtTelefono, txtBuscador;
    @FXML private TableView<Proveedor> tablaProveedores;
    @FXML private TableColumn<Proveedor, Number> colId;
    @FXML private TableColumn<Proveedor, String> colRuc, colSenores, colDireccion, colCiudad, colTelefono;

    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private ObservableList<Proveedor> listaProveedores = FXCollections.observableArrayList();
    private Proveedor proveedorSeleccionado;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colId.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getId()));
        colRuc.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRuc()));
        colSenores.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getSenores()));
        colDireccion.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDireccion()));
        colCiudad.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCiudad() != null ? cellData.getValue().getCiudad() : ""));
        colTelefono.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTelefono()));

        cargarDatos();
        configurarBuscadorEnVivo();
        Paginador.instalar(tablaProveedores);
        Tablas.preparar(tablaProveedores);

        // Asegurar maximizado adaptable al abrir
        Platform.runLater(() -> {
            if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getWindow() != null) {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setMaximized(true);
            }
        });
    }

    private void cargarDatos() {
        listaProveedores.setAll(proveedorDAO.obtenerTodos());
        tablaProveedores.setItems(listaProveedores);
    }

    private void configurarBuscadorEnVivo() {
        if (txtBuscador != null) {
            txtBuscador.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    tablaProveedores.setItems(listaProveedores);
                } else {
                    String filtro = newVal.trim().toLowerCase();
                    tablaProveedores.setItems(listaProveedores.filtered(p ->
                            (p.getRuc() != null && p.getRuc().toLowerCase().contains(filtro)) ||
                                    (p.getSenores() != null && p.getSenores().toLowerCase().contains(filtro)) ||
                                    (p.getDireccion() != null && p.getDireccion().toLowerCase().contains(filtro)) ||
                                    (p.getTelefono() != null && p.getTelefono().toLowerCase().contains(filtro))
                    ));
                }
            });
        }
    }

    @FXML
    void seleccionarProveedor(MouseEvent event) {
        proveedorSeleccionado = tablaProveedores.getSelectionModel().getSelectedItem();
        if (proveedorSeleccionado != null) {
            txtRuc.setText(proveedorSeleccionado.getRuc());
            txtSenores.setText(proveedorSeleccionado.getSenores());
            txtDireccion.setText(proveedorSeleccionado.getDireccion() != null ? proveedorSeleccionado.getDireccion() : "");
            if (txtCiudad != null) txtCiudad.setText(proveedorSeleccionado.getCiudad() != null ? proveedorSeleccionado.getCiudad() : "");
            txtTelefono.setText(proveedorSeleccionado.getTelefono() != null ? proveedorSeleccionado.getTelefono() : "");
        }
            if (tablaProveedores.getSelectionModel().getSelectedItem() != null) mostrarFormulario();
    }

    @FXML
    void guardar(ActionEvent event) {
        try { guardarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo completar la operación del proveedor", e); }
    }

    private void guardarValidado(ActionEvent event) {
        String ruc = org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(txtRuc.getText());
        String senores = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtSenores.getText()).toUpperCase();
        String direccion = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDireccion.getText()).toUpperCase();

        String ciudad = (txtCiudad != null) ? org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()) : "Puno / San Román / Juliaca";

        String telefono = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtTelefono.getText());

        if (ruc.isEmpty() || senores.isEmpty()) {
            mostrarAlerta("Advertencia", "El RUC y Razón Social / Señor(es) son obligatorios.", Alert.AlertType.WARNING);
            return;
        }

        if (proveedorSeleccionado == null) {
            // INSERTAR NUEVO
            Proveedor nuevo = new Proveedor(0, ruc, senores, direccion, ciudad, telefono);
            if (proveedorDAO.insertar(nuevo)) {
                mostrarAlerta("Éxito", "Proveedor registrado correctamente.", Alert.AlertType.INFORMATION);
                limpiar(null);
                cargarDatos();
                Navegacion.cerrarFormulario();
            } else {
                mostrarAlerta("Error", "No se pudo guardar. Verifique que el RUC no esté duplicado.", Alert.AlertType.ERROR);
            }
        } else {
            // ACTUALIZAR EXISTENTE
            proveedorSeleccionado.setRuc(ruc);
            proveedorSeleccionado.setSenores(senores);
            proveedorSeleccionado.setDireccion(direccion);
            proveedorSeleccionado.setCiudad(ciudad);
            proveedorSeleccionado.setTelefono(telefono);

            if (proveedorDAO.actualizar(proveedorSeleccionado)) {
                mostrarAlerta("Éxito", "Proveedor actualizado correctamente.", Alert.AlertType.INFORMATION);
                limpiar(null);
                cargarDatos();
                Navegacion.cerrarFormulario();
            } else {
                mostrarAlerta("Error", "No se pudo actualizar el registro.", Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    void actualizar(ActionEvent event) {
        guardar(event);
    }

    @FXML
    void eliminar(ActionEvent event) {
        try { eliminarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo completar la operación del proveedor", e); }
    }

    private void eliminarValidado(ActionEvent event) {
        if (proveedorSeleccionado == null) {
            mostrarAlerta("Atención", "Debe seleccionar un proveedor de la tabla para eliminarlo.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar Eliminación");
        confirm.setHeaderText("¿Está seguro de eliminar a " + proveedorSeleccionado.getSenores() + "?");
        confirm.setContentText("Esta acción no se puede deshacer.");

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (proveedorDAO.eliminar(proveedorSeleccionado.getId())) {
                mostrarAlerta("Éxito", "Proveedor eliminado correctamente.", Alert.AlertType.INFORMATION);
                limpiar(null);
                cargarDatos();
                Navegacion.cerrarFormulario();
            } else {
                mostrarAlerta("Error", "No se pudo eliminar el proveedor. Podría tener órdenes vinculadas.", Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    void limpiar(ActionEvent event) {
        txtRuc.clear();
        txtSenores.clear();
        txtDireccion.clear();
        if (txtCiudad != null) txtCiudad.clear();
        txtTelefono.clear();
        if (txtBuscador != null) txtBuscador.clear();
        proveedorSeleccionado = null;
        tablaProveedores.getSelectionModel().clearSelection();
    }

    // ================== NAVEGACIÓN AL MENÚ PRINCIPAL ==================
    @FXML
    public void regresarAlMenuPrincipal(ActionEvent event) {
        try {
            limpiar(null); // <-- CAMBIAR AQUÍ (antes decía limpiarFormularioCompleto())

            Stage stage = null;
            if (event != null && event.getSource() instanceof javafx.scene.Node) {
                stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            } else if (rootPane != null && rootPane.getScene() != null) {
                stage = (Stage) rootPane.getScene().getWindow();
            }

            if (stage == null) return;

            if (Navegacion.dashboard()) return;

            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/hello-view.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/hello-view.fxml");

            if (menuUrl != null) {
                Parent rootMenu = FXMLLoader.load(menuUrl);
                Scene escenaActual = stage.getScene();
                if (escenaActual != null) {
                    escenaActual.setRoot(rootMenu);
                } else {
                    stage.setScene(new Scene(rootMenu));
                }

                stage.setTitle("Sistema de Reportes - Menú Principal");
                stage.setMaximized(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo volver al menú principal: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    @FXML private void abrirFormulario(ActionEvent event) { limpiar(null); mostrarFormulario(); }
    private void mostrarFormulario() { Navegacion.formulario(editorFormulario, "Datos del proveedor"); }
    @Override public void alSalir() { limpiar(null); }
    @FXML private void exportarExcel() {
        org.eesppj.sistemareportesapp.ui.ExportacionExcel.modulo(
            org.eesppj.sistemareportesapp.ui.ExportacionExcel.Modulo.PROVEEDORES);
    }
}
