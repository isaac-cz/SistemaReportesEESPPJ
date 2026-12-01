package org.eesppj.sistemareportesapp.model;

import java.time.LocalDate;

/** Todos los importes se expresan en céntimos; no se usa double para los cálculos. */
public record EncargoGasto(long id, long encargoId, Tipo tipo, String comprobante,
        String naturaleza, String numero, LocalDate fecha, LocalDate fechaRegistro,
        String proveedorDocumento, String proveedor, String descripcion,
        long gravada, long igv, long importe, String observaciones, String situacion,
        String tipoGasto) {
    public EncargoGasto {
        tipoGasto = tipoGasto == null ? "" : tipoGasto.trim();
    }
    /** Conserva la compatibilidad con registros y llamadas anteriores. */
    public EncargoGasto(long id, long encargoId, Tipo tipo, String comprobante,
            String naturaleza, String numero, LocalDate fecha, LocalDate fechaRegistro,
            String proveedorDocumento, String proveedor, String descripcion,
            long gravada, long igv, long importe, String observaciones, String situacion) {
        this(id, encargoId, tipo, comprobante, naturaleza, numero, fecha, fechaRegistro,
                proveedorDocumento, proveedor, descripcion, gravada, igv, importe,
                observaciones, situacion, "");
    }
    public enum Tipo {
        COMPROBANTE("Comprobante"), DJ("Declaración Jurada");
        private final String etiqueta;
        Tipo(String etiqueta) { this.etiqueta = etiqueta; }
        @Override public String toString() { return etiqueta; }
    }
    public String documentoCompleto() {
        return tipo == Tipo.DJ ? "DECLARACIÓN JURADA" : comprobante + " " + naturaleza + " N° " + numero;
    }
}
