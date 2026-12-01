package org.eesppj.sistemareportesapp.controller;

import javafx.beans.property.*;
import javafx.collections.*;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.eesppj.sistemareportesapp.dao.InventarioBandaDAO;
import org.eesppj.sistemareportesapp.model.RegistroBanda;
import org.eesppj.sistemareportesapp.ui.*;
import java.sql.SQLException;
import java.util.Locale;

/** CRUD propio: no reutiliza las restricciones ni sugerencias del inventario de artículos. */
public final class InventarioBandaController implements VistaModulo,Refrescable {
    @FXML private VBox editorFormulario;
    @FXML private TextField txtCantidad,txtBuscador;
    @FXML private TextArea txtDetalle,txtObservaciones;
    @FXML private TableView<RegistroBanda> tablaInventario;
    @FXML private TableColumn<RegistroBanda,Number> colId;
    @FXML private TableColumn<RegistroBanda,String> colCantidad,colDetalle,colObservaciones;
    private final InventarioBandaDAO dao=new InventarioBandaDAO();
    private final ObservableList<RegistroBanda> registros=FXCollections.observableArrayList();
    private Paginador<RegistroBanda> paginador;
    private int idSeleccionado;

    @FXML private void initialize() {
        colId.setCellValueFactory(e->new SimpleIntegerProperty(e.getValue().id()));
        colCantidad.setCellValueFactory(e->new SimpleStringProperty(e.getValue().cantidad()));
        colDetalle.setCellValueFactory(e->new SimpleStringProperty(e.getValue().detalle()));
        colObservaciones.setCellValueFactory(e->new SimpleStringProperty(e.getValue().observaciones()));
        tablaInventario.setItems(registros);
        paginador=Paginador.instalar(tablaInventario);Tablas.preparar(tablaInventario);
        txtBuscador.textProperty().addListener((o,a,b)->filtrar());
        refrescar();
    }
    @Override public void refrescar() {
        try { registros.setAll(dao.obtenerTodos());filtrar(); }
        catch(SQLException e) { error(e); }
    }
    private void filtrar() {
        String filtro=txtBuscador.getText()==null?"":txtBuscador.getText().strip().toLowerCase(Locale.ROOT);
        paginador.datos(registros.filtered(r->filtro.isEmpty() || String.valueOf(r.id()).contains(filtro)
                || (r.cantidad()!=null && r.cantidad().toLowerCase(Locale.ROOT).contains(filtro))
                || (r.detalle()!=null && r.detalle().toLowerCase(Locale.ROOT).contains(filtro))
                || (r.observaciones()!=null && r.observaciones().toLowerCase(Locale.ROOT).contains(filtro))));
    }
    @FXML private void abrirFormulario() { limpiar();mostrarFormulario(); }
    @FXML private void seleccionarRegistro() {
        RegistroBanda r=tablaInventario.getSelectionModel().getSelectedItem();
        if(r==null)return;
        idSeleccionado=r.id();txtCantidad.setText(r.cantidad());txtDetalle.setText(r.detalle());mostrarFormulario();
        txtObservaciones.setText(r.observaciones());
    }
    private void mostrarFormulario() { Navegacion.formulario(editorFormulario,"Inventario - Banda Sinfónica"); }
    private String opcional(String valor) { return valor==null || valor.isBlank()?null:valor; }
    @FXML private void guardar() {
        try {
            dao.guardar(new RegistroBanda(idSeleccionado,opcional(txtCantidad.getText()),opcional(txtDetalle.getText()),opcional(txtObservaciones.getText())));
            limpiar();refrescar();Navegacion.cerrarFormulario();
            Alert a=Dialogos.alerta(Alert.AlertType.INFORMATION);a.setTitle("Registro guardado");
            a.setHeaderText(null);a.setContentText("El registro de Banda Sinfónica se guardó correctamente.");a.showAndWait();
        } catch(SQLException e) { error(e); }
    }
    @FXML private void eliminar() {
        if(idSeleccionado==0) {
            Alert a=Dialogos.alerta(Alert.AlertType.WARNING);a.setTitle("Seleccione un registro");
            a.setHeaderText(null);a.setContentText("Seleccione el registro de Banda Sinfónica que desea eliminar.");a.showAndWait();return;
        }
        Alert a=Dialogos.alerta(Alert.AlertType.CONFIRMATION);a.setTitle("Confirmar eliminación");
        a.setHeaderText("¿Eliminar el registro seleccionado?");
        a.setContentText("Esta acción elimina el registro seleccionado del inventario de Banda Sinfónica.");
        if(a.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
        try { dao.eliminar(idSeleccionado);limpiar();refrescar();Navegacion.cerrarFormulario(); }
        catch(SQLException e) { error(e); }
    }
    @FXML private void limpiar() { idSeleccionado=0;txtCantidad.clear();txtDetalle.clear();txtObservaciones.clear();tablaInventario.getSelectionModel().clearSelection(); }
    @FXML private void regresarAlMenuPrincipal(ActionEvent e) { Navegacion.dashboard(); }
    @Override public void alSalir() { limpiar(); }
    private void error(Exception e) {
        e.printStackTrace();Alert a=Dialogos.alerta(Alert.AlertType.ERROR);a.setTitle("Error en Banda Sinfónica");
        a.setHeaderText("No se pudo completar la operación");a.setContentText(e.getMessage());a.showAndWait();
    }
    @FXML private void exportarExcel() {
        org.eesppj.sistemareportesapp.ui.ExportacionExcel.modulo(
            org.eesppj.sistemareportesapp.ui.ExportacionExcel.Modulo.BANDA);
    }
}
