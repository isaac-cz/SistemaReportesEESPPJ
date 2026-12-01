package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Tablas;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.ProveedorDAO;
import org.eesppj.sistemareportesapp.model.Proveedor;

import java.net.URL;
import java.util.ResourceBundle;

public class BuscadorProveedorController implements Initializable {

    @FXML private TextField txtFiltro;
    @FXML private TableView<Proveedor> tablaProveedores;
    @FXML private TableColumn<Proveedor, String> colDoc, colNombre, colDireccion, colTelefono;

    @FXML private TextField txtNuevoDoc, txtNuevoNombre, txtNuevaDireccion, txtNuevoTelefono;

    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private ObservableList<Proveedor> listaProveedores = FXCollections.observableArrayList();
    private FilteredList<Proveedor> listaFiltrada;

    private Proveedor proveedorSeleccionado = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Mapeo seguro con los getters tradicionales de Proveedor
        colDoc.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRuc()));
        colNombre.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getSenores()));
        colDireccion.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getDireccion() != null ? cellData.getValue().getDireccion() : ""
        ));
        colTelefono.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getTelefono() != null ? cellData.getValue().getTelefono() : ""
        ));

        cargarProveedores();

        // Filtro en tiempo real por documento o razón social
        listaFiltrada = new FilteredList<>(listaProveedores, p -> true);
        txtFiltro.textProperty().addListener((obs, oldVal, newVal) -> {
            listaFiltrada.setPredicate(prov -> {
                if (newVal == null || newVal.trim().isEmpty()) return true;
                String filtro = newVal.trim().toLowerCase();
                boolean matchDoc = prov.getRuc() != null && prov.getRuc().toLowerCase().contains(filtro);
                boolean matchNom = prov.getSenores() != null && prov.getSenores().toLowerCase().contains(filtro);
                return matchDoc || matchNom;
            });
        });

        tablaProveedores.setItems(listaFiltrada);

        // Doble clic para seleccionar directamente
        tablaProveedores.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && tablaProveedores.getSelectionModel().getSelectedItem() != null) {
                seleccionarProveedorDeTabla(null);
            }
        });
            Paginador.instalar(tablaProveedores);
        Tablas.preparar(tablaProveedores);
    }

    public void setTextoInicialBusqueda(String texto) {
        if (texto != null && !texto.trim().isEmpty()) {
            txtFiltro.setText(texto.trim());
            txtNuevoDoc.setText(texto.trim());
        }
    }

    private void cargarProveedores() {
        listaProveedores.setAll(proveedorDAO.obtenerTodos());
    }

    @FXML
    void limpiarFiltro(ActionEvent event) {
        txtFiltro.clear();
    }

    @FXML
    void seleccionarProveedorDeTabla(ActionEvent event) {
        Proveedor seleccionado = tablaProveedores.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            this.proveedorSeleccionado = seleccionado;
            cerrarVentana();
        } else {
            mostrarAlerta("Atención", "Seleccione un proveedor de la tabla.", Alert.AlertType.WARNING);
        }
    }

    @FXML
    void guardarYSeleccionarNuevo(ActionEvent event) {
        try { guardarYSeleccionarNuevoValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo guardar el proveedor", e); }
    }

    private void guardarYSeleccionarNuevoValidado(ActionEvent event) {
        String doc = org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(txtNuevoDoc.getText());
        String nom = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNuevoNombre.getText()).toUpperCase();
        String dir = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNuevaDireccion.getText()).toUpperCase();
        String tel = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNuevoTelefono.getText());

        if (doc.isEmpty() || nom.isEmpty()) {
            mostrarAlerta("Atención", "El documento (RUC/DNI) y la Razón Social son obligatorios.", Alert.AlertType.WARNING);
            return;
        }

        Proveedor prov = new Proveedor();
        prov.setRuc(doc);
        prov.setSenores(nom);
        prov.setDireccion(dir);
        prov.setTelefono(tel);

        if (!proveedorDAO.guardar(prov)) throw new IllegalStateException("No se pudo guardar el proveedor. Corrija los datos y vuelva a intentar.");
        this.proveedorSeleccionado = prov;
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtFiltro.getScene().getWindow();
        stage.close();
    }

    public Proveedor getProveedorSeleccionado() {
        return proveedorSeleccionado;
    }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}