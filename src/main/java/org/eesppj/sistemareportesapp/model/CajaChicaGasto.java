package org.eesppj.sistemareportesapp.model;

public class CajaChicaGasto {
    private int djPersonalId;
    private String djCargo = "", djOficina = "";
    public int getDjPersonalId() { return djPersonalId; }
    public void setDjPersonalId(int id) { djPersonalId = id; }
    public String getDjCargo() { return djCargo; }
    public void setDjCargo(String cargo) { djCargo = cargo == null ? "" : cargo; }
    public String getDjOficina() { return djOficina; }
    public void setDjOficina(String oficina) { djOficina = oficina == null ? "" : oficina; }
    private int id;
    private int periodoId;
    private String indicador;
    private String clasificador;
    private String situacion;
    private int proveedorId;
    private String proveedorNombre;
    private String tipoComprobante;
    private String naturalezaComprobante;
    private String numeroComprobante;
    private String fechaEmision;
    private String descripcion;
    private double opGravada;
    private double igv;
    private double importeTotal;
    private int esDeclaracionJurada;
    private String djDni;
    private String djNombres;
    // Añade esta variable junto a las demás:
    private String fechaRegistro;



    // Constructor, Getters y Setters completos

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getPeriodoId() { return periodoId; }
    public void setPeriodoId(int periodoId) { this.periodoId = periodoId; }
    public String getIndicador() { return indicador; }
    public void setIndicador(String indicador) { this.indicador = indicador; }
    public String getClasificador() { return clasificador; }
    public void setClasificador(String clasificador) { this.clasificador = clasificador; }
    public String getSituacion() { return situacion; }
    public void setSituacion(String situacion) { this.situacion = situacion; }
    public int getProveedorId() { return proveedorId; }
    public void setProveedorId(int proveedorId) { this.proveedorId = proveedorId; }
    public String getProveedorNombre() { return proveedorNombre; }
    public void setProveedorNombre(String proveedorNombre) { this.proveedorNombre = proveedorNombre; }
    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }
    public String getNaturalezaComprobante() { return naturalezaComprobante; }
    public void setNaturalezaComprobante(String naturalezaComprobante) { this.naturalezaComprobante = naturalezaComprobante; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public String getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(String fechaEmision) { this.fechaEmision = fechaEmision; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public double getOpGravada() { return opGravada; }
    public void setOpGravada(double opGravada) { this.opGravada = opGravada; }
    public double getIgv() { return igv; }
    public void setIgv(double igv) { this.igv = igv; }
    public double getImporteTotal() { return importeTotal; }
    public void setImporteTotal(double importeTotal) { this.importeTotal = importeTotal; }
    public int getEsDeclaracionJurada() { return esDeclaracionJurada; }
    public void setEsDeclaracionJurada(int esDeclaracionJurada) { this.esDeclaracionJurada = esDeclaracionJurada; }
    public String getDjDni() { return djDni; }
    public void setDjDni(String djDni) { this.djDni = djDni; }
    public String getDjNombres() { return djNombres; }
    public void setDjNombres(String djNombres) { this.djNombres = djNombres; }
    // Y añade sus métodos Getter y Setter al final:
    public String getFechaRegistro() {
        return fechaRegistro;
    }
    public void setFechaRegistro(String fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}