package org.eesppj.sistemareportesapp.util;

import org.eesppj.sistemareportesapp.model.Usuario;

/**
 * Mantiene en memoria el usuario que inició sesión mientras la aplicación está abierta.
 */
public class SesionActual {

    private static Usuario usuarioActual;

    private SesionActual() {}

    public static void iniciarSesion(Usuario usuario) {
        usuarioActual = usuario;
    }

    public static Usuario getUsuarioActual() {
        return usuarioActual;
    }

    public static boolean haySesionActiva() {
        return usuarioActual != null;
    }

    public static void cerrarSesion() {
        usuarioActual = null;
    }
}