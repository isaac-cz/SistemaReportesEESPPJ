package org.eesppj.sistemareportesapp.model;

import java.util.List;

/**
 * Contenedor de la cabecera + detalle de una Orden de Servicio ya guardada,
 * usado para precargar la pantalla de generación cuando se entra en modo edición.
 */
public class OrdenServicioData {
    public int id;
    public Proveedor proveedor;
    public String referencia;
    public String fecha;
    public String tipoComprobante;
    public int aplicaRetencion;
    public String numeroComprobante;
    public String tipoEmision;
    public String fechaEmision;
    public String ppd;
    public double subTotal;
    public double impuesto;
    public double total;
    public List<FilaOrdenServicio> detalles;
    public java.util.Map<Integer, CreditoPresupuestario> clasificadoresGasto = java.util.Map.of();
}
