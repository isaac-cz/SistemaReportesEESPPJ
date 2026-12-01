package org.eesppj.sistemareportesapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class EncargoImportes {
    public static final long MAXIMO = 99_999_999_999L;
    private EncargoImportes() {}
    public static long leer(String texto) {
        String valor = texto == null ? "" : texto.trim().replace(',', '.');
        if (!valor.matches("\\d{1,9}(\\.\\d{1,2})?"))
            throw new IllegalArgumentException("Ingrese un importe válido, sin separadores de miles y con hasta dos decimales.");
        try {
            long centimos = new BigDecimal(valor).movePointRight(2).longValueExact();
            if (centimos > MAXIMO) throw new IllegalArgumentException("El importe excede el máximo permitido.");
            return centimos;
        } catch (ArithmeticException e) { throw new IllegalArgumentException("Importe fuera de rango."); }
    }
    public static String numero(long centimos) { return BigDecimal.valueOf(centimos, 2).setScale(2, RoundingMode.UNNECESSARY).toPlainString(); }
    public static String soles(long centimos) { return "S/ " + numero(centimos); }
    private static final String[] UNIDADES = {"CERO", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE", "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE", "VEINTE", "VEINTIUNO", "VEINTIDÓS", "VEINTITRÉS", "VEINTICUATRO", "VEINTICINCO", "VEINTISÉIS", "VEINTISIETE", "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "", "VEINTE", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};
    public static String letras(long centimos) {
        if (centimos < 0 || centimos > MAXIMO) throw new IllegalArgumentException("Importe fuera de rango.");
        return "SON " + entero(centimos / 100) + " CON " + String.format(java.util.Locale.ROOT, "%02d", centimos % 100) + "/100 SOLES";
    }
    private static String entero(long n) {
        if (n < 30) return UNIDADES[(int)n];
        if (n < 100) return DECENAS[(int)n / 10] + (n % 10 == 0 ? "" : " Y " + entero(n % 10));
        if (n == 100) return "CIEN";
        if (n < 1000) return CENTENAS[(int)n / 100] + (n % 100 == 0 ? "" : " " + entero(n % 100));
        if (n < 1_000_000) return (n / 1000 == 1 ? "MIL" : apocopar(entero(n / 1000)) + " MIL") + (n % 1000 == 0 ? "" : " " + entero(n % 1000));
        return (n / 1_000_000 == 1 ? "UN MILLÓN" : apocopar(entero(n / 1_000_000)) + " MILLONES") + (n % 1_000_000 == 0 ? "" : " " + entero(n % 1_000_000));
    }
    private static String apocopar(String s) { return s.endsWith("VEINTIUNO") ? s.substring(0,s.length()-9)+"VEINTIÚN" : s.endsWith("UNO") ? s.substring(0,s.length()-3)+"UN" : s; }
}
