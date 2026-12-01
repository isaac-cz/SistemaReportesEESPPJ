package org.eesppj.sistemareportesapp.ui;

import javafx.scene.control.*;
import org.eesppj.sistemareportesapp.dao.PeriodoDAO;
import org.eesppj.sistemareportesapp.model.Periodo;
import java.util.function.IntConsumer;

public final class SelectorPeriodo {
    private SelectorPeriodo() { }
    public static void preparar(ComboBox<Periodo> selector,IntConsumer seleccionar,Runnable limpiar) {
        PeriodoDAO periodos=new PeriodoDAO();
        selector.getItems().setAll(periodos.todos());
        selector.setValue(periodos.activo());seleccionar.accept(selector.getValue().id());
        boolean[] restaurando={false};
        selector.valueProperty().addListener((o,anterior,nuevo)->{
            if(restaurando[0] || nuevo==null || anterior==null || nuevo.id()==anterior.id())return;
            Alert aviso=Dialogos.alerta(Alert.AlertType.CONFIRMATION);
            aviso.setTitle("Cambiar periodo");aviso.setHeaderText(null);
            aviso.setContentText("¿Cambiar a «"+nuevo+"»?\n\nLos datos de este formulario que no se hayan guardado se descartarán. Los documentos guardados se conservarán.");
            ButtonType continuar=new ButtonType("Continuar",ButtonBar.ButtonData.OK_DONE);
            aviso.getButtonTypes().setAll(continuar,ButtonType.CANCEL);
            if(aviso.showAndWait().orElse(ButtonType.CANCEL)!=continuar) {
                restaurando[0]=true;selector.setValue(anterior);restaurando[0]=false;return;
            }
            seleccionar.accept(nuevo.id());limpiar.run();
        });
    }
}
