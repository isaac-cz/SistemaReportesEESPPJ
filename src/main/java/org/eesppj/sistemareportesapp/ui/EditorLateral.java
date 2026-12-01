package org.eesppj.sistemareportesapp.ui;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Modality;
public final class EditorLateral {
    private EditorLateral() {}
    public static void abrir(Node origen, VBox formulario, String titulo) {
        if (origen.getScene() != null && Navegacion.ventana() == origen.getScene().getWindow()) {
            Navegacion.formulario(formulario, titulo);
        } else {
            Stage stage = new Stage();
            if (origen.getScene() != null) stage.initOwner(origen.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL); stage.setTitle(titulo);
            stage.setScene(Vistas.escena(formulario)); stage.show();
        }
    }
    public static void cerrar(Node origen) {
        if (origen.getScene() == null) return;
        if (Navegacion.ventana() == origen.getScene().getWindow()) Navegacion.cerrarFormulario();
        else if (origen.getScene().getWindow() instanceof Stage stage) stage.close();
    }
}
