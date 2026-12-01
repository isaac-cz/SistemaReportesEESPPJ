package org.eesppj.sistemareportesapp.model;

import java.util.List;

/**
 * Contenedor de la cabecera + detalle de una Orden de Compra ya guardada,
 * usado para precargar la pantalla de generación cuando se entra en modo edición.
 */
public class OrdenCompraData {
    public int id;
    public Proveedor proveedor;
    public String concepto;
    public String fecha;
    public String tipoComprobante;
    public String numeroComprobante;
    public String tipoEmision;
    public String fechaEmision;
    public double subTotal;
    public double igv;
    public double total;
    public List<FilaOrdenCompra> detalles;
    public java.util.Map<Integer, CreditoPresupuestario> clasificadoresGasto = java.util.Map.of();
}
