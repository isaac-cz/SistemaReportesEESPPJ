package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Tablas;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.PersonalDAO;
import org.eesppj.sistemareportesapp.model.Personal;

import java.net.URL;
import java.util.ResourceBundle;

public class BuscadorPersonalController implements Initializable {

    @FXML private TextField txtFiltro;
    @FXML private TableView<Personal> tablaPersonal;
    @FXML private TableColumn<Personal, String> colDni, colNombres, colCentroCosto;

    private final PersonalDAO personalDAO = new PersonalDAO();
    private final ObservableList<Personal> listaMaestra = FXCollections.observableArrayList();
    private Personal personalSeleccionado = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colDni.setCellValueFactory(new PropertyValueFactory<>("dni"));
        colNombres.setCellValueFactory(new PropertyValueFactory<>("nombresApellidos"));
        colCentroCosto.setCellValueFactory(new PropertyValueFactory<>("centroCostoOficina"));

        listaMaestra.setAll(personalDAO.obtenerTodos());
        tablaPersonal.setItems(listaMaestra);

        txtFiltro.textProperty().addListener((obs, oldV, newV) -> {
            if (newV == null || newV.trim().isEmpty()) {
                tablaPersonal.setItems(listaMaestra);
            } else {
                String filtro = newV.trim().toLowerCase();
                tablaPersonal.setItems(listaMaestra.filtered(p ->
                        (p.getDni() != null && p.getDni().toLowerCase().contains(filtro)) ||
                                (p.getNombresApellidos() != null && p.getNombresApellidos().toLowerCase().contains(filtro)) ||
                                (p.getCentroCostoOficina() != null && p.getCentroCostoOficina().toLowerCase().contains(filtro))
                ));
            }
        });

        tablaPersonal.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && tablaPersonal.getSelectionModel().getSelectedItem() != null) {
                seleccionar();
            }
        });
            Paginador.instalar(tablaPersonal);
        Tablas.preparar(tablaPersonal);
    }

    public void setTextoInicial(String dni) {
        if (dni != null) {
            txtFiltro.setText(dni.trim());
        }
    }

    @FXML
    public void seleccionar() {
        personalSeleccionado = tablaPersonal.getSelectionModel().getSelectedItem();
        cerrarVentana();
    }

    @FXML
    public void cancelar() {
        personalSeleccionado = null;
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtFiltro.getScene().getWindow();
        stage.close();
    }

    public Personal getPersonalSeleccionado() {
        return personalSeleccionado;
    }
}