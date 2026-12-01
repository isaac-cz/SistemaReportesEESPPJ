package org.eesppj.sistemareportesapp.model;

public class CreditoPresupuestario {
    private int id;
    private String clasificador;
    private String descripcion;

    public CreditoPresupuestario(int id, String clasificador, String descripcion) {
        this.id = id;
        this.clasificador = clasificador;
        this.descripcion = descripcion;
    }

    public int getId() { return id; }
    public String getClasificador() { return clasificador; }
    public String getDescripcion() { return descripcion; }

    // Este toString es vital para el buscador inteligente
    @Override
    public String toString() {
        return clasificador + " - " + descripcion;
    }
}