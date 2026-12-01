package org.eesppj.sistemareportesapp.model;

public class Proveedor {
    private int id;
    private String ruc;
    private String senores;
    private String direccion;
    private String ciudad;
    private String telefono;

    public Proveedor(int id, String ruc, String senores, String direccion, String ciudad, String telefono) {
        this.id = id;
        this.ruc = ruc;
        this.senores = senores;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.telefono = telefono;
    }

    public Proveedor() {} // Constructor vacío

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getSenores() { return senores; }
    public void setSenores(String senores) { this.senores = senores; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
}