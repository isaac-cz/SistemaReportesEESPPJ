package org.eesppj.sistemareportesapp.model;

import java.util.List;

/**
 * Contenedor de la cabecera + detalle de un Pedido-Comprobante de Salida (PECOSA)
 * ya guardado, usado para precargar la pantalla de generación en modo edición.
 */
public class ReporteData {
    public int id;
    public String entregarA;
    public String centroCosto;
    public String destino;
    public String justificacion;
    public String fecha;
    public List<FilaReporte> detalles;
}
