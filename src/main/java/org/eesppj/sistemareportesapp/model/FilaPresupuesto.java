package org.eesppj.sistemareportesapp.model;

import javafx.beans.property.*;

public class FilaPresupuesto {
    private final StringProperty mnemonico;
    private final StringProperty cadenaFuncional;
    private final StringProperty ffRb;
    private final ObjectProperty<CreditoPresupuestario> clasificador;
    private final ObjectProperty<Double> monto;

    public FilaPresupuesto() {
        // Valores por defecto según tu imagen
        this.mnemonico = new SimpleStringProperty("");
        this.cadenaFuncional = new SimpleStringProperty("");
        this.ffRb = new SimpleStringProperty("");
        this.clasificador = new SimpleObjectProperty<>(null);
        this.monto = new SimpleObjectProperty<>(null);
    }

    // Getters de Properties (Para JavaFX)
    public StringProperty mnemonicoProperty() { return mnemonico; }
    public StringProperty cadenaFuncionalProperty() { return cadenaFuncional; }
    public StringProperty ffRbProperty() { return ffRb; }
    public ObjectProperty<CreditoPresupuestario> clasificadorProperty() { return clasificador; }
    public ObjectProperty<Double> montoProperty() { return monto; }

    // Getters y Setters normales
    public String getMnemonico() { return mnemonico.get(); }
    public void setMnemonico(String mn) { this.mnemonico.set(mn); }
    public String getCadenaFuncional() { return cadenaFuncional.get(); }
    public void setCadenaFuncional(String c) { this.cadenaFuncional.set(c); }
    public String getFfRb() { return ffRb.get(); }
    public void setFfRb(String f) { this.ffRb.set(f); }
    public CreditoPresupuestario getClasificador() { return clasificador.get(); }
    public void setClasificador(CreditoPresupuestario c) { this.clasificador.set(c); }
    public Double getMonto() { return monto.get(); }
    public void setMonto(Double m) { this.monto.set(m); }
}