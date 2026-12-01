package org.eesppj.sistemareportesapp.model;
import java.util.List;
/** Otros se conserva para la ficha, separado de las once columnas del inventario. */
public record BienPatrimonial(int id, int oficinaId, String codigo, String denominacion,
    String marca, String modelo, String color, String serie, String dimensiones,
    String situacion, String estado, String observaciones, String procedimiento, String otros) {
    public static final List<String> TITULOS = List.of("CÓDIGO PATRIMONIAL", "DENOMINACIÓN", "MARCA",
        "MODELO", "COLOR", "SERIE", "DIMENSIONES", "SITUACIÓN", "ESTADO DE CONSERVACIÓN", "OBSERVACIONES", "PROCEDIMIENTO");
    public List<String> valores() { return java.util.Arrays.asList(codigo,denominacion,marca,modelo,color,serie,
        dimensiones,situacion,estado,observaciones,procedimiento); }
    public String texto(int columna) { String v=valores().get(columna);return v==null?"":v; }
}
