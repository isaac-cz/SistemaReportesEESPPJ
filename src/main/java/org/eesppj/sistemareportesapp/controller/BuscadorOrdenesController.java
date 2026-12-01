package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Tablas;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.model.OrdenResumen;

import java.util.List;

/**
 * Buscador genérico y reutilizable para localizar una Orden de Compra, una Orden de
 * Servicio o un Pedido de Salida (PECOSA) ya guardado, y seleccionarlo para su edición.
 *
 * El controlador que abre este modal debe:
 *  1) Obtener la lista de {@link OrdenResumen} desde el DAO correspondiente
 *     (obtenerResumenes()).
 *  2) Llamar a setTitulo(...) y cargarDatos(...).
 *  3) Mostrar el modal con showAndWait().
 *  4) Leer getIdSeleccionado() al cerrar; si no es null, cargar esa orden para editar.
 */
public class BuscadorOrdenesController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtBuscar;
    @FXML private TableView<OrdenResumen> tablaOrdenes;
    @FXML private TableColumn<OrdenResumen, String> colNumero;
    @FXML private TableColumn<OrdenResumen, String> colFecha;
    @FXML private TableColumn<OrdenResumen, String> colReferencia;
    @FXML private TableColumn<OrdenResumen, String> colDetalle;
    @FXML private TableColumn<OrdenResumen, String> colTotal;

    private final ObservableList<OrdenResumen> listaCompleta = FXCollections.observableArrayList();
    private Integer idSeleccionado = null;

    @FXML
    public void initialize() {
        colNumero.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getNumeroFormateado()));
        colFecha.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getFecha() != null ? cd.getValue().getFecha() : ""));
        colReferencia.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getReferencia() != null ? cd.getValue().getReferencia() : ""));
        colDetalle.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getDetalleExtra() != null ? cd.getValue().getDetalleExtra() : ""));
        colTotal.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().getTotal() != null ? String.format("S/ %.2f", cd.getValue().getTotal()) : "-"));

        txtBuscar.textProperty().addListener((obs, oldV, newV) -> filtrar(newV));

        tablaOrdenes.setRowFactory(tv -> {
            TableRow<OrdenResumen> row = new TableRow<>();
            row.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !row.isEmpty()) {
                    seleccionarYCerrar(row.getItem());
                }
            });
            return row;
        });
            Paginador.instalar(tablaOrdenes);
        Tablas.preparar(tablaOrdenes);
    }

    public void setTitulo(String titulo) {
        if (lblTitulo != null) lblTitulo.setText(titulo);
    }

    public void cargarDatos(List<OrdenResumen> resumenes) {
        listaCompleta.setAll(resumenes);
        tablaOrdenes.setItems(listaCompleta);
    }

    private void filtrar(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            tablaOrdenes.setItems(listaCompleta);
            return;
        }
        String t = texto.trim().toLowerCase();
        ObservableList<OrdenResumen> filtrados = listaCompleta.filtered(o ->
                o.getNumeroFormateado().toLowerCase().contains(t) ||
                        (o.getReferencia() != null && o.getReferencia().toLowerCase().contains(t)) ||
                        (o.getDetalleExtra() != null && o.getDetalleExtra().toLowerCase().contains(t)) ||
                        (o.getJustificacion() != null && o.getJustificacion().toLowerCase().contains(t)) // Permite buscar por justificación
        );
        tablaOrdenes.setItems(filtrados);
    }

    @FXML
    void seleccionarOrden(ActionEvent event) {
        OrdenResumen seleccionada = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            Alert alert = Dialogos.alerta(Alert.AlertType.WARNING);
            alert.setTitle("Atención");
            alert.setHeaderText(null);
            alert.setContentText("Seleccione una fila de la tabla para continuar.");
            alert.showAndWait();
            return;
        }
        seleccionarYCerrar(seleccionada);
    }

    @FXML
    void cancelar(ActionEvent event) {
        this.idSeleccionado = null;
        cerrar();
    }

    private void seleccionarYCerrar(OrdenResumen seleccionada) {
        this.idSeleccionado = seleccionada.getId();
        cerrar();
    }

    private void cerrar() {
        Stage stage = (Stage) tablaOrdenes.getScene().getWindow();
        stage.close();
    }

    public Integer getIdSeleccionado() {
        return idSeleccionado;
    }

    public void configurarParaPecosa() {
        colTotal.setText("Justificación");
        colTotal.setPrefWidth(200);
        colTotal.setStyle("-fx-alignment: CENTER-LEFT;");
        colTotal.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().getJustificacion() != null ? cd.getValue().getJustificacion() : "-"
        ));
    }
}
