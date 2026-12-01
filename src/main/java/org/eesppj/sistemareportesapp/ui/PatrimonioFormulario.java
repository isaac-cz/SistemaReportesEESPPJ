package org.eesppj.sistemareportesapp.ui;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.eesppj.sistemareportesapp.controller.PatrimonioController;
import org.eesppj.sistemareportesapp.dao.PatrimonioDAO;
import org.eesppj.sistemareportesapp.model.*;
import java.util.*;

/** Editor en drawer; Otros se preserva al editar las once columnas visibles. */
public final class PatrimonioFormulario {
    private PatrimonioFormulario() { }
    public static void abrir(OficinaPatrimonial oficina,BienPatrimonial bien,PatrimonioDAO dao,Runnable actualizar) {
        VBox formulario=new VBox(10);formulario.getStyleClass().add("editor-form");
        Label titulo=new Label(oficina.nombre());titulo.setWrapText(true);formulario.getChildren().add(titulo);
        List<TextArea> campos=new ArrayList<>();
        for(int n=0;n<BienPatrimonial.TITULOS.size();n++) {
            TextArea texto=new TextArea(bien==null?"":bien.texto(n));texto.setPrefRowCount(n==1||n==9?2:1);texto.setWrapText(true);campos.add(texto);
            Label nombre=new Label(BienPatrimonial.TITULOS.get(n));nombre.getStyleClass().add("field-label");formulario.getChildren().addAll(nombre,texto);
        }
        Button guardar=new Button("Guardar / Actualizar"),eliminar=new Button("Eliminar registro");guardar.getStyleClass().add("primary-button");eliminar.getStyleClass().add("danger-button");eliminar.setDisable(bien==null);
        guardar.setOnAction(e->{try {
            String[] v=campos.stream().map(TextArea::getText).toArray(String[]::new);
            dao.guardar(new BienPatrimonial(bien==null?0:bien.id(),oficina.id(),v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],bien==null?"":bien.otros()));
            actualizar.run();Navegacion.cerrarFormulario();PatrimonioController.aviso("Registro guardado","El bien patrimonial se guardó correctamente.");
        }catch(Exception ex){PatrimonioController.error(ex);}});
        eliminar.setOnAction(e->{if(bien!=null&&PatrimonioController.confirmar("Eliminar bien","Se eliminará el bien «"+bien.denominacion()+"» de «"+oficina.nombre()+"». Esta acción no se puede deshacer."))try{dao.eliminarBien(bien.id(),oficina.id());actualizar.run();Navegacion.cerrarFormulario();}catch(Exception ex){PatrimonioController.error(ex);}});
        formulario.getChildren().addAll(guardar,eliminar);Navegacion.formulario(formulario,"Bien patrimonial");
    }
}
