package org.eesppj.sistemareportesapp.model;

import java.time.LocalDate;


public record EncargoInterno(long id, int personalId, String responsable, String dni,
        String cargo, String oficina, String actividad, LocalDate fechaActividad,
        long recibido, LocalDate fechaApertura, LocalDate fechaRendicion,
        String documento, String estado) {
    public boolean abierto() { return "ABIERTO".equals(estado); }
    @Override public String toString() {
        return "EI-" + String.format("%06d", id) + " · " + actividad + " · " + fechaActividad + " · " + estado;
    }
}
