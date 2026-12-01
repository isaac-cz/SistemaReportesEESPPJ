package org.eesppj.sistemareportesapp.ui;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.event.ActionEvent;
import org.eesppj.sistemareportesapp.controller.*;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.FichaAsignacionService;
import java.io.File;
import java.util.*;

/** Datos y selección en una ventana modal; la acción Generar Nuevo permite preparar otra ficha. */
public final class FichaAsignacionDialogo {
    private FichaAsignacionDialogo() { }
    public static void abrir(OficinaPatrimonial oficina,List<BienPatrimonial> bienes) {
        if(bienes.isEmpty()){PatrimonioController.aviso("Ficha de asignación","La oficina no tiene bienes para incluir en una ficha.");return;}
        Dialog<ButtonType> d=Dialogos.dialogo();d.setTitle("Ficha de asignación — "+oficina.nombre());
        d.getDialogPane().setPrefWidth(Math.min(900,Screen.getPrimary().getVisualBounds().getWidth()-80));
        TextField nombres=new TextField(),dni=new TextField(),correo=new TextField(),local=new TextField(),organo=new TextField(oficina.nombre()),direccion=new TextField(FichaAsignacionService.DIRECCION);
        nombres.setId("fichaNombres");dni.setId("fichaDni");correo.setId("fichaCorreo");local.setId("fichaLocal");organo.setEditable(false);direccion.setEditable(false);
        GridPane datos=new GridPane();datos.setMinWidth(0);datos.setHgap(12);datos.setVgap(8);ColumnConstraints c=new ColumnConstraints();c.setMinWidth(170);c.setPrefWidth(170);ColumnConstraints v=new ColumnConstraints();v.setMinWidth(0);v.setHgrow(Priority.ALWAYS);datos.getColumnConstraints().addAll(c,v);
        String[] etiquetas={"Nombres y apellidos:","Nro DNI:","Correo electrónico:","Órgano o unidad orgánica:","Local o sede:","Dirección:"};TextField[] campos={nombres,dni,correo,organo,local,direccion};
        for(int n=0;n<campos.length;n++){Label l=new Label(etiquetas[n]);l.setWrapText(true);campos[n].setMinWidth(0);datos.add(l,0,n);datos.add(campos[n],1,n);}
        Button buscar=new Button("Buscar / Lista de personal");buscar.getStyleClass().add("secondary-button");
        buscar.setOnAction(e->{try {
            FXMLLoader loader=new FXMLLoader(FichaAsignacionDialogo.class.getResource("/org/eesppj/sistemareportesapp/buscador_personal.fxml"));Parent root=loader.load();BuscadorPersonalController controller=loader.getController();controller.setTextoInicial(dni.getText());
            Stage selector=new Stage();selector.setTitle("Búsqueda y Selección de Personal");selector.initOwner(d.getDialogPane().getScene().getWindow());selector.initModality(Modality.WINDOW_MODAL);selector.setScene(new Scene(root));Apariencia.aplicar(selector.getScene());selector.showAndWait();
            Personal persona=controller.getPersonalSeleccionado();if(persona!=null){nombres.setText(persona.getNombresApellidos());dni.setText(persona.getDni());local.setText(persona.getCentroCostoOficina());}
        }catch(Exception ex){PatrimonioController.error(ex);}});
        SeleccionPatrimonial seleccion=new SeleccionPatrimonial(bienes,true);
        seleccion.setId("fichaBienes");
        VBox contenido=new VBox(10,new Label("DATOS DEL USUARIO"),buscar,datos,new Label("BIENES DE LA OFICINA — desmarque los que no desea incluir"),seleccion);
        contenido.setMinWidth(0);
        ScrollPane scroll=new ScrollPane(contenido);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(570);scroll.setPrefViewportWidth(820);scroll.getStyleClass().add("page-scroll");
        d.getDialogPane().setContent(scroll);ButtonType generar=new ButtonType("Generar ficha",ButtonBar.ButtonData.OK_DONE);d.getDialogPane().getButtonTypes().setAll(generar,ButtonType.CANCEL);
        d.getDialogPane().lookupButton(generar).addEventFilter(ActionEvent.ACTION,e->{
            try {
                FichaAsignacionService.validarUsuario(new FichaAsignacionService.Usuario(nombres.getText(),dni.getText(),correo.getText(),local.getText()));
                if(seleccion.seleccionados().isEmpty())throw new IllegalArgumentException("Marque al menos un bien para la ficha.");
                if(!PatrimonioController.confirmar("Confirmar generación de ficha", "Se generará una ficha de asignación para «"+nombres.getText()+"» con "+seleccion.seleccionados().size()+" bienes de «"+oficina.nombre()+"».")){e.consume();return;}
                File pdf=new FichaAsignacionService().generar(oficina,new FichaAsignacionService.Usuario(nombres.getText(),dni.getText(),correo.getText(),local.getText()),seleccion.seleccionados());
                if(resultado(pdf)) {e.consume();nombres.clear();dni.clear();correo.clear();local.clear();seleccion.marcarTodos();}
            }catch(Exception ex){e.consume();PatrimonioController.error(ex);}
        });d.showAndWait();
    }
    /** Mantiene el mensaje abierto si falla el visor o la apertura de la carpeta. */
    private static boolean resultado(File pdf) {
        Alert a=Dialogos.alerta(Alert.AlertType.INFORMATION);a.setTitle("Ficha de asignación generada");a.setHeaderText(null);a.setContentText("¡Ficha de asignación generada!\n¿Qué desea hacer a continuación?");
        ButtonType ver=new ButtonType("Ver / Imprimir PDF"),nuevo=new ButtonType("Generar Nuevo"),carpeta=new ButtonType("Mostrar en carpeta");a.getButtonTypes().setAll(ver,nuevo,carpeta);
        for(ButtonType tipo:List.of(ver,carpeta))a.getDialogPane().lookupButton(tipo).addEventFilter(ActionEvent.ACTION,e->{try{ArchivosGenerados.abrir(tipo==ver?pdf:ArchivosGenerados.carpeta(pdf));}catch(Exception ex){e.consume();PatrimonioController.error(ex);}});
        return a.showAndWait().orElse(nuevo)==nuevo;
    }
}
