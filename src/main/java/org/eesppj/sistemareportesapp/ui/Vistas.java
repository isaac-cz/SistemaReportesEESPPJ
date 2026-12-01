package org.eesppj.sistemareportesapp.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;

public final class Vistas {
    private Vistas() {}
    public static Scene escena(Parent root) {
        Tema.aplicar(root);
        return new Scene(root);
    }
}
