package org.eesppj.sistemareportesapp.model;

public class Personal {
    private int id;
    private String dni;
    private String nombresApellidos;
    private String centroCostoOficina;
    private String anioIngreso;
    private String situacion;
    private String tipoContrato;
    private String oficina = "";
    /** Constructor del módulo financiero: no sustituye el constructor original. */
    public Personal(int id, String dni, String nombres, String cargo, String oficina) {
        this(id, dni, nombres, cargo, null, null, null);
        this.oficina = oficina == null ? "" : oficina;
    }
    public String getOficina() { return oficina; }
    public void setOficina(String oficina) { this.oficina = oficina == null ? "" : oficina; }

    public Personal(int id, String dni, String nombresApellidos, String centroCostoOficina, String anioIngreso, String situacion, String tipoContrato) {
        this.id = id;
        this.dni = dni;
        this.nombresApellidos = nombresApellidos;
        this.centroCostoOficina = centroCostoOficina;
        this.anioIngreso = anioIngreso;
        this.situacion = situacion;
        this.tipoContrato = tipoContrato;
    }

    public Personal() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getNombresApellidos() { return nombresApellidos; }
    public void setNombresApellidos(String nombresApellidos) { this.nombresApellidos = nombresApellidos; }
    public String getCentroCostoOficina() { return centroCostoOficina; }
    public void setCentroCostoOficina(String centroCostoOficina) { this.centroCostoOficina = centroCostoOficina; }
    public String getAnioIngreso() { return anioIngreso; }
    public void setAnioIngreso(String anioIngreso) { this.anioIngreso = anioIngreso; }
    public String getSituacion() { return situacion; }
    public void setSituacion(String situacion) { this.situacion = situacion; }
    public String getTipoContrato() { return tipoContrato; }
    public void setTipoContrato(String tipoContrato) { this.tipoContrato = tipoContrato; }

    @Override
    public String toString() {
        return nombresApellidos + " - " + dni;
    }
}