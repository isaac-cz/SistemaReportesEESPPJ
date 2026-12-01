package org.eesppj.sistemareportesapp.ui;

import javafx.event.ActionEvent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.eesppj.sistemareportesapp.dao.PeriodoDAO;
import org.eesppj.sistemareportesapp.model.Periodo;
import org.eesppj.sistemareportesapp.service.*;
import java.nio.file.Files;
import java.util.function.Consumer;

public final class InicioPeriodo {
    private InicioPeriodo() { }
    public static boolean iniciar() {
        Periodo actual=new PeriodoDAO().activo();
        Alert aviso=Dialogos.alerta(Alert.AlertType.WARNING);
        aviso.setTitle("Iniciar nuevo periodo");aviso.setHeaderText("¿Está seguro de iniciar un nuevo periodo?");
        aviso.setContentText("El nuevo periodo comenzará con cero documentos y la numeración de Compra, Servicio y PECOSA desde 0001.\n\n"
            +"Podrá seguir editando los documentos del periodo terminado seleccionándolo en cada generador.\n\n"
            +"Se guardarán sus carpetas Reportes_Excel y Reportes_PDF dentro de la carpeta con su denominación, junto con un Excel general de cierre de los siete módulos del Dashboard (sin Bienes Patrimoniales).\n\n"
            +"Se creará la carpeta del nuevo periodo con Reportes_Excel y Reportes_PDF. Los inventarios, stock, personal, proveedores y credenciales se conservarán. Se creará una copia de seguridad antes del cierre.");
        ButtonType continuar=new ButtonType("Continuar",ButtonBar.ButtonData.OK_DONE);
        aviso.getButtonTypes().setAll(continuar,ButtonType.CANCEL);
        if(aviso.showAndWait().orElse(ButtonType.CANCEL)!=continuar)return false;
        String anterior=actual.nombre();
        if(actual.inicial()) anterior=denominacion("Denominación del periodo terminado",valor->{
            String nombre=RutasPeriodo.validarNombre(valor);
            if(Files.exists(RutasPeriodo.carpeta(nombre)))throw new IllegalArgumentException("Ya existe una carpeta con ese nombre. Elija otra denominación.");
        });
        final String cerrado=anterior;
        denominacion("Denominación del nuevo periodo",valor->{
            try { CierrePeriodosService.cerrar(actual.id(),cerrado,valor); }
            catch(Exception e) { throw new IllegalStateException("No se pudo completar el cierre: "+e.getMessage(),e); }
        });
        Navegacion.actualizarPeriodo();
        Alert exito=Dialogos.alerta(Alert.AlertType.INFORMATION);exito.setTitle("Nuevo periodo iniciado");exito.setHeaderText(null);
        exito.setContentText("Periodo actual: "+new PeriodoDAO().activo()+".\n\nLa numeración comienza en 0001. Se conservaron los documentos y se guardó el Excel de cierre del periodo «"+cerrado+"».");
        exito.showAndWait();return true;
    }

    private static String denominacion(String titulo,Consumer<String> aceptar) {
        Dialog<String> dialogo=Dialogos.dialogo();dialogo.setTitle(titulo);dialogo.setHeaderText(titulo);
        dialogo.setResizable(false);dialogo.getDialogPane().setPrefWidth(470);
        TextField nombre=new TextField();nombre.setId("nombrePeriodo");nombre.setPromptText("Ej. PERIODO 2026");
        Label error=new Label();error.setWrapText(true);error.getStyleClass().add("danger");
        VBox contenido=new VBox(12,new Label("Esta denominación se usará en el selector y como nombre de carpeta."),nombre,error);
        dialogo.getDialogPane().setContent(contenido);
        ButtonType continuar=new ButtonType("Continuar",ButtonBar.ButtonData.OK_DONE);dialogo.getDialogPane().getButtonTypes().setAll(continuar);
        boolean[] valido={false};
        dialogo.setOnCloseRequest(e->{if(!valido[0])e.consume();});
        var preparar=dialogo.getOnShown();
        dialogo.setOnShown(e->{
            if(preparar!=null)preparar.handle(e);
            dialogo.getDialogPane().getScene().getWindow().addEventFilter(javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST,
                cierre->{if(!valido[0])cierre.consume();});
        });
        dialogo.getDialogPane().addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,e->{
            if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE)e.consume();
        });
        dialogo.getDialogPane().lookupButton(continuar).addEventFilter(ActionEvent.ACTION,e->{
            try { String texto=RutasPeriodo.validarNombre(nombre.getText());aceptar.accept(texto);nombre.setText(texto);valido[0]=true; }
            catch(Exception ex) { e.consume();valido[0]=false;error.setText(Errores.mensaje(ex));Errores.mostrar("No se pudo confirmar el periodo",ex); }
        });
        dialogo.setResultConverter(b->nombre.getText());
        return dialogo.showAndWait().filter(n->valido[0]).orElseThrow(()->new IllegalStateException("La denominación no se confirmó."));
    }
}
