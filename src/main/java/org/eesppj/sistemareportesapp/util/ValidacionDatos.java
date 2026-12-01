package org.eesppj.sistemareportesapp.util;

/** Validaciones de entrada compartidas; conserva los ceros iniciales del documento. */
public final class ValidacionDatos {
    private ValidacionDatos() { }
    public static String texto(String valor) { return valor == null ? "" : valor.trim(); }
    public static String requerido(String valor, String campo) {
        String t = texto(valor);
        if (t.isEmpty()) throw new IllegalArgumentException("Ingrese " + campo + ".");
        return t;
    }
    public static String dni(String valor) {
        String t = requerido(valor, "el DNI");
        if (!t.matches("[0-9]{8}")) throw new IllegalArgumentException("El DNI debe tener exactamente 8 dígitos numéricos.");
        return t;
    }
    public static String documentoProveedor(String valor) {
        String t = requerido(valor, "el RUC o DNI");
        if (!t.matches("(?:[0-9]{8}|[0-9]{10}|[0-9]{11})"))
            throw new IllegalArgumentException("Ingrese 8 dígitos para DNI, o 10 u 11 para RUC; solo números.");
        return t;
    }
    public static String correo(String valor) {
        String t = requerido(valor, "el correo electrónico");
        if (!t.contains("@")) throw new IllegalArgumentException("El correo electrónico debe incluir @.");
        return t;
    }
}
