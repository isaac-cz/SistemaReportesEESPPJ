package org.eesppj.sistemareportesapp.model;
public record OficinaPatrimonial(int id, String nombre) {
    @Override public String toString() { return nombre; }
}
