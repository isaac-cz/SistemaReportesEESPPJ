package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Navegacion;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Tablas;
import org.eesppj.sistemareportesapp.ui.VistaModulo;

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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.PersonalDAO;
import org.eesppj.sistemareportesapp.model.Personal;

import java.net.URL;
import java.time.LocalDate;
import java.util.Optional;
import java.util.ResourceBundle;

public class PersonalController implements Initializable, VistaModulo {

    @FXML private VBox rootPane;
    @FXML private VBox editorFormulario;
    @FXML private TextField txtDni, txtNombres, txtCentroCosto, txtOficina, txtBuscador;
    @FXML private DatePicker dpAnioIngreso;
    @FXML private ComboBox<String> cmbSituacion, cmbTipoContrato;
    @FXML private TextField txtTipoContrato;

    @FXML private TableView<Personal> tablaPersonal;
    @FXML private TableColumn<Personal, String> colDni, colNombres, colCentroCosto, colOficina, colAnio, colSituacion, colTipoContrato;

    private final PersonalDAO personalDAO = new PersonalDAO();
    private ObservableList<Personal> listaPersonal = FXCollections.observableArrayList();
    private int idSeleccionado = 0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colDni.setCellValueFactory(new PropertyValueFactory<>("dni"));
        colNombres.setCellValueFactory(new PropertyValueFactory<>("nombresApellidos"));
        colCentroCosto.setCellValueFactory(new PropertyValueFactory<>("centroCostoOficina"));
        colOficina.setCellValueFactory(new PropertyValueFactory<>("oficina"));
        colAnio.setCellValueFactory(new PropertyValueFactory<>("anioIngreso"));
        colSituacion.setCellValueFactory(new PropertyValueFactory<>("situacion"));
        colTipoContrato.setCellValueFactory(new PropertyValueFactory<>("tipoContrato"));

        cmbSituacion.setItems(FXCollections.observableArrayList("Contratado", "Nombrado"));
        cmbTipoContrato.setItems(FXCollections.observableArrayList("Bolsa de horas", "Horas completas"));

        // Lógica de visibilidad para "Tipo de contrato"
        cmbSituacion.valueProperty().addListener((obs, oldVal, newVal) -> {
            if ("Contratado".equals(newVal)) {
                cmbTipoContrato.setVisible(true);
                txtTipoContrato.setVisible(false);
            } else if ("Nombrado".equals(newVal)) {
                cmbTipoContrato.setVisible(false);
                txtTipoContrato.setVisible(true);
            } else {
                cmbTipoContrato.setVisible(false);
                txtTipoContrato.setVisible(false);
            }
        });

        cargarDatos();
        configurarBuscador();
        Paginador.instalar(tablaPersonal);
        Tablas.preparar(tablaPersonal);
    }

    private void cargarDatos() {
        listaPersonal.setAll(personalDAO.obtenerTodos());
        tablaPersonal.setItems(listaPersonal);
    }

    private void configurarBuscador() {
        if (txtBuscador != null) {
            txtBuscador.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    tablaPersonal.setItems(listaPersonal);
                } else {
                    String filtro = newVal.trim().toLowerCase();
                    tablaPersonal.setItems(listaPersonal.filtered(p ->
                            (p.getDni() != null && p.getDni().toLowerCase().contains(filtro)) ||
                                    (p.getNombresApellidos() != null && p.getNombresApellidos().toLowerCase().contains(filtro)) ||
                                    (p.getCentroCostoOficina() != null && p.getCentroCostoOficina().toLowerCase().contains(filtro)) ||
                                    p.getOficina().toLowerCase().contains(filtro)
                    ));
                }
            });
        }
    }

    @FXML
    void guardar(ActionEvent event) {
        try { guardarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo guardar el personal", e); }
    }

    private void guardarValidado(ActionEvent event) {
        String dni = org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(txtDni.getText());
        String nombres = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNombres.getText()).toUpperCase();
        String centroCosto = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCentroCosto.getText()).toUpperCase();
        String oficina = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtOficina.getText()).toUpperCase();
        String anio = dpAnioIngreso.getValue() != null ? dpAnioIngreso.getValue().toString() : "";
        String situacion = cmbSituacion.getValue() != null ? cmbSituacion.getValue() : "";
        String tipoContrato = "";

        if ("Contratado".equals(situacion)) {
            tipoContrato = cmbTipoContrato.getValue() != null ? cmbTipoContrato.getValue() : "";
        } else if ("Nombrado".equals(situacion)) {
            tipoContrato = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtTipoContrato.getText()).toUpperCase();
        }

        if (nombres.isEmpty()) {
            mostrarAlerta("Error", "El campo Nombres y Apellidos es obligatorio.", Alert.AlertType.WARNING);
            return;
        }

        Personal p = new Personal(idSeleccionado, dni, nombres, centroCosto, anio, situacion, tipoContrato);
        if (oficina.length() > 150) {
            mostrarAlerta("Error", "Área / Oficina admite como máximo 150 caracteres.", Alert.AlertType.WARNING);
            return;
        }
        p.setOficina(oficina);

        if (idSeleccionado == 0) {
            personalDAO.insertar(p);
            mostrarAlerta("Éxito", "Personal registrado correctamente.", Alert.AlertType.INFORMATION);
        } else {
            personalDAO.actualizar(p, true);
            mostrarAlerta("Éxito", "Datos de personal actualizados correctamente.", Alert.AlertType.INFORMATION);
        }

        limpiar(null);
        cargarDatos();
        Navegacion.cerrarFormulario();
    }

    @FXML
    void eliminar(ActionEvent event) {
        try { eliminarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo guardar el personal", e); }
    }

    private void eliminarValidado(ActionEvent event) {
        if (idSeleccionado == 0) {
            mostrarAlerta("Atención", "Debe seleccionar un registro de la tabla para eliminar.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar Eliminación");
        confirm.setHeaderText("¿Está seguro de eliminar el registro seleccionado?");
        Optional<ButtonType> res = confirm.showAndWait();

        if (res.isPresent() && res.get() == ButtonType.OK) {
            personalDAO.eliminar(idSeleccionado);
            mostrarAlerta("Éxito", "Personal eliminado correctamente.", Alert.AlertType.INFORMATION);
            limpiar(null);
            cargarDatos();
            Navegacion.cerrarFormulario();
        }
    }

    @FXML
    void limpiar(ActionEvent event) {
        txtDni.clear();
        txtNombres.clear();
        txtCentroCosto.clear();
        txtOficina.clear();
        dpAnioIngreso.setValue(null);
        cmbSituacion.setValue(null);
        cmbTipoContrato.setValue(null);
        txtTipoContrato.clear();
        if (txtBuscador != null) txtBuscador.clear();
        idSeleccionado = 0;
        tablaPersonal.getSelectionModel().clearSelection();
    }

    @FXML
    void seleccionarRegistro(MouseEvent event) {
        Personal seleccionado = tablaPersonal.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            idSeleccionado = seleccionado.getId();
            txtDni.setText(seleccionado.getDni());
            txtNombres.setText(seleccionado.getNombresApellidos());
            txtCentroCosto.setText(seleccionado.getCentroCostoOficina());
            txtOficina.setText(seleccionado.getOficina());

            if (seleccionado.getAnioIngreso() != null && !seleccionado.getAnioIngreso().isEmpty()) {
                try { dpAnioIngreso.setValue(LocalDate.parse(seleccionado.getAnioIngreso())); } catch (Exception ignored) {}
            } else {
                dpAnioIngreso.setValue(null);
            }

            cmbSituacion.setValue(seleccionado.getSituacion());

            if ("Contratado".equals(seleccionado.getSituacion())) {
                cmbTipoContrato.setValue(seleccionado.getTipoContrato());
                txtTipoContrato.clear();
            } else if ("Nombrado".equals(seleccionado.getSituacion())) {
                txtTipoContrato.setText(seleccionado.getTipoContrato());
                cmbTipoContrato.setValue(null);
            }
        }
            if (tablaPersonal.getSelectionModel().getSelectedItem() != null) mostrarFormulario();
    }

    @FXML
    public void regresarAlMenuPrincipal(ActionEvent event) {
        try {
            limpiar(null);
            Stage stage = null;
            if (event != null && event.getSource() instanceof Node) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else if (rootPane != null && rootPane.getScene() != null) {
                stage = (Stage) rootPane.getScene().getWindow();
            }
            if (stage == null) return;

            if (Navegacion.dashboard()) return;

            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/menu-principal.fxml");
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
            org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo abrir el Dashboard", e);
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
    private void mostrarFormulario() { Navegacion.formulario(editorFormulario, "Datos del personal"); }
    @Override public void alSalir() { limpiar(null); }
    @FXML private void exportarExcel() {
        org.eesppj.sistemareportesapp.ui.ExportacionExcel.modulo(
            org.eesppj.sistemareportesapp.ui.ExportacionExcel.Modulo.PERSONAL);
    }
}
