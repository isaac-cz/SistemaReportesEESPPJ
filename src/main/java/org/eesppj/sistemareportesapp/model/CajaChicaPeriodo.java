package org.eesppj.sistemareportesapp.model;

public class CajaChicaPeriodo {
    private int id;
    private String periodo;
    private String estado;
    private double montoApertura;
    private double totalGastado;
    private double saldoActual;
    private String responsable;

    // FECHAS DE AUDITORÍA
    private String fechaEmision;
    private String fechaCierre;
    private String fechaReapertura;   // <-- NUEVO
    private String fechaNuevoCierre;  // <-- NUEVO

    public CajaChicaPeriodo() {}

    public CajaChicaPeriodo(int id, String periodo, String estado, double montoApertura, double totalGastado, double saldoActual, String responsable) {
        this.id = id;
        this.periodo = periodo;
        this.estado = estado;
        this.montoApertura = montoApertura;
        this.totalGastado = totalGastado;
        this.saldoActual = saldoActual;
        this.responsable = responsable;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPeriodo() { return periodo; }
    public void setPeriodo(String periodo) { this.periodo = periodo; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public double getMontoApertura() { return montoApertura; }
    public void setMontoApertura(double montoApertura) { this.montoApertura = montoApertura; }

    public double getTotalGastado() { return totalGastado; }
    public void setTotalGastado(double totalGastado) { this.totalGastado = totalGastado; }

    public double getSaldoActual() { return saldoActual; }
    public void setSaldoActual(double saldoActual) { this.saldoActual = saldoActual; }

    public String getResponsable() { return responsable; }
    public void setResponsable(String responsable) { this.responsable = responsable; }

    public String getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(String fechaEmision) { this.fechaEmision = fechaEmision; }

    public String getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(String fechaCierre) { this.fechaCierre = fechaCierre; }

    public String getFechaReapertura() { return fechaReapertura; }
    public void setFechaReapertura(String fechaReapertura) { this.fechaReapertura = fechaReapertura; }

    public String getFechaNuevoCierre() { return fechaNuevoCierre; }
    public void setFechaNuevoCierre(String fechaNuevoCierre) { this.fechaNuevoCierre = fechaNuevoCierre; }
}