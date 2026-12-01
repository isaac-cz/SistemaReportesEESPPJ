package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Navegacion;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.SugerenciasInventario;
import org.eesppj.sistemareportesapp.ui.Tablas;
import org.eesppj.sistemareportesapp.ui.VistaModulo;

import javafx.application.Platform;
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
import org.eesppj.sistemareportesapp.dao.ArticuloDAO;
import org.eesppj.sistemareportesapp.model.Articulo;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class InventarioController implements Initializable, VistaModulo {

    @FXML private VBox rootPane;
    @FXML private VBox editorFormulario;
    @FXML private TextField txtDescripcion, txtUnidad, txtMarca, txtPrecio, txtStock, txtBuscador;

    @FXML private TableView<Articulo> tablaInventario;
    @FXML private TableColumn<Articulo, Integer> colId;
    @FXML private TableColumn<Articulo, String> colDescripcion, colUnidad, colMarca;
    @FXML private TableColumn<Articulo, Double> colPrecio, colStock;

    private final ArticuloDAO articuloDAO = new ArticuloDAO();
    private ObservableList<Articulo> listaArticulos = FXCollections.observableArrayList();
    private int idSeleccionado = 0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colUnidad.setCellValueFactory(new PropertyValueFactory<>("unidadMedida"));
        colMarca.setCellValueFactory(new PropertyValueFactory<>("marca"));

        // Formateo de Precio
        colPrecio.setCellValueFactory(new PropertyValueFactory<>("precioUnitario"));
        colPrecio.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        // Formateo de Stock
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colStock.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        cargarDatos();
        configurarBuscadorEnVivo();
        SugerenciasInventario.instalar(txtDescripcion, txtUnidad, txtMarca, txtPrecio);
        Paginador.instalar(tablaInventario);
        Tablas.preparar(tablaInventario);
        Tablas.stock(colStock);

        // Asegurar maximizado adaptable al abrir
        Platform.runLater(() -> {
            if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getWindow() != null) {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setMaximized(true);
            }
        });
    }

    private void cargarDatos() {
        listaArticulos.setAll(articuloDAO.obtenerTodos());
        tablaInventario.setItems(listaArticulos);
    }

    private void configurarBuscadorEnVivo() {
        if (txtBuscador != null) {
            txtBuscador.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    tablaInventario.setItems(listaArticulos);
                } else {
                    String filtro = newVal.trim().toLowerCase();
                    tablaInventario.setItems(listaArticulos.filtered(a ->
                            String.valueOf(a.getId()).contains(filtro) ||
                                    (a.getDescripcion() != null && a.getDescripcion().toLowerCase().contains(filtro)) ||
                                    (a.getMarca() != null && a.getMarca().toLowerCase().contains(filtro)) ||
                                    (a.getUnidadMedida() != null && a.getUnidadMedida().toLowerCase().contains(filtro))
                    ));
                }
            });
        }
    }

    @FXML
    void seleccionarRegistro(MouseEvent event) {
        Articulo seleccionado = tablaInventario.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            idSeleccionado = seleccionado.getId();
            txtDescripcion.setText(seleccionado.getDescripcion());
            txtUnidad.setText(seleccionado.getUnidadMedida());
            txtMarca.setText(seleccionado.getMarca() != null ? seleccionado.getMarca() : "");
            txtPrecio.setText(seleccionado.getPrecioUnitario() != null ? String.format("%.2f", seleccionado.getPrecioUnitario()).replace(",", ".") : "");
            txtStock.setText(String.format("%.2f", seleccionado.getStock()).replace(",", "."));
        }
            if (tablaInventario.getSelectionModel().getSelectedItem() != null) mostrarFormulario();
    }

    @FXML
    void guardar(ActionEvent event) {
        try { guardarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo completar la operación del artículo", e); }
    }

    private void guardarValidado(ActionEvent event) {
        String desc = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDescripcion.getText()).toUpperCase();
        String unidad = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtUnidad.getText()).toUpperCase();
        String marca = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtMarca.getText()).toUpperCase();

        if (desc.isEmpty() || unidad.isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtStock.getText()).isEmpty()) {
            mostrarAlerta("Validación", "Los campos con (*) son obligatorios.", Alert.AlertType.WARNING);
            return;
        }

        Double precio = null;
        if (!org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtPrecio.getText()).isEmpty()) {
            try {
                precio = Double.parseDouble(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtPrecio.getText()).replace(",", "."));
            } catch (NumberFormatException e) {
                mostrarAlerta("Validación", "El precio unitario debe ser un valor numérico válido.", Alert.AlertType.WARNING);
                return;
            }
        }

        double stock;
        try {
            stock = Double.parseDouble(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtStock.getText()).replace(",", "."));
            if (stock < 0) {
                mostrarAlerta("Validación", "El stock no puede ser negativo.", Alert.AlertType.WARNING);
                return;
            }
        } catch (NumberFormatException e) {
            mostrarAlerta("Validación", "El stock debe ser un número válido.", Alert.AlertType.WARNING);
            return;
        }

        Articulo a = new Articulo();
        a.setDescripcion(desc);
        a.setUnidadMedida(unidad);
        a.setMarca(marca.isEmpty() ? null : marca);
        a.setPrecioUnitario(precio);
        a.setStock(stock);

        if (idSeleccionado == 0) {
            // INSERTAR
            articuloDAO.insertar(a);
            mostrarAlerta("Éxito", "Artículo registrado correctamente en el inventario.", Alert.AlertType.INFORMATION);
        } else {
            // ACTUALIZAR
            a.setId(idSeleccionado);
            articuloDAO.actualizar(a);
            mostrarAlerta("Éxito", "Artículo actualizado correctamente.", Alert.AlertType.INFORMATION);
        }

        limpiar(null);
        cargarDatos();
        Navegacion.cerrarFormulario();
    }

    @FXML
    void eliminar(ActionEvent event) {
        try { eliminarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo completar la operación del artículo", e); }
    }

    private void eliminarValidado(ActionEvent event) {
        if (idSeleccionado == 0) {
            mostrarAlerta("Atención", "Debe seleccionar un artículo de la tabla para eliminarlo.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar Eliminación");
        confirm.setHeaderText("¿Está seguro de eliminar el artículo seleccionado?");
        confirm.setContentText("Esta acción no se puede deshacer.");

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            articuloDAO.eliminar(idSeleccionado);
            mostrarAlerta("Éxito", "Artículo eliminado del inventario.", Alert.AlertType.INFORMATION);
            limpiar(null);
            cargarDatos();
            Navegacion.cerrarFormulario();
        }
    }

    @FXML
    void limpiar(ActionEvent event) {
        txtDescripcion.clear();
        txtUnidad.clear();
        txtMarca.clear();
        txtPrecio.clear();
        txtStock.clear();
        if (txtBuscador != null) txtBuscador.clear();
        idSeleccionado = 0;
        tablaInventario.getSelectionModel().clearSelection();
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
    private void mostrarFormulario() { Navegacion.formulario(editorFormulario, "Inventario de artículos"); }
    @Override public void alSalir() { limpiar(null); }
    @FXML private void exportarExcel() {
        org.eesppj.sistemareportesapp.ui.ExportacionExcel.modulo(
            org.eesppj.sistemareportesapp.ui.ExportacionExcel.Modulo.ARTICULOS);
    }
}
