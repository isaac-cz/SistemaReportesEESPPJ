package org.eesppj.sistemareportesapp.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import org.eesppj.sistemareportesapp.dao.EncargosDAO;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.*;
import org.eesppj.sistemareportesapp.ui.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Gestión de encargos internos y rendición por actividad.
 */
public class EncargosInternosController {

    @FXML private VBox rootPane;
    @FXML private VBox gastosPanel;

    @FXML private ComboBox<EncargoInterno> cbEncargo;
    @FXML private ComboBox<String> cbEstado;

    @FXML private TextField txtBuscarEncargo;
    @FXML private TextField txtBuscarGasto;

    @FXML private Label lblResponsable;
    @FXML private Label lblActividad;
    @FXML private Label lblFecha;
    @FXML private Label lblEstado;
    @FXML private Label lblRecibido;
    @FXML private Label lblGasto;
    @FXML private Label lblSaldo;
    @FXML private Label lblDJ;
    @FXML private Label lblMensaje;

    @FXML private TableView<EncargoGasto> tablaGastos;

    @FXML private TableColumn<EncargoGasto, String> colItem;
    @FXML private TableColumn<EncargoGasto, String> colTipoGasto;
    @FXML private TableColumn<EncargoGasto, String> colComprobante;
    @FXML private TableColumn<EncargoGasto, String> colFecha;
    @FXML private TableColumn<EncargoGasto, String> colProveedor;
    @FXML private TableColumn<EncargoGasto, String> colDescripcion;
    @FXML private TableColumn<EncargoGasto, String> colObservaciones;
    @FXML private TableColumn<EncargoGasto, String> colImporte;
    @FXML private TableColumn<EncargoGasto, String> colSituacion;

    @FXML private Button btnRegistrar;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminar;
    @FXML private Button btnDatos;
    @FXML private Button btnEstado;
    @FXML private Button btnPDF;
    @FXML private Button btnExcel;

    private EncargosDAO dao;
    private List<EncargoInterno> encargos = List.of();
    private EncargoRendicion actual;
    private boolean refrescando;

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    public void initialize() {

        colItem.setCellValueFactory(c ->
                new SimpleStringProperty(
                        actual == null
                                ? ""
                                : Integer.toString(
                                actual.gastos().indexOf(c.getValue()) + 1
                        )
                )
        );

        colTipoGasto.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().tipoGasto())
        );

        colComprobante.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().documentoCompleto())
        );

        colFecha.setCellValueFactory(c ->
                new SimpleStringProperty(
                        FECHA.format(c.getValue().fecha())
                )
        );

        colProveedor.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().proveedor())
        );

        colDescripcion.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().descripcion())
        );

        colObservaciones.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().observaciones())
        );

        colImporte.setCellValueFactory(c ->
                new SimpleStringProperty(
                        EncargoImportes.soles(c.getValue().importe())
                )
        );

        colSituacion.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().situacion())
        );

        colItem.setComparator(
                Comparator.comparingInt(Integer::parseInt)
        );

        colFecha.setComparator(
                Comparator.comparing(s -> LocalDate.parse(s, FECHA))
        );

        colImporte.setComparator(
                Comparator.comparingLong(s ->
                        EncargoImportes.leer(s.replace("S/ ", ""))
                )
        );

        for (var columna : List.of(
                colTipoGasto,
                colComprobante,
                colProveedor,
                colDescripcion,
                colObservaciones,
                colSituacion
        )) {
            columna.setCellFactory(c ->
                    new TableCell<EncargoGasto, String>() {
                        @Override
                        protected void updateItem(
                                String valor,
                                boolean vacio
                        ) {
                            super.updateItem(valor, vacio);

                            setText(vacio ? null : valor);

                            setTooltip(
                                    vacio || valor == null || valor.isBlank()
                                            ? null
                                            : new Tooltip(valor)
                            );
                        }
                    }
            );
        }

        Tablas.paginar(tablaGastos, gastosPanel);

        cbEstado.getItems().setAll(
                "Todos",
                "Abiertos",
                "Cerrados"
        );
        cbEstado.setValue("Todos");

        cbEstado.valueProperty().addListener(
                (o, anterior, nuevo) -> filtrarEncargos()
        );

        txtBuscarEncargo.textProperty().addListener(
                (o, anterior, nuevo) -> filtrarEncargos()
        );

        txtBuscarGasto.textProperty().addListener(
                (o, anterior, nuevo) -> filtrarGastos()
        );

        cbEncargo.valueProperty().addListener(
                (o, anterior, nuevo) -> {
                    if (!refrescando) {
                        cargarSeleccion();
                    }
                }
        );

        tablaGastos.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, anterior, nuevo) -> actualizarBotones()
                );

        tablaGastos.setOnMouseClicked(evento -> {
            if (evento.getClickCount() == 2
                    && actual != null
                    && actual.encargo().abierto()
                    && tablaGastos.getSelectionModel()
                    .getSelectedItem() != null) {
                editarGasto();
            }
        });

        try {
            dao = new EncargosDAO();
            recargar(0);
        } catch (Exception e) {
            error(e);
        }

        actualizarBotones();
    }

    public void recargar(long preferido) {
        try {
            encargos = dao.listar();

            long id = preferido != 0
                    ? preferido
                    : cbEncargo.getValue() == null
                    ? 0
                    : cbEncargo.getValue().id();

            refrescando = true;

            cbEncargo.getItems().setAll(listaFiltrada());

            EncargoInterno seleccionado =
                    cbEncargo.getItems().stream()
                            .filter(e -> e.id() == id)
                            .findFirst()
                            .orElse(
                                    cbEncargo.getItems().isEmpty()
                                            ? null
                                            : cbEncargo.getItems().get(0)
                            );

            cbEncargo.setValue(seleccionado);

            refrescando = false;
            cargarSeleccion();

        } catch (Exception e) {
            refrescando = false;
            error(e);
        }
    }

    private List<EncargoInterno> listaFiltrada() {
        String consulta = txtBuscarEncargo.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        return encargos.stream()
                .filter(e ->
                        (
                                e.toString() + " "
                                        + e.responsable() + " "
                                        + e.documento()
                        ).toLowerCase(Locale.ROOT).contains(consulta)
                )
                .filter(e ->
                        "Todos".equals(cbEstado.getValue())
                                || e.abierto()
                                == "Abiertos".equals(cbEstado.getValue())
                )
                .toList();
    }

    private void filtrarEncargos() {
        if (dao != null) {
            recargar(0);
        }
    }

    private void cargarSeleccion() {
        try {
            EncargoInterno seleccionado = cbEncargo.getValue();

            actual = seleccionado == null
                    ? null
                    : dao.rendicion(seleccionado.id());

            if (actual == null) {

                lblActividad.setText(
                        "Seleccione un encargo o abra uno nuevo por actividad."
                );
                lblResponsable.setText("—");
                lblFecha.setText("Fecha de actividad: —");

                lblEstado.setText("SIN ENCARGO");
                Tema.estado(lblEstado, "");

                lblRecibido.setText("S/ 0.00");
                lblGasto.setText("S/ 0.00");
                lblSaldo.setText("S/ 0.00");

                // Una sola línea, sin información adicional.
                lblDJ.setText("RECOMENDACIÓN 10 % del monto: S/ 0.00 DJ");

            } else {

                EncargoInterno encargo = actual.encargo();

                lblActividad.setText(encargo.actividad());

                lblResponsable.setText(
                        encargo.responsable()
                                + " · DNI " + encargo.dni()
                                + " · " + encargo.cargo()
                );

                lblFecha.setText(
                        "Actividad: " + FECHA.format(encargo.fechaActividad())
                                + " · Rendición: "
                                + FECHA.format(encargo.fechaRendicion())
                                + (
                                encargo.documento().isBlank()
                                        ? ""
                                        : " · " + encargo.documento()
                        )
                );

                lblEstado.setText(encargo.estado());

                Tema.estado(
                        lblEstado,
                        encargo.abierto() ? "exito" : "advertencia"
                );

                lblRecibido.setText(
                        EncargoImportes.soles(encargo.recibido())
                );

                lblGasto.setText(
                        EncargoImportes.soles(actual.totalGasto())
                );

                lblSaldo.setText(
                        EncargoImportes.soles(actual.saldo())
                );

// Referencia del 10 % del monto recibido.
                lblDJ.setText(
                        "RECOMENDACIÓN 10 % del monto: "
                                + EncargoImportes.soles(actual.limiteDJ()) + " DJ"
                );
            }

            lblDJ.setTooltip(null);

            filtrarGastos();
            actualizarBotones();

        } catch (Exception e) {
            error(e);
        }
    }

    private void filtrarGastos() {
        String consulta = txtBuscarGasto.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        tablaGastos.setItems(
                FXCollections.observableArrayList(
                        actual == null
                                ? List.of()
                                : actual.gastos().stream()
                                .filter(g ->
                                        (
                                                g.documentoCompleto()
                                                        + " " + g.fecha()
                                                        + " " + g.proveedor()
                                                        + " " + g.tipoGasto()
                                                        + " " + g.descripcion()
                                                        + " " + g.observaciones()
                                                        + " " + g.situacion()
                                        )
                                                .toLowerCase(Locale.ROOT)
                                                .contains(consulta)
                                )
                                .toList()
                )
        );
    }

    private void actualizarBotones() {
        boolean existe = actual != null;

        boolean abierto = existe
                && actual.encargo().abierto();

        boolean seleccionado = tablaGastos.getSelectionModel()
                .getSelectedItem() != null;

        btnRegistrar.setDisable(!abierto);
        btnEditar.setDisable(!abierto || !seleccionado);
        btnEliminar.setDisable(!abierto || !seleccionado);

        btnDatos.setDisable(!abierto);
        btnEstado.setDisable(!existe);

        btnEstado.setText(
                abierto ? "Cerrar encargo" : "Reabrir encargo"
        );

        btnPDF.setDisable(!existe);
        btnExcel.setDisable(encargos.isEmpty());
    }

    @FXML
    private void nuevoEncargo() {
        abrirDatos(null);
    }

    @FXML
    private void editarDatos() {
        if (actual != null && actual.encargo().abierto()) {
            abrirDatos(actual.encargo());
        }
    }

    private void abrirDatos(EncargoInterno encargo) {
        if (dao == null) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/org/eesppj/sistemareportesapp/"
                                    + "encargos-internos-apertura.fxml"
                    )
            );

            VBox formulario = loader.load();

            EncargoAperturaController controller =
                    loader.getController();

            controller.configurar(
                    dao,
                    encargo,
                    id -> {
                        txtBuscarEncargo.clear();
                        cbEstado.setValue("Todos");
                        recargar(id);
                        EditorLateral.cerrar(rootPane);
                    }
            );

            EditorLateral.abrir(
                    rootPane,
                    formulario,
                    encargo == null
                            ? "Abrir encargo interno"
                            : "Datos del encargo"
            );

        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void registrarGasto() {
        abrirGasto(null);
    }

    @FXML
    private void editarGasto() {
        EncargoGasto gasto = tablaGastos.getSelectionModel()
                .getSelectedItem();

        if (gasto != null) {
            abrirGasto(gasto);
        }
    }

    private void abrirGasto(EncargoGasto gasto) {
        if (actual == null || !actual.encargo().abierto()) {
            return;
        }

        try {
            long id = actual.encargo().id();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/org/eesppj/sistemareportesapp/"
                                    + "encargos-internos-gasto.fxml"
                    )
            );

            VBox formulario = loader.load();

            EncargoGastoController controller =
                    loader.getController();

            controller.configurar(
                    dao,
                    dao.rendicion(id),
                    gasto,
                    () -> {
                        recargar(id);
                        EditorLateral.cerrar(rootPane);
                    }
            );

            EditorLateral.abrir(
                    rootPane,
                    formulario,
                    gasto == null ? "Registrar gasto" : "Editar gasto"
            );

        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void eliminarGasto() {
        EncargoGasto gasto = tablaGastos.getSelectionModel()
                .getSelectedItem();

        if (gasto == null || actual == null) {
            return;
        }

        boolean confirmado = confirmar(
                "Eliminar gasto",
                gasto.descripcion()
                        + "\n"
                        + EncargoImportes.soles(gasto.importe())
        );

        if (confirmado) {
            try {
                long id = actual.encargo().id();

                dao.eliminarGasto(id, gasto.id());
                recargar(id);

            } catch (Exception e) {
                error(e);
            }
        }
    }

    @FXML
    private void cambiarEstado() {
        if (actual == null) {
            return;
        }

        EncargoInterno encargo = actual.encargo();

        String titulo = encargo.abierto()
                ? "Cerrar encargo"
                : "Reabrir encargo";

        String mensaje = encargo.actividad()
                + "\n"
                + (
                encargo.abierto()
                        ? "Los gastos quedarán disponibles para "
                        + "consulta y exportación. Saldo: "
                        + EncargoImportes.soles(actual.saldo())
                        : "Se habilitará nuevamente el registro "
                        + "y edición de gastos."
        );

        if (confirmar(titulo, mensaje)) {
            try {
                dao.cambiarEstado(
                        encargo.id(),
                        !encargo.abierto()
                );

                recargar(encargo.id());

            } catch (Exception e) {
                error(e);
            }
        }
    }

    private boolean confirmar(String titulo, String texto) {
        Alert alerta = Dialogos.alerta(
                Alert.AlertType.CONFIRMATION
        );

        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        alerta.setContentText(texto);

        return alerta.showAndWait()
                .orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    @FXML
    private void refrescar() {
        if (dao != null) {
            recargar(0);
        }
    }

    @FXML
    private void pdfEncargo() {
        exportar(false, false);
    }

    @FXML
    private void pdfRendicion() {
        pdfEncargo();
    }

    @FXML
    private void pdfDJ() {
        pdfEncargo();
    }

    @FXML
    private void excelEncargos() {
        if (dao == null) {
            return;
        }

        try {
            var archivo = new EncargosReportes(dao)
                    .guardarExcelCompleto();

            Tema.estado(lblMensaje, "");
            lblMensaje.setText("Excel generado correctamente.");
            lblMensaje.setTooltip(null);

            EncargosReporteVentana.mostrar(
                    rootPane,
                    archivo
            );

        } catch (Exception e) {
            errorReporte(e);
        }
    }

    private void exportar(boolean dj, boolean excel) {
        if (actual == null) {
            return;
        }

        try {
            var archivo = new EncargosReportes(dao)
                    .guardarAutomatico(
                            actual.encargo().id(),
                            dj,
                            excel
                    );

            Tema.estado(lblMensaje, "");
            lblMensaje.setText("PDF generado correctamente.");
            lblMensaje.setTooltip(null);

            EncargosReporteVentana.mostrar(
                    rootPane,
                    archivo
            );

        } catch (Exception e) {
            errorReporte(e);
        }
    }

    @FXML
    private void verHistorialReportes() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/org/eesppj/sistemareportesapp/"
                                    + "encargos-internos-historial.fxml"
                    )
            );

            VBox vista = loader.load();

            EditorLateral.abrir(
                    rootPane,
                    vista,
                    "Historial de reportes"
            );

        } catch (Exception e) {
            error(e);
        }
    }

    private void errorReporte(Exception e) {
        lblMensaje.setText(
                "No se pudo generar el reporte. Intente nuevamente."
        );

        Tema.estado(lblMensaje, "peligro");
        lblMensaje.setTooltip(null);

        e.printStackTrace();
    }

    private void error(Exception e) {
        lblMensaje.setText(
                "No se pudo completar la operación: " + e.getMessage()
        );

        Tema.estado(lblMensaje, "peligro");
    }
}