package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;
import org.eesppj.sistemareportesapp.model.CajaChicaPeriodo;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class CajaChicaPeriodosController implements Initializable {

    @FXML private TableView<CajaChicaPeriodo> tablaPeriodos;
    @FXML private javafx.scene.layout.VBox listaPanel;
    @FXML private TableColumn<CajaChicaPeriodo, Integer> colId;
    @FXML private TableColumn<CajaChicaPeriodo, String> colPeriodo, colEstado, colResponsable;
    @FXML private TableColumn<CajaChicaPeriodo, Double> colMonto, colGastado, colSaldo;

    // TODAS LAS COLUMNAS DE FECHA
    @FXML private TableColumn<CajaChicaPeriodo, String> colFechaApertura, colFechaCierre;
    @FXML private TableColumn<CajaChicaPeriodo, String> colFechaReapertura, colFechaNuevoCierre; // <-- NUEVAS

    private CajaChicaMainController mainController;

    public void setMainController(CajaChicaMainController main) {
        this.mainController = main;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colPeriodo.setCellValueFactory(new PropertyValueFactory<>("periodo"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colResponsable.setCellValueFactory(new PropertyValueFactory<>("responsable"));
        colMonto.setCellValueFactory(new PropertyValueFactory<>("montoApertura"));
        colGastado.setCellValueFactory(new PropertyValueFactory<>("totalGastado"));
        colSaldo.setCellValueFactory(new PropertyValueFactory<>("saldoActual"));

        // CONECTAR FECHAS AL MODELO
        colFechaApertura.setCellValueFactory(new PropertyValueFactory<>("fechaEmision"));
        colFechaCierre.setCellValueFactory(new PropertyValueFactory<>("fechaCierre"));
        colFechaReapertura.setCellValueFactory(new PropertyValueFactory<>("fechaReapertura"));
        colFechaNuevoCierre.setCellValueFactory(new PropertyValueFactory<>("fechaNuevoCierre"));

        cargarTabla();
        Tablas.paginar(tablaPeriodos, listaPanel);
    }

    private void cargarTabla() {
        tablaPeriodos.setItems(javafx.collections.FXCollections.observableArrayList(CajaChicaDAO.obtenerTodosLosPeriodos()));
    }

    @FXML
    private void seleccionarYVer() {
        CajaChicaPeriodo seleccionado = tablaPeriodos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta("Atención", "Debe seleccionar un periodo de la tabla.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = Dialogos.alerta(Alert.AlertType.INFORMATION);
        confirm.setTitle("Visualización de Historial");
        confirm.setHeaderText(null);
        confirm.setContentText("Se cargarán los detalles de este periodo (" + seleccionado.getEstado() + ") en la pantalla principal. Como opción de 'Solo Ver', no podrá añadir gastos si la caja está cerrada.");
        confirm.showAndWait();

        mainController.cargarDatosPeriodo(seleccionado.getId());
        ((Stage) tablaPeriodos.getScene().getWindow()).close();
    }

    @FXML
    private void reabrirPeriodo() {
        CajaChicaPeriodo seleccionado = tablaPeriodos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;

        if ("ABIERTA".equals(seleccionado.getEstado())) {
            mostrarAlerta("Aviso", "Este periodo ya se encuentra abierto actualmente.", Alert.AlertType.INFORMATION);
            return;
        }

        Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reabrir Periodo de Caja");
        confirm.setHeaderText("¿Está seguro de reabrir el periodo " + seleccionado.getPeriodo() + "?");
        confirm.setContentText("Al hacer esto, la fecha de cierre original se mantendrá intacta, pero se registrará la fecha de reapertura actual por motivos de auditoría.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (CajaChicaDAO.reabrirPeriodo(seleccionado.getId())) {
                cargarTabla();
                mainController.cargarDatosPeriodoActivo();
            }
        }
    }

    @FXML
    private void editarPeriodo() {
        CajaChicaPeriodo seleccionado = tablaPeriodos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;

        Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Editar Historial");
        confirm.setHeaderText("¿Editar los datos administrativos de " + seleccionado.getPeriodo() + "?");
        confirm.setContentText("El saldo se recalculará automáticamente basado en el nuevo monto de apertura ingresado.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-apertura.fxml"));
                Parent root = loader.load();

                CajaChicaAperturaController controller = loader.getController();
                controller.setMainController(mainController);

                java.util.Map<String, Object> datos = CajaChicaDAO.obtenerPeriodoPorId(seleccionado.getId());
                controller.cargarDatosParaEdicion(
                        (Integer) datos.get("id"),
                        (String) datos.get("periodo"),
                        (Double) datos.get("monto_apertura"),
                        (String) datos.get("responsable"),
                        (String) datos.get("documento_encargo"),
                        (String) datos.get("fecha_emision")
                );

                Stage stage = new Stage();
                stage.setTitle("Editar Periodo");
                stage.setScene(Vistas.escena(root));
                stage.initModality(Modality.APPLICATION_MODAL);
                stage.showAndWait();

                cargarTabla();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void mostrarAlerta(String titulo, String msg, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}