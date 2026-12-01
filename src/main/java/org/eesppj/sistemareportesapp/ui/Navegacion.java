package org.eesppj.sistemareportesapp.ui;

import javafx.scene.Node;
import javafx.stage.Window;
import org.eesppj.sistemareportesapp.controller.MainController;

/** Puente de navegación para conservar los handlers de los módulos existentes. */
public final class Navegacion {
    private static MainController principal;
    private Navegacion() { }
    public static void registrar(MainController controlador) { principal = controlador; }
    public static Window ventana() { return principal == null ? null : principal.ventana(); }
    public static boolean abrir(String recurso, String titulo) {
        if (principal == null || ventana() == null) return false;
        principal.abrir(recurso, titulo);
        return true;
    }
    public static void actualizarPeriodo() { if(principal!=null)principal.actualizarPeriodo(); }
    public static boolean dashboard() { return abrir("menu-principal.fxml", "Dashboard"); }
    public static void formulario(Node contenido, String titulo) {
        if (principal != null) principal.formulario(contenido, titulo);
    }
    public static void cerrarFormulario() { if (principal != null) principal.cerrarFormulario(); }
    public static void aviso(String mensaje) { if (principal != null) principal.aviso(mensaje); }
}
