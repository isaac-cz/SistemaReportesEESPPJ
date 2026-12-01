package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class CajaChicaAperturaController implements Initializable {

    @FXML private TextField txtPeriodo;
    @FXML private TextField txtMontoApertura;
    @FXML private TextField txtResponsable;
    @FXML private TextField txtDocEncargo;
    @FXML private DatePicker dateFechaEmision;

    private CajaChicaMainController mainController;
    private Integer periodoIdEdicion = null; // Null si es nuevo, con ID si es edición.

    public void setMainController(CajaChicaMainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Bloquear el campo para que el usuario no pueda editar el código del periodo
        txtPeriodo.setEditable(false);
        txtPeriodo.getStyleClass().add("solo-lectura");

        // Generamos el periodo automáticamente (Ej. 01-2026).
        // Si es edición, el método cargarDatosParaEdicion sobreescribirá este valor más adelante.
        txtPeriodo.setText(CajaChicaDAO.obtenerSiguientePeriodo());
    }

    // Método llamado desde la pantalla principal al hacer clic en "Editar Datos"
    public void cargarDatosParaEdicion(int id, String periodo, double monto, String resp, String doc, String fecha) {
        this.periodoIdEdicion = id;
        txtPeriodo.setText(periodo); // Coloca el periodo existente (sigue estando bloqueado)
        txtMontoApertura.setText(String.valueOf(monto));
        txtResponsable.setText(resp);
        txtDocEncargo.setText(doc);
        if (fecha != null && !fecha.isEmpty()) {
            try {
                dateFechaEmision.setValue(LocalDate.parse(fecha));
            } catch (Exception ignored) {}
        }
    }

    @FXML
    private void guardarApertura() {
        try {
            String periodo = txtPeriodo.getText();
            double monto = txtMontoApertura.getText().isEmpty() ? 0.0 : Double.parseDouble(txtMontoApertura.getText());
            String responsable = txtResponsable.getText();
            String docEncargo = txtDocEncargo.getText();
            LocalDate fecha = dateFechaEmision.getValue();

            boolean exito = CajaChicaDAO.guardarOActualizarPeriodo(
                    periodoIdEdicion,
                    periodo,
                    monto,
                    responsable,
                    docEncargo,
                    fecha != null ? fecha.toString() : ""
            );

            if (exito) {
                if (mainController != null) {
                    mainController.cargarDatosPeriodoActivo();
                }
                cerrarVentana();
            } else {
                mostrarAlerta("Error", "No se pudo guardar el periodo. Verifique los datos ingresados.");
            }
        } catch (NumberFormatException e) {
            mostrarAlerta("Error de formato", "El monto de apertura debe ser un valor numérico válido.");
        }
    }

    @FXML
    private void cancelar() {
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtPeriodo.getScene().getWindow();
        stage.close();
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = Dialogos.alerta(Alert.AlertType.WARNING);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}