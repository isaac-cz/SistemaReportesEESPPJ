package org.eesppj.sistemareportesapp.model;

import javafx.beans.property.*;

public class FilaReporte {
    private final IntegerProperty numero;
    private final StringProperty cantidadSolicitada;
    private final StringProperty unidadMedida;
    private final ObjectProperty<Articulo> articulo;
    private final StringProperty marca;
    private final StringProperty cantidadDespachada;
    private final ObjectProperty<Double> precioUnitario;
    private final ObjectProperty<Double> total;
    private final StringProperty documentoFuente;

    public FilaReporte(int numero) {
        this.numero = new SimpleIntegerProperty(numero);
        this.cantidadSolicitada = new SimpleStringProperty("");
        this.unidadMedida = new SimpleStringProperty("");
        this.articulo = new SimpleObjectProperty<>(null);
        this.marca = new SimpleStringProperty("");
        this.cantidadDespachada = new SimpleStringProperty("");
        this.precioUnitario = new SimpleObjectProperty<>(null);
        this.total = new SimpleObjectProperty<>(null);
        this.documentoFuente = new SimpleStringProperty("EXP. ");
    }
    // Constructor vacío para rellenar el PDF
    public FilaReporte() {
        this.numero = new SimpleIntegerProperty(0); // 0 servirá como bandera de fila vacía
        this.cantidadSolicitada = new SimpleStringProperty("");
        this.unidadMedida = new SimpleStringProperty("");
        this.articulo = new SimpleObjectProperty<>(null);
        this.marca = new SimpleStringProperty("");
        this.cantidadDespachada = new SimpleStringProperty("");
        this.precioUnitario = new SimpleObjectProperty<>(null);
        this.total = new SimpleObjectProperty<>(null);
        this.documentoFuente = new SimpleStringProperty(""); // Completamente vacío
    }

    // Getters para las Properties (necesario para JavaFX)
    public IntegerProperty numeroProperty() { return numero; }
    public StringProperty cantidadSolicitadaProperty() { return cantidadSolicitada; }
    public StringProperty unidadMedidaProperty() { return unidadMedida; }
    public ObjectProperty<Articulo> articuloProperty() { return articulo; }
    public StringProperty marcaProperty() { return marca; }
    public StringProperty cantidadDespachadaProperty() { return cantidadDespachada; }
    public ObjectProperty<Double> precioUnitarioProperty() { return precioUnitario; }
    public ObjectProperty<Double> totalProperty() { return total; }
    public StringProperty documentoFuenteProperty() { return documentoFuente; }

    // Getters y Setters normales
    public Articulo getArticulo() { return articulo.get(); }
    public void setArticulo(Articulo a) { this.articulo.set(a); }

    public void setUnidadMedida(String u) { this.unidadMedida.set(u); }
    public void setMarca(String m) { this.marca.set(m); }
    public void setPrecioUnitario(Double p) { this.precioUnitario.set(p); }
    public String getCantidadDespachada() { return cantidadDespachada.get(); }
    public void setTotal(Double t) { this.total.set(t); }
    // --- GETTERS ESTÁNDAR PARA JASPER REPORTS ---
    public Integer getNumero() {
        return numero.get() == 0 ? null : numero.get();
    }
    public String getCantidadSolicitada() { return cantidadSolicitada.get(); }
    public String getUnidadMedida() { return unidadMedida.get(); }
    public String getDescripcionArticulo() { return articulo.get() != null ? articulo.get().getDescripcion() : ""; }
    public String getMarca() { return marca.get(); }
    // getCantidadDespachada() ya lo tenías creado arriba
    public Double getPrecioUnitario() { return precioUnitario.get(); }
    public Double getTotal() { return total.get(); }
    public String getDocumentoFuente() { return documentoFuente.get(); }
}