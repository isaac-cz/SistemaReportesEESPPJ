package org.eesppj.sistemareportesapp.service;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import org.eesppj.sistemareportesapp.model.EncargoRendicion;
import org.eesppj.sistemareportesapp.ui.Dialogos;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** El 10 % es una advertencia de interfaz, nunca una condición para persistir. */
public final class EncargoAvisos {
    private EncargoAvisos() {}
    public static boolean supera(EncargoRendicion r) { return r.totalDJ()>r.limiteDJ(); }
    public static String porcentaje(EncargoRendicion r) {
        return BigDecimal.valueOf(r.totalDJ()).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(r.encargo().recibido()),2,RoundingMode.HALF_UP).toPlainString();
    }
    public static void informar(Node origen,EncargoRendicion r) {
        if(!supera(r))return;
        Alert alerta=Dialogos.alerta(Alert.AlertType.WARNING,
                "El cambio ya se guardó.\n\n"+
                "Las declaraciones juradas acumuladas superan el 10 % previsto para este encargo. " +
                "Este registro queda fuera del porcentaje indicado.\n\n"+
                "Acumulado DJ: "+EncargoImportes.soles(r.totalDJ())+" ("+porcentaje(r)+" %)\n"+
                "Referencia del 10 %: "+EncargoImportes.soles(r.limiteDJ())+"\n"+
                "Exceso sobre la referencia: "+EncargoImportes.soles(r.totalDJ()-r.limiteDJ()),ButtonType.OK);
        alerta.setTitle("Advertencia de declaraciones juradas");
        alerta.setHeaderText("Se superó la referencia del 10 %");
        if(origen!=null && origen.getScene()!=null)alerta.initOwner(origen.getScene().getWindow());
        alerta.showAndWait();
    }
}
