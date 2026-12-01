package org.eesppj.sistemareportesapp.model;

public record Periodo(int id, String nombre, boolean terminado) {
    public boolean inicial() { return nombre == null || nombre.isBlank(); }
    @Override public String toString() { return inicial() ? "Periodo actual (sin denominación)" : nombre; }
}
