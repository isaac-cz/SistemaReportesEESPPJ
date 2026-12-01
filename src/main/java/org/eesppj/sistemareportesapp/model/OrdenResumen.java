package org.eesppj.sistemareportesapp.model;

public class OrdenResumen {
    private final int id;
    private final String fecha;
    private final String referencia;
    private final String detalleExtra;
    private final Double total;
    private final String justificacion;

    // Constructor original (usado por Compras y Servicios)
    public OrdenResumen(int id, String fecha, String referencia, String detalleExtra, Double total) {
        this.id = id;
        this.fecha = fecha;
        this.referencia = referencia;
        this.detalleExtra = detalleExtra;
        this.total = total;
        this.justificacion = "";
    }

    // Nuevo constructor (usado por PECOSA)
    public OrdenResumen(int id, String fecha, String referencia, String detalleExtra, Double total, String justificacion) {
        this.id = id;
        this.fecha = fecha;
        this.referencia = referencia;
        this.detalleExtra = detalleExtra;
        this.total = total;
        this.justificacion = justificacion;
    }

    public int getId() { return id; }
    public String getFecha() { return fecha; }
    public String getReferencia() { return referencia; }
    public String getDetalleExtra() { return detalleExtra; }
    public Double getTotal() { return total; }
    public String getJustificacion() { return justificacion; }

    public String getNumeroFormateado() {
        return String.format("%04d", id);
    }
}