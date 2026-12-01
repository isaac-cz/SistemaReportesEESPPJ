package org.eesppj.sistemareportesapp.ui;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Node;
import java.util.Objects;

/** Apariencia compartida. No contiene validaciones ni acceso a datos. */
public final class Tema {
    private static boolean oscuro;
    private Tema() {}
    public static String css() {
        return Objects.requireNonNull(Tema.class.getResource("/org/eesppj/sistemareportesapp/css/app.css")).toExternalForm();
    }
    public static void aplicar(Parent root) {
        if (!root.getStyleClass().contains("app")) root.getStyleClass().add("app");
        if (!root.getStylesheets().contains(css())) root.getStylesheets().add(css());
        root.getStyleClass().remove("dark");
        if (oscuro) root.getStyleClass().add("dark");
    }
    public static void cambiar(boolean dark, Parent root) {
        oscuro = dark;
        Application.setUserAgentStylesheet(dark ? new PrimerDark().getUserAgentStylesheet() : new PrimerLight().getUserAgentStylesheet());
        limpiarTema(root);
        aplicar(root);
    }
    private static void limpiarTema(Parent root) {
        root.getStyleClass().remove("dark");
        for (Node child : root.getChildrenUnmodifiable()) if (child instanceof Parent parent) limpiarTema(parent);
    }
    public static void estado(Node node, String clase) {
        node.getStyleClass().removeAll("exito", "advertencia", "peligro", "neutro", "acento", "violeta");
        node.getStyleClass().add(clase);
    }
}
