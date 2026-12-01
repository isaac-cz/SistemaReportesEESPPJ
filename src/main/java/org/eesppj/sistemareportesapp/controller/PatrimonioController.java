package org.eesppj.sistemareportesapp.controller;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.stage.FileChooser;
import org.eesppj.sistemareportesapp.dao.PatrimonioDAO;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.ImportadorPatrimonio;
import org.eesppj.sistemareportesapp.ui.*;
import java.io.File;
import java.util.*;

public final class PatrimonioController implements Refrescable,VistaModulo {
    @FXML private ComboBox<OficinaPatrimonial> cmbOficina;
    @FXML private TextField txtBuscador;
    @FXML private TableView<BienPatrimonial> tablaBienes;
    @FXML private Button btnNuevo,btnRenombrar,btnEliminar,btnImportar,btnFicha,btnTrasladar;
    private final PatrimonioDAO dao=new PatrimonioDAO();
    private final ObservableList<BienPatrimonial> registros=FXCollections.observableArrayList();
    private Paginador<BienPatrimonial> paginador;
    @FXML private void initialize() {
        for(int n=0;n<BienPatrimonial.TITULOS.size();n++) {final int campo=n;
            TableColumn<BienPatrimonial,String> col=new TableColumn<>(BienPatrimonial.TITULOS.get(n));
            col.setPrefWidth(n==1||n==9?260:175);col.setMinWidth(130);col.setCellValueFactory(v->new SimpleStringProperty(v.getValue().texto(campo)));
            col.setCellFactory(v->new TableCell<>(){@Override protected void updateItem(String texto,boolean vacio){super.updateItem(texto,vacio);setText(vacio?null:texto);setTooltip(vacio||texto==null?null:new Tooltip(texto));}});
            tablaBienes.getColumns().add(col);
        }
        tablaBienes.setItems(registros);paginador=Paginador.instalar(tablaBienes);Tablas.preparar(tablaBienes);
        txtBuscador.textProperty().addListener((o,a,b)->filtrar());
        cmbOficina.valueProperty().addListener((o,a,b)->{Navegacion.cerrarFormulario();txtBuscador.clear();cargarBienes();});refrescar();
    }
    @Override public void refrescar() {
        int id=cmbOficina.getValue()==null?0:cmbOficina.getValue().id();
        try {cmbOficina.getItems().setAll(dao.oficinas());cmbOficina.setValue(cmbOficina.getItems().stream().filter(o->o.id()==id).findFirst().orElse(cmbOficina.getItems().isEmpty()?null:cmbOficina.getItems().get(0)));cargarBienes();}
        catch(Exception e){error(e);}
    }
    private void cargarBienes() {
        boolean sin=cmbOficina.getValue()==null;
        for(Button b:List.of(btnNuevo,btnRenombrar,btnEliminar,btnImportar,btnFicha,btnTrasladar))b.setDisable(sin);
        try {registros.setAll(sin?List.of():dao.bienes(cmbOficina.getValue().id()));filtrar();}catch(Exception e){error(e);}
    }
    private void filtrar(){String q=txtBuscador.getText().strip().toLowerCase(Locale.ROOT);paginador.datos(registros.filtered(b->b.valores().stream().anyMatch(v->v!=null&&v.toLowerCase(Locale.ROOT).contains(q))||q.isEmpty()));}
    @FXML private void nuevo(){if(cmbOficina.getValue()!=null)PatrimonioFormulario.abrir(cmbOficina.getValue(),null,dao,this::cargarBienes);}
    @FXML private void editar(MouseEvent e){if(e.getClickCount()==2&&tablaBienes.getSelectionModel().getSelectedItem()!=null)PatrimonioFormulario.abrir(cmbOficina.getValue(),tablaBienes.getSelectionModel().getSelectedItem(),dao,this::cargarBienes);}
    @FXML private void agregarOficina(){nombreOficina(false);}
    @FXML private void renombrarOficina(){nombreOficina(true);}
    private void nombreOficina(boolean editar) {
        OficinaPatrimonial actual=cmbOficina.getValue();if(editar&&actual==null)return;
        Dialog<String> d=Dialogos.dialogo();d.setTitle(editar?"Editar nombre de oficina":"Agregar oficina");
        TextField nombre=new TextField(editar?actual.nombre():"");nombre.setPromptText("Nombre de la oficina");
        d.setHeaderText(editar?"Se cambiará solo el nombre; sus bienes se conservarán.":"Se creará una oficina vacía con las once columnas del inventario.");
        d.getDialogPane().setContent(nombre);d.getDialogPane().getButtonTypes().setAll(ButtonType.OK,ButtonType.CANCEL);
        d.setResultConverter(b->b==ButtonType.OK?nombre.getText():null);
        d.showAndWait().ifPresent(n->{try{if(editar)dao.renombrarOficina(actual.id(),n);else{int id=dao.crearOficina(n);refrescar();cmbOficina.getItems().stream().filter(o->o.id()==id).findFirst().ifPresent(cmbOficina::setValue);}refrescar();}catch(Exception e){error(e);}});
    }
    @FXML private void eliminarOficina() {
        OficinaPatrimonial o=cmbOficina.getValue();if(o==null)return;
        if(!confirmar("Eliminar oficina", "Se eliminará «"+o.nombre()+"» y sus "+registros.size()+" bienes. Esta acción no se puede deshacer. Puede trasladar los bienes antes de eliminar la oficina."))return;
        try{dao.eliminarOficina(o.id());refrescar();}catch(Exception e){error(e);}
    }
    @FXML private void importar() {
        OficinaPatrimonial o=cmbOficina.getValue();if(o==null)return;
        FileChooser chooser=new FileChooser();chooser.setTitle("Importar bienes — Anexo 007");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel", "*.xlsx","*.xls"));
        File archivo=chooser.showOpenDialog(Navegacion.ventana());if(archivo==null)return;
        try {
            List<ImportadorPatrimonio.Hoja> hojas=ImportadorPatrimonio.hojas(archivo);
            if(hojas.isEmpty())throw new IllegalArgumentException("El Excel no contiene hojas de oficinas.");
            Dialog<ImportadorPatrimonio.Hoja> d=Dialogos.dialogo();d.setTitle("Elegir hoja para importar");d.setHeaderText("Destino: "+o.nombre());
            ComboBox<ImportadorPatrimonio.Hoja> lista=new ComboBox<>(FXCollections.observableArrayList(hojas));lista.setMaxWidth(Double.MAX_VALUE);
            lista.setValue(hojas.stream().filter(h->h.oficina().equalsIgnoreCase(o.nombre())).findFirst().orElse(hojas.get(0)));
            d.getDialogPane().setContent(lista);d.getDialogPane().getButtonTypes().setAll(ButtonType.OK,ButtonType.CANCEL);d.setResultConverter(b->b==ButtonType.OK?lista.getValue():null);
            var elegida=d.showAndWait();if(elegida.isEmpty())return;
            var datos=ImportadorPatrimonio.leer(archivo,elegida.get().nombre(),o.id());
            if(datos.isEmpty())throw new IllegalArgumentException("No se encontraron bienes numerados a partir de la fila 13 en esta hoja.");
            if(!confirmar("Confirmar importación", "Se leerán "+datos.size()+" bienes de «"+elegida.get().oficina()+"» y se añadirán a «"+o.nombre()+"». Se conservan los registros actuales y se omiten filas ya importadas. El Excel no será modificado."))return;
            int nuevos=dao.importar(o.id(),datos);cargarBienes();aviso("Importación completada",nuevos+" bienes añadidos; "+(datos.size()-nuevos)+" filas ya importadas omitidas.");
        }catch(Exception e){error(e);}
    }
    @FXML private void trasladar() {
        OficinaPatrimonial origen=cmbOficina.getValue();if(origen==null)return;
        try {
            var destinos=dao.oficinas().stream().filter(o->o.id()!=origen.id()).toList();if(destinos.isEmpty()||registros.isEmpty()){aviso("Trasladar bienes","Se requieren bienes en esta oficina y otra oficina de destino.");return;}
            Dialog<ButtonType> d=Dialogos.dialogo();d.setTitle("Trasladar bienes a otra oficina");
            ComboBox<OficinaPatrimonial> destino=new ComboBox<>(FXCollections.observableArrayList(destinos));destino.setPromptText("Seleccione la oficina de destino");destino.setMaxWidth(Double.MAX_VALUE);
            SeleccionPatrimonial seleccion=new SeleccionPatrimonial(List.copyOf(registros),false);
            destino.setId("trasladoDestino");seleccion.setId("trasladoSeleccion");
            javafx.scene.layout.VBox contenido=new javafx.scene.layout.VBox(12,new Label("Origen: "+origen.nombre()),new Label("Oficina de destino:"),destino,seleccion);
            d.getDialogPane().setContent(contenido);d.getDialogPane().setPrefWidth(780);ButtonType mover=new ButtonType("Confirmar traslado",ButtonBar.ButtonData.OK_DONE);d.getDialogPane().getButtonTypes().setAll(mover,ButtonType.CANCEL);
            d.getDialogPane().lookupButton(mover).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
                try {if(destino.getValue()==null||seleccion.seleccionados().isEmpty()){aviso("Seleccione destino y bienes","Marque al menos un bien y elija una oficina de destino.");e.consume();return;}
                    if(!confirmar("Confirmar traslado", "Se trasladarán "+seleccion.seleccionados().size()+" bienes de «"+origen.nombre()+"» a «"+destino.getValue().nombre()+"». Sus datos e identificadores se conservarán.")){e.consume();return;}
                    dao.trasladar(origen.id(),destino.getValue().id(),seleccion.seleccionados().stream().map(BienPatrimonial::id).toList());cargarBienes();aviso("Traslado completado","Los bienes ya están en la oficina de destino.");
                }catch(Exception ex){e.consume();error(ex);}
            });d.showAndWait();
        }catch(Exception e){error(e);}
    }
    @FXML private void ficha(){if(cmbOficina.getValue()!=null)try{FichaAsignacionDialogo.abrir(cmbOficina.getValue(),dao.bienes(cmbOficina.getValue().id()));}catch(Exception e){error(e);}}
    @FXML private void exportarExcel() {
        try { ExportacionPatrimonio.abrir(dao.oficinas()); } catch (Exception e) { error(e); }
    }
    @FXML private void dashboard(){Navegacion.dashboard();}
    @Override public void alSalir(){Navegacion.cerrarFormulario();}
    public static boolean confirmar(String titulo,String mensaje){Alert a=Dialogos.alerta(Alert.AlertType.CONFIRMATION);a.setTitle(titulo);a.setHeaderText(null);a.setContentText(mensaje);return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    public static void aviso(String titulo,String mensaje){Alert a=Dialogos.alerta(Alert.AlertType.INFORMATION);a.setTitle(titulo);a.setHeaderText(null);a.setContentText(mensaje);a.showAndWait();}
    public static void error(Exception e){e.printStackTrace();Alert a=Dialogos.alerta(Alert.AlertType.ERROR);a.setTitle("Inventario patrimonial");a.setHeaderText("No se pudo completar la operación");a.setContentText(org.eesppj.sistemareportesapp.ui.Errores.mensaje(e));a.showAndWait();}
}
