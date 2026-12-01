package org.eesppj.sistemareportesapp.model;

import javafx.beans.property.*;

public class FilaOrdenServicio {
    private final StringProperty codigo;
    private final StringProperty unidadMedida;
    private final StringProperty descripcion;
    private final ObjectProperty<Double> total;

    public FilaOrdenServicio() {
        this.codigo = new SimpleStringProperty("-"); // Guión por defecto
        this.unidadMedida = new SimpleStringProperty("SERVICIO");
        this.descripcion = new SimpleStringProperty("");
        this.total = new SimpleObjectProperty<>(null);
    }

    // Getters de Properties (Para JavaFX)
    public StringProperty codigoProperty() { return codigo; }
    public StringProperty unidadMedidaProperty() { return unidadMedida; }
    public StringProperty descripcionProperty() { return descripcion; }
    public ObjectProperty<Double> totalProperty() { return total; }

    // Getters y Setters normales
    public String getCodigo() { return codigo.get(); }
    public void setCodigo(String c) { this.codigo.set(c); }

    public String getUnidadMedida() { return unidadMedida.get(); }
    public void setUnidadMedida(String u) { this.unidadMedida.set(u); }

    public String getDescripcion() { return descripcion.get(); }
    public void setDescripcion(String d) { this.descripcion.set(d); }

    public Double getTotal() { return total.get(); }
    public void setTotal(Double t) { this.total.set(t); }
}