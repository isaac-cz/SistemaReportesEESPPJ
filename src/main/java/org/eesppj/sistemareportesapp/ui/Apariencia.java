package org.eesppj.sistemareportesapp.ui;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.scene.Scene;


public final class Apariencia {
    private static boolean oscuro;
    private Apariencia() { }

    public static void instalar() {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
    }

    public static void aplicar(Scene scene) {
        String css = Apariencia.class.getResource("/css/app.css").toExternalForm();
        if (!scene.getStylesheets().contains(css)) scene.getStylesheets().add(css);
    }

    public static boolean alternarTema() {
        oscuro = !oscuro;
        Application.setUserAgentStylesheet(oscuro
                ? new PrimerDark().getUserAgentStylesheet()
                : new PrimerLight().getUserAgentStylesheet());
        return oscuro;
    }
}
