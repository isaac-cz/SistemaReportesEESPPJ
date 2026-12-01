package org.eesppj.sistemareportesapp.model;

/** Datos opcionales del inventario independiente; cantidad conserva el texto ingresado. */
public record RegistroBanda(int id, String cantidad, String detalle, String observaciones) { }
