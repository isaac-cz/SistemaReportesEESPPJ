package org.eesppj.sistemareportesapp.model;

import javafx.beans.property.*;

public class FilaOrdenCompra {
    private final StringProperty codigo;
    private final StringProperty cantidad;
    private final StringProperty unidadMedida;
    private final ObjectProperty<Articulo> articulo;
    private final StringProperty descripcionLibre; // Por si el usuario escribe un artículo nuevo
    private final StringProperty marca; // Marca del artículo (opcional, "-" si no tiene)
    private final ObjectProperty<Double> precioUnitario;
    private final ObjectProperty<Double> total;

    public FilaOrdenCompra() {
        this.codigo = new SimpleStringProperty("");
        this.cantidad = new SimpleStringProperty("");
        this.unidadMedida = new SimpleStringProperty("");
        this.articulo = new SimpleObjectProperty<>(null);
        this.descripcionLibre = new SimpleStringProperty("");
        this.marca = new SimpleStringProperty("-");
        this.precioUnitario = new SimpleObjectProperty<>(null);
        this.total = new SimpleObjectProperty<>(null);
    }

    // Getters para JavaFX Properties
    public StringProperty codigoProperty() { return codigo; }
    public StringProperty cantidadProperty() { return cantidad; }
    public StringProperty unidadMedidaProperty() { return unidadMedida; }
    public ObjectProperty<Articulo> articuloProperty() { return articulo; }
    public StringProperty descripcionLibreProperty() { return descripcionLibre; }
    public StringProperty marcaProperty() { return marca; }
    public ObjectProperty<Double> precioUnitarioProperty() { return precioUnitario; }
    public ObjectProperty<Double> totalProperty() { return total; }

    // Getters y Setters estándar
    public String getCodigo() { return codigo.get(); }
    public void setCodigo(String c) { this.codigo.set(c != null ? c : ""); }
    public String getCantidad() { return cantidad.get(); }
    public void setCantidad(String c) { this.cantidad.set(c); }
    public String getUnidadMedida() { return unidadMedida.get(); }
    public void setUnidadMedida(String u) { this.unidadMedida.set(u); }
    public Articulo getArticulo() { return articulo.get(); }
    public void setArticulo(Articulo a) {
        this.articulo.set(a);
        if (a != null) {
            this.setCodigo(String.valueOf(a.getId()));
            // Al elegir un artículo del catálogo, jalamos su marca (o guion si no tiene)
            String m = a.getMarca();
            this.setMarca((m != null && !m.trim().isEmpty()) ? m.trim() : "-");
        }
    }
    public String getDescripcionLibre() { return descripcionLibre.get(); }
    public void setDescripcionLibre(String d) { this.descripcionLibre.set(d); }
    public String getMarca() { return marca.get(); }
    public void setMarca(String m) { this.marca.set((m == null || m.trim().isEmpty()) ? "-" : m.trim()); }
    public Double getPrecioUnitario() { return precioUnitario.get(); }
    public void setPrecioUnitario(Double p) { this.precioUnitario.set(p); }
    public Double getTotal() { return total.get(); }
    public void setTotal(Double t) { this.total.set(t); }

    // Getter para JasperReports
    public String getDescripcionArticulo() {
        return articulo.get() != null ? articulo.get().getDescripcion() : descripcionLibre.get();
    }
}