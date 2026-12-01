package org.eesppj.sistemareportesapp.ui;
import javafx.scene.Scene;
import javafx.scene.Parent;
public final class NavegacionFinanzas {
    private NavegacionFinanzas() {}
    public static void mostrar(Scene scene, Parent vista, String ruta) {
        if (!Navegacion.abrir(ruta, "Dashboard")) scene.setRoot(vista);
    }
}
