package org.eesppj.sistemareportesapp.model;

public class Articulo {
    private int id;
    private String descripcion;
    private String unidadMedida;
    private String marca;
    private Double precioUnitario; // Usamos Double (Wrapper) para permitir nulos
    private double stock;

    public Articulo(int id, String descripcion, String unidadMedida, String marca, Double precioUnitario, double stock) {
        this.id = id;
        this.descripcion = descripcion;
        this.unidadMedida = unidadMedida;
        this.marca = marca;
        this.precioUnitario = precioUnitario;
        this.stock = stock;
    }

    public Articulo() {}

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(String unidadMedida) { this.unidadMedida = unidadMedida; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public Double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Double precioUnitario) { this.precioUnitario = precioUnitario; }
    public double getStock() { return stock; }
    public void setStock(double stock) { this.stock = stock; }

    @Override
    public String toString() {
        // Si el artículo tiene marca, la mostramos separada por un guion. Si no, solo la descripción.
        if (marca != null && !marca.trim().isEmpty()) {
            return descripcion + " - " + marca;
        }
        return descripcion;
    }
}
