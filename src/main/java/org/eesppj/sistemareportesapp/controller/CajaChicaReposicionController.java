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


    private boolean modoEdicion = false;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {


        cmbTipoPago.setItems(FXCollections.observableArrayList(
                "Cheque",
                "Transferencia",
                "Depósito",
                "Orden de Pago",
                "Otro"
        ));


        dateFechaReposicion.setValue(LocalDate.now());


        cmbTipoPago.setOnAction(event -> actualizarCamposSegunTipoPago());


        actualizarCamposSegunTipoPago();


        txtMonto.textProperty().addListener((observable, oldValue, newValue) -> {

            if (!newValue.matches("\\d*(\\.\\d*)?")) {
                txtMonto.setText(oldValue);
            }
        });
    }



    public void setMainController(CajaChicaMainController mainController) {
        this.mainController = mainController;
    }



    public void cargarDatosPeriodo(int id, String periodoStr) {

        this.periodoId = id;

        txtPeriodo.setText(periodoStr);


        limpiarFormulario();


        String[] reposicionExistente =
                CajaChicaDAO.obtenerReposicionPorPeriodo(id);

        if (reposicionExistente != null) {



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


            btnGuardar.setText("Actualizar Reposición");

        } else {



            modoEdicion = false;

            btnGuardar.setText("Guardar Reposición");
        }

        actualizarCamposSegunTipoPago();
    }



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



    @FXML
    private void guardarReposicion() {



        if (periodoId <= 0) {

            mostrarAlerta(
                    "Período no válido",
                    "No se ha seleccionado un período de Caja Chica válido."
            );

            return;
        }



        String tipoPago = cmbTipoPago.getValue();

        if (tipoPago == null || tipoPago.trim().isEmpty()) {

            mostrarAlerta(
                    "Campo obligatorio",
                    "Debe seleccionar el tipo de pago utilizado para la reposición."
            );

            cmbTipoPago.requestFocus();

            return;
        }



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



        if (dateFechaReposicion.getValue() == null) {

            mostrarAlerta(
                    "Fecha requerida",
                    "Debe seleccionar la fecha en que se realizó la reposición."
            );

            dateFechaReposicion.requestFocus();

            return;
        }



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


            modoEdicion = true;

            btnGuardar.setText("Actualizar Reposición");


            cancelar();

        } else {

            mostrarAlerta(
                    "Error",
                    "No se pudo " + accion +
                            " la reposición en la base de datos."
            );
        }
    }



    private void limpiarFormulario() {

        txtChequeRendicion.clear();

        cmbTipoPago.getSelectionModel().clearSelection();

        txtNumeroOperacion.clear();

        txtNumeroComprobante.clear();

        dateFechaReposicion.setValue(LocalDate.now());

        txtMonto.clear();

        txtObservaciones.clear();
    }



    @FXML
    private void cancelar() {

        if (txtPeriodo.getScene() != null) {

            Stage stage =
                    (Stage) txtPeriodo.getScene().getWindow();

            stage.close();
        }
    }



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