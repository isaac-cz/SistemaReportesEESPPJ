package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class CajaChicaCierreController implements Initializable {

    @FXML private Label lblPeriodo;
    @FXML private Label lblResponsable;
    @FXML private Label lblMontoInicial;
    @FXML private Label lblTotalGastado;
    @FXML private Label lblSaldoFinal;

    @FXML private DatePicker dateFechaCierre;
    @FXML private TextField txtObservaciones;
    @FXML private CheckBox chkConfirmacionArqueo;
    @FXML private Button btnCerrarCaja;

    private CajaChicaMainController mainController;
    private int periodoId;

    public void setMainController(CajaChicaMainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        dateFechaCierre.setValue(LocalDate.now());
        btnCerrarCaja.setDisable(true);

        // Obligamos al usuario a marcar el CheckBox de Arqueo para poder cerrar la caja
        chkConfirmacionArqueo.selectedProperty().addListener((obs, oldVal, isSelected) -> {
            btnCerrarCaja.setDisable(!isSelected);
        });
    }

    // Método para recibir los datos desde la ventana principal
    public void cargarDatosCierre(int id, String periodo, String fondoFijo, String gastado, String saldo, String responsable) {
        this.periodoId = id;
        this.lblPeriodo.setText(periodo);
        this.lblMontoInicial.setText(fondoFijo);
        this.lblTotalGastado.setText(gastado);
        this.lblSaldoFinal.setText(saldo);
        this.lblResponsable.setText(responsable);
    }

    @FXML
    private void ejecutarCierre() {
        if (!chkConfirmacionArqueo.isSelected()) return;

        // Capturamos la fecha y las observaciones de los componentes gráficos
        String fechaCierre = dateFechaCierre.getValue() != null ? dateFechaCierre.getValue().toString() : LocalDate.now().toString();
        String observaciones = txtObservaciones.getText() != null ? txtObservaciones.getText().trim() : "";

        // Le pasamos los datos a la BD
        boolean cerrado = CajaChicaDAO.cerrarPeriodoActual(periodoId, fechaCierre, observaciones);

        if (cerrado) {
            Alert info = Dialogos.alerta(Alert.AlertType.INFORMATION, "El periodo de caja y arqueo se ha cerrado exitosamente.", ButtonType.OK);
            info.showAndWait();

            if (mainController != null) {
                mainController.cargarDatosPeriodoActivo();
            }
            cancelar(); // Cierra la ventana
        } else {
            Alert error = Dialogos.alerta(Alert.AlertType.ERROR, "Ocurrió un error al intentar guardar el cierre de la caja.", ButtonType.OK);
            error.showAndWait();
        }
    }
    @FXML
    private void cancelar() {
        Stage stage = (Stage) btnCerrarCaja.getScene().getWindow();
        stage.close();
    }
}