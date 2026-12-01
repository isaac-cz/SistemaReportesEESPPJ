package org.eesppj.sistemareportesapp.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class CajaChicaReposicionController implements Initializable {

    @FXML private TextField txtPeriodo;

    @FXML private TextField txtChequeRendicion;

    @FXML private ComboBox<String> cmbTipoPago;

    @FXML private Label lblNumeroOperacion;
    @FXML private TextField txtNumeroOperacion;

    @FXML private TextField txtNumeroComprobante;

    @FXML private DatePicker dateFechaReposicion;

    @FXML private TextField txtMonto;

    @FXML private TextArea txtObservaciones;

    @FXML private Button btnGuardar;

    private CajaChicaMainController mainController;
    private int periodoId;

    // Indica si ya existe una reposición para este período
    private boolean modoEdicion = false;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        // Tipos de pago disponibles
        cmbTipoPago.setItems(FXCollections.observableArrayList(
                "Cheque",
                "Transferencia",
                "Depósito",
                "Orden de Pago",
                "Otro"
        ));

        // Fecha actual por defecto
        dateFechaReposicion.setValue(LocalDate.now());

        // Evento cuando cambia el tipo de pago
        cmbTipoPago.setOnAction(event -> actualizarCamposSegunTipoPago());

        // Estado inicial
        actualizarCamposSegunTipoPago();

        // Validación básica del monto
        txtMonto.textProperty().addListener((observable, oldValue, newValue) -> {

            if (!newValue.matches("\\d*(\\.\\d*)?")) {
                txtMonto.setText(oldValue);
            }
        });
    }

    // =========================================================================
    // RECIBIR CONTROLADOR PRINCIPAL
    // =========================================================================

    public void setMainController(CajaChicaMainController mainController) {
        this.mainController = mainController;
    }

    // =========================================================================
    // CARGAR DATOS DEL PERÍODO
    // =========================================================================

    public void cargarDatosPeriodo(int id, String periodoStr) {

        this.periodoId = id;

        txtPeriodo.setText(periodoStr);

        // Limpiar formulario
        limpiarFormulario();

        // Buscar si ya existe una reposición
        String[] reposicionExistente =
                CajaChicaDAO.obtenerReposicionPorPeriodo(id);

        if (reposicionExistente != null) {

            // ================================================================
            // MODO EDICIÓN
            // ================================================================

            modoEdicion = true;

            txtChequeRendicion.setText(
                    reposicionExistente[0] != null
                            ? reposicionExistente[0]
                            : ""
            );

            cmbTipoPago.setValue(
                    reposicionExistente[1] != null
                            ? reposicionExistente[1]
                            : null
            );

            txtNumeroOperacion.setText(
                    reposicionExistente[2] != null
                            ? reposicionExistente[2]
                            : ""
            );

            txtNumeroComprobante.setText(
                    reposicionExistente[3] != null
                            ? reposicionExistente[3]
                            : ""
            );

            if (reposicionExistente[4] != null &&
                    !reposicionExistente[4].isEmpty()) {

                try {
                    dateFechaReposicion.setValue(
                            LocalDate.parse(reposicionExistente[4])
                    );
                } catch (Exception e) {
                    dateFechaReposicion.setValue(LocalDate.now());
                }
            }

            txtMonto.setText(
                    reposicionExistente[5] != null
                            ? reposicionExistente[5]
                            : ""
            );

            txtObservaciones.setText(
                    reposicionExistente[6] != null
                            ? reposicionExistente[6]
                            : ""
            );

            // Cambiar botón
            btnGuardar.setText("Actualizar Reposición");

        } else {

            // ================================================================
            // MODO NUEVO
            // ================================================================

            modoEdicion = false;

            btnGuardar.setText("Guardar Reposición");
        }

        actualizarCamposSegunTipoPago();
    }

    // =========================================================================
    // CAMBIAR CAMPOS SEGÚN TIPO DE PAGO
    // =========================================================================

    private void actualizarCamposSegunTipoPago() {

        String tipoPago = cmbTipoPago.getValue();

        if (tipoPago == null) {

            lblNumeroOperacion.setText("N° Operación / Documento:");
            txtNumeroOperacion.setPromptText(
                    "Seleccione primero el tipo de pago"
            );

            return;
        }

        switch (tipoPago) {

            case "Cheque":

                lblNumeroOperacion.setText("N° de Cheque:");

                txtNumeroOperacion.setPromptText(
                        "Ej. 17501143"
                );

                break;

            case "Transferencia":

                lblNumeroOperacion.setText("N° de Operación:");

                txtNumeroOperacion.setPromptText(
                        "Ej. 458921"
                );

                break;

            case "Depósito":

                lblNumeroOperacion.setText("N° de Depósito / Operación:");

                txtNumeroOperacion.setPromptText(
                        "Ingrese número de depósito"
                );

                break;

            case "Orden de Pago":

                lblNumeroOperacion.setText("N° de Orden de Pago:");

                txtNumeroOperacion.setPromptText(
                        "Ingrese número de orden"
                );

                break;

            case "Otro":

                lblNumeroOperacion.setText("N° / Referencia:");

                txtNumeroOperacion.setPromptText(
                        "Ingrese número o referencia"
                );

                break;

            default:

                lblNumeroOperacion.setText(
                        "N° Operación / Documento:"
                );

                txtNumeroOperacion.setPromptText("");
        }
    }

    // =========================================================================
    // GUARDAR / ACTUALIZAR
    // =========================================================================

    @FXML
    private void guardarReposicion() {

        // ================================================================
        // 1. VALIDAR PERÍODO
        // ================================================================

        if (periodoId <= 0) {

            mostrarAlerta(
                    "Período no válido",
                    "No se ha seleccionado un período de Caja Chica válido."
            );

            return;
        }

        // ================================================================
        // 2. VALIDAR TIPO DE PAGO
        // ================================================================

        String tipoPago = cmbTipoPago.getValue();

        if (tipoPago == null || tipoPago.trim().isEmpty()) {

            mostrarAlerta(
                    "Campo obligatorio",
                    "Debe seleccionar el tipo de pago utilizado para la reposición."
            );

            cmbTipoPago.requestFocus();

            return;
        }

        // ================================================================
        // 3. VALIDAR CHEQUE DE RENDICIÓN
        // ================================================================

        String chequeRendicion =
                txtChequeRendicion.getText() != null
                        ? txtChequeRendicion.getText().trim()
                        : "";

        if (chequeRendicion.isEmpty()) {

            mostrarAlerta(
                    "Campo obligatorio",
                    "Debe ingresar el documento o número correspondiente a la rendición."
            );

            txtChequeRendicion.requestFocus();

            return;
        }

        // ================================================================
        // 4. VALIDAR NÚMERO DE OPERACIÓN
        // ================================================================

        String numOperacion =
                txtNumeroOperacion.getText() != null
                        ? txtNumeroOperacion.getText().trim()
                        : "";

        if (numOperacion.isEmpty()) {

            mostrarAlerta(
                    "Campo obligatorio",
                    "Debe ingresar el número correspondiente al tipo de pago seleccionado."
            );

            txtNumeroOperacion.requestFocus();

            return;
        }

        // ================================================================
        // 5. VALIDAR FECHA
        // ================================================================

        if (dateFechaReposicion.getValue() == null) {

            mostrarAlerta(
                    "Fecha requerida",
                    "Debe seleccionar la fecha en que se realizó la reposición."
            );

            dateFechaReposicion.requestFocus();

            return;
        }

        // ================================================================
        // 6. VALIDAR MONTO
        // ================================================================

        String montoTexto =
                txtMonto.getText() != null
                        ? txtMonto.getText().trim()
                        : "";

        if (montoTexto.isEmpty()) {

            mostrarAlerta(
                    "Monto requerido",
                    "Debe ingresar el monto de la reposición."
            );

            txtMonto.requestFocus();

            return;
        }

        double monto;

        try {

            monto = Double.parseDouble(montoTexto);

        } catch (NumberFormatException e) {

            mostrarAlerta(
                    "Monto inválido",
                    "El monto debe contener únicamente un valor numérico válido."
            );

            txtMonto.requestFocus();

            return;
        }

        if (monto <= 0) {

            mostrarAlerta(
                    "Monto inválido",
                    "El monto de la reposición debe ser mayor que cero."
            );

            txtMonto.requestFocus();

            return;
        }

        // ================================================================
        // 7. OBTENER RESTO DE DATOS
        // ================================================================

        String numComprobante =
                txtNumeroComprobante.getText() != null
                        ? txtNumeroComprobante.getText().trim()
                        : "";

        String fecha =
                dateFechaReposicion.getValue().toString();

        String observaciones =
                txtObservaciones.getText() != null
                        ? txtObservaciones.getText().trim()
                        : "";

        // ================================================================
        // 8. CONFIRMACIÓN
        // ================================================================

        String accion = modoEdicion
                ? "actualizar"
                : "guardar";

        Alert confirmacion = Dialogos.alerta(
                Alert.AlertType.CONFIRMATION
        );

        confirmacion.setTitle(
                modoEdicion
                        ? "Actualizar Reposición"
                        : "Guardar Reposición"
        );

        confirmacion.setHeaderText(
                modoEdicion
                        ? "¿Desea actualizar la reposición?"
                        : "¿Desea guardar la reposición?"
        );

        confirmacion.setContentText(
                "Tipo de pago: " + tipoPago +
                        "\nN° operación/documento: " + numOperacion +
                        "\nFecha: " + fecha +
                        "\nMonto: S/ " + String.format("%.2f", monto)
        );

        ButtonType btnSi = new ButtonType("Sí");
        ButtonType btnNo = new ButtonType(
                "Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmacion.getButtonTypes().setAll(btnSi, btnNo);

        if (confirmacion.showAndWait().orElse(btnNo) != btnSi) {
            return;
        }

        // ================================================================
        // 9. GUARDAR O ACTUALIZAR EN LA BD
        // ================================================================

        boolean exito = CajaChicaDAO.guardarReposicion(
                periodoId,
                chequeRendicion,
                tipoPago,
                numOperacion,
                numComprobante,
                fecha,
                monto,
                observaciones
        );

        if (exito) {

            Alert info = Dialogos.alerta(
                    Alert.AlertType.INFORMATION
            );

            info.setTitle("Operación exitosa");

            info.setHeaderText(
                    modoEdicion
                            ? "Reposición actualizada"
                            : "Reposición registrada"
            );

            info.setContentText(
                    modoEdicion
                            ? "La información de la reposición se actualizó correctamente."
                            : "La reposición se registró correctamente."
            );

            info.showAndWait();

            // Cambiar el estado a edición después de guardar
            modoEdicion = true;

            btnGuardar.setText("Actualizar Reposición");

            // Cerrar formulario
            cancelar();

        } else {

            mostrarAlerta(
                    "Error",
                    "No se pudo " + accion +
                            " la reposición en la base de datos."
            );
        }
    }

    // =========================================================================
    // LIMPIAR FORMULARIO
    // =========================================================================

    private void limpiarFormulario() {

        txtChequeRendicion.clear();

        cmbTipoPago.getSelectionModel().clearSelection();

        txtNumeroOperacion.clear();

        txtNumeroComprobante.clear();

        dateFechaReposicion.setValue(LocalDate.now());

        txtMonto.clear();

        txtObservaciones.clear();
    }

    // =========================================================================
    // CANCELAR
    // =========================================================================

    @FXML
    private void cancelar() {

        if (txtPeriodo.getScene() != null) {

            Stage stage =
                    (Stage) txtPeriodo.getScene().getWindow();

            stage.close();
        }
    }

    // =========================================================================
    // ALERTA
    // =========================================================================

    private void mostrarAlerta(
            String titulo,
            String mensaje
    ) {

        Alert alert = Dialogos.alerta(
                Alert.AlertType.WARNING
        );

        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);

        alert.showAndWait();
    }
}