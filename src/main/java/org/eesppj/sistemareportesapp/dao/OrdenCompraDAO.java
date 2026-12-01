package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Articulo;
import org.eesppj.sistemareportesapp.model.FilaOrdenCompra;
import org.eesppj.sistemareportesapp.model.OrdenCompraData;
import org.eesppj.sistemareportesapp.model.OrdenResumen;
import org.eesppj.sistemareportesapp.model.Proveedor;

import org.eesppj.sistemareportesapp.model.FilaPresupuesto;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrdenCompraDAO {
    private final NumeracionPeriodo numeracion = new NumeracionPeriodo(NumeracionPeriodo.Tipo.COMPRA);
    public int periodoId() { return numeracion.periodo(); }
    public void seleccionarPeriodo(int id) { numeracion.seleccionar(id); }


    private final ArticuloDAO articuloDAO = new ArticuloDAO();

    public int obtenerSiguienteNumeroOrden() {
        try (Connection conn = DatabaseManager.getConnection()) {
            return numeracion.siguiente(conn);
        } catch (SQLException e) { throw new IllegalStateException("No se pudo consultar la numeración del periodo.",e); }
    }

    /** Crea (INSERT) una nueva Orden de Compra y suma el stock comprado. */
    public int guardarOrdenYActualizarStock(int idManual, Proveedor proveedor, String concepto, String fecha, String tipoComprobante,
                                            String numeroComprobante, String tipoEmision, String fechaEmision,
                                            double subTotal, double igv, double totalNeto, List<FilaOrdenCompra> detalles) {
        return guardarOrdenYActualizarStock(idManual, proveedor, concepto, fecha, tipoComprobante, numeroComprobante, tipoEmision, fechaEmision, subTotal, igv, totalNeto, detalles, null);
    }

    public int guardarOrdenYActualizarStock(int idManual, Proveedor proveedor, String concepto, String fecha, String tipoComprobante,
                                            String numeroComprobante, String tipoEmision, String fechaEmision,
                                            double subTotal, double igv, double totalNeto, List<FilaOrdenCompra> detalles, List<FilaPresupuesto> presupuesto) {

        int aplicaIgv = "FACTURA".equals(tipoComprobante) ? 1 : 0;

        // 1. Añadimos la columna 'id' al INSERT y un '?' extra
        String sqlOrden = "INSERT INTO ordenes_compra (id, proveedor_id, concepto, fecha, aplica_igv, tipo_comprobante, numero_comprobante, tipo_emision, fecha_emision, sub_total, igv, total) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            int proveedorId = gestionarProveedor(conn, proveedor);

            // Ya no esperamos a que la BD nos dé el ID, usamos el que mandó la interfaz
            int ordenId = numeracion.reservarId(conn, idManual);

            // 2. Quitamos el Statement.RETURN_GENERATED_KEYS porque ya sabemos el ID
            try (PreparedStatement pstOrden = conn.prepareStatement(sqlOrden)) {
                pstOrden.setInt(1, ordenId); // Se inserta el ID manual en la posición 1
                pstOrden.setInt(2, proveedorId); // Se desplazaron todos +1
                pstOrden.setString(3, concepto.trim().toUpperCase());
                pstOrden.setString(4, fecha);
                pstOrden.setInt(5, aplicaIgv);
                pstOrden.setString(6, tipoComprobante);
                pstOrden.setString(7, numeroComprobante != null ? numeroComprobante.trim() : "");
                pstOrden.setString(8, tipoEmision);
                pstOrden.setString(9, fechaEmision != null ? fechaEmision : "");
                pstOrden.setDouble(10, subTotal);
                pstOrden.setDouble(11, igv);
                pstOrden.setDouble(12, totalNeto);
                pstOrden.executeUpdate();
            }

            // 3. Procesamos los detalles usando el mismo ordenId manual
            procesarDetallesYSumarStock(conn, ordenId, detalles);

            ClasificadoresOrdenDAO.guardar(conn, ClasificadoresOrdenDAO.Tipo.COMPRA, ordenId, presupuesto);
            numeracion.asociar(conn, ordenId, idManual);
            conn.commit();
            return idManual;

        } catch (SQLException e) {
            rollbackSilencioso(conn);
            e.printStackTrace();
            return -1;
        } finally {
            cerrarSilencioso(conn);
        }
    }

    /**
     * Actualiza (UPDATE) una Orden de Compra ya existente conservando el mismo número (id).
     * Revierte el efecto de stock del detalle anterior, lo reemplaza por el nuevo y vuelve
     * a aplicar el stock correspondiente. Todo dentro de una única transacción atómica.
     */
    public boolean actualizarOrdenYAjustarStock(int ordenId, Proveedor proveedor, String concepto, String fecha,
                                                String tipoComprobante, String numeroComprobante, String tipoEmision, String fechaEmision,
                                                double subTotal, double igv, double totalNeto, List<FilaOrdenCompra> detalles) {
        return actualizarOrdenYAjustarStock(ordenId, proveedor, concepto, fecha, tipoComprobante, numeroComprobante, tipoEmision, fechaEmision, subTotal, igv, totalNeto, detalles, null);
    }

    public boolean actualizarOrdenYAjustarStock(int ordenId, Proveedor proveedor, String concepto, String fecha,
                                                String tipoComprobante, String numeroComprobante, String tipoEmision, String fechaEmision,
                                                double subTotal, double igv, double totalNeto, List<FilaOrdenCompra> detalles, List<FilaPresupuesto> presupuesto) {

        int aplicaIgv = "FACTURA".equals(tipoComprobante) ? 1 : 0;
        String sqlUpdateOrden = "UPDATE ordenes_compra SET proveedor_id = ?, concepto = ?, fecha = ?, aplica_igv = ?, " +
                "tipo_comprobante = ?, numero_comprobante = ?, tipo_emision = ?, fecha_emision = ?, sub_total = ?, igv = ?, total = ? WHERE id = ?";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);
            int numeroVisible = ordenId;
            ordenId = numeracion.interno(conn, numeroVisible);
            if (ordenId < 0) { conn.rollback(); return false; }

            int proveedorId = gestionarProveedor(conn, proveedor);

            // 1. Revertir el stock que había sumado la versión anterior de esta orden
            revertirStockDeDetalles(conn, "detalles_orden_compra", ordenId, true);

            // 2. Borrar el detalle anterior
            try (PreparedStatement pstDel = conn.prepareStatement("DELETE FROM detalles_orden_compra WHERE orden_id = ?")) {
                pstDel.setInt(1, ordenId);
                pstDel.executeUpdate();
            }

            // 3. Actualizar la cabecera (conserva el mismo id / número de orden)
            try (PreparedStatement pstUpd = conn.prepareStatement(sqlUpdateOrden)) {
                pstUpd.setInt(1, proveedorId);
                pstUpd.setString(2, concepto.trim().toUpperCase());
                pstUpd.setString(3, fecha);
                pstUpd.setInt(4, aplicaIgv);
                pstUpd.setString(5, tipoComprobante);
                pstUpd.setString(6, numeroComprobante != null ? numeroComprobante.trim() : "");
                pstUpd.setString(7, tipoEmision);
                pstUpd.setString(8, fechaEmision != null ? fechaEmision : "");
                pstUpd.setDouble(9, subTotal);
                pstUpd.setDouble(10, igv);
                pstUpd.setDouble(11, totalNeto);
                pstUpd.setInt(12, ordenId);
                int filas = pstUpd.executeUpdate();
                if (filas == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 4. Insertar el nuevo detalle y volver a sumar el stock correspondiente
            procesarDetallesYSumarStock(conn, ordenId, detalles);

            ClasificadoresOrdenDAO.guardar(conn, ClasificadoresOrdenDAO.Tipo.COMPRA, ordenId, presupuesto);
            conn.commit();
            return true;

        } catch (SQLException e) {
            rollbackSilencioso(conn);
            e.printStackTrace();
            return false;
        } finally {
            cerrarSilencioso(conn);
        }
    }

    /** Recupera la cabecera + detalle de una orden para precargarla en la pantalla de edición. */
    public OrdenCompraData obtenerPorId(int ordenId) {
        String sqlCab = "SELECT * FROM ordenes_compra WHERE id = ?";
        String sqlDet = "SELECT * FROM detalles_orden_compra WHERE orden_id = ?";
        String sqlProv = "SELECT * FROM proveedores_compra WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            int numeroVisible = ordenId;
            ordenId = numeracion.interno(conn, numeroVisible);
            if (ordenId < 0) return null;
            OrdenCompraData data = new OrdenCompraData();

            try (PreparedStatement pst = conn.prepareStatement(sqlCab)) {
                pst.setInt(1, ordenId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next()) return null;
                    data.id = numeroVisible;
                    data.concepto = rs.getString("concepto");
                    data.fecha = rs.getString("fecha");
                    data.tipoComprobante = rs.getString("tipo_comprobante");
                    data.numeroComprobante = rs.getString("numero_comprobante");
                    data.tipoEmision = rs.getString("tipo_emision");
                    data.fechaEmision = rs.getString("fecha_emision");
                    data.subTotal = rs.getDouble("sub_total");
                    data.igv = rs.getDouble("igv");
                    data.total = rs.getDouble("total");

                    int proveedorId = rs.getInt("proveedor_id");
                    try (PreparedStatement pstProv = conn.prepareStatement(sqlProv)) {
                        pstProv.setInt(1, proveedorId);
                        try (ResultSet rsProv = pstProv.executeQuery()) {
                            if (rsProv.next()) {
                                data.proveedor = new Proveedor(
                                        rsProv.getInt("id"), rsProv.getString("ruc"), rsProv.getString("senores"),
                                        rsProv.getString("direccion"), rsProv.getString("ciudad"), rsProv.getString("telefono"));
                            }
                        }
                    }
                }
            }

            data.detalles = new ArrayList<>();
            try (PreparedStatement pstDet = conn.prepareStatement(sqlDet)) {
                pstDet.setInt(1, ordenId);
                try (ResultSet rsDet = pstDet.executeQuery()) {
                    while (rsDet.next()) {
                        FilaOrdenCompra fila = new FilaOrdenCompra();
                        int articuloId = rsDet.getInt("articulo_id");
                        Articulo art = articuloDAO.obtenerPorId(articuloId);
                        if (art != null) {
                            fila.setArticulo(art);
                        } else {
                            fila.setDescripcionLibre("(Artículo eliminado del inventario, ID " + articuloId + ")");
                        }
                        fila.setCodigo(String.valueOf(articuloId));
                        fila.setCantidad(formatearCantidad(rsDet.getDouble("cantidad")));
                        fila.setPrecioUnitario(rsDet.getDouble("precio_unitario"));
                        fila.setTotal(rsDet.getDouble("total"));
                        data.detalles.add(fila);
                    }
                }
            }
            data.clasificadoresGasto = ClasificadoresOrdenDAO.obtener(conn, ClasificadoresOrdenDAO.Tipo.COMPRA, ordenId);
            return data;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Lista resumida de todas las Órdenes de Compra guardadas, para el buscador de edición. */
    public List<OrdenResumen> obtenerResumenes() {
        List<OrdenResumen> lista = new ArrayList<>();
        String sql = "SELECT oc.numero AS id, oc.fecha, oc.concepto, oc.total, p.senores, p.ruc " +
                "FROM ordenes_compra oc LEFT JOIN proveedores_compra p ON oc.proveedor_id = p.id " +
                "WHERE oc." + numeracion.filtro() + " ORDER BY oc.numero DESC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String referencia = rs.getString("senores") != null ? rs.getString("senores") : "(Sin proveedor)";
                String ruc = rs.getString("ruc");
                String detalleExtra = (ruc != null ? "RUC " + ruc + " — " : "") + rs.getString("concepto");
                lista.add(new OrdenResumen(rs.getInt("id"), rs.getString("fecha"), referencia, detalleExtra, rs.getDouble("total")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // ================== HELPERS PRIVADOS COMPARTIDOS (INSERT y UPDATE) ==================

    private int gestionarProveedor(Connection conn, Proveedor proveedor) throws SQLException {
        String sqlBuscarPorRuc = "SELECT id FROM proveedores_compra WHERE ruc = ?";
        String sqlInsertProv = "INSERT INTO proveedores_compra (ruc, senores, direccion, ciudad, telefono) VALUES (?, ?, ?, ?, ?)";
        String sqlUpdateProv = "UPDATE proveedores_compra SET senores = ?, direccion = ?, ciudad = ?, telefono = ? WHERE id = ?";

        int proveedorId = proveedor.getId();

        if (proveedorId <= 0) {
            try (PreparedStatement pstCheck = conn.prepareStatement(sqlBuscarPorRuc)) {
                pstCheck.setString(1, proveedor.getRuc().trim());
                try (ResultSet rsCheck = pstCheck.executeQuery()) {
                    if (rsCheck.next()) {
                        proveedorId = rsCheck.getInt("id");
                    }
                }
            }
        }

        if (proveedorId <= 0) {
            try (PreparedStatement pstProv = conn.prepareStatement(sqlInsertProv, Statement.RETURN_GENERATED_KEYS)) {
                pstProv.setString(1, proveedor.getRuc().trim());
                pstProv.setString(2, proveedor.getSenores().trim().toUpperCase());
                pstProv.setString(3, proveedor.getDireccion() != null ? proveedor.getDireccion().trim().toUpperCase() : "");
                pstProv.setString(4, proveedor.getCiudad() != null ? proveedor.getCiudad().trim() : "");
                pstProv.setString(5, proveedor.getTelefono() != null ? proveedor.getTelefono().trim() : "");
                pstProv.executeUpdate();

                try (ResultSet rsProv = pstProv.getGeneratedKeys()) {
                    if (rsProv.next()) {
                        proveedorId = rsProv.getInt(1);
                    }
                }
            }
        } else {
            try (PreparedStatement pstProvUpd = conn.prepareStatement(sqlUpdateProv)) {
                pstProvUpd.setString(1, proveedor.getSenores().trim().toUpperCase());
                pstProvUpd.setString(2, proveedor.getDireccion() != null ? proveedor.getDireccion().trim().toUpperCase() : "");
                pstProvUpd.setString(3, proveedor.getCiudad() != null ? proveedor.getCiudad().trim() : "");
                pstProvUpd.setString(4, proveedor.getTelefono() != null ? proveedor.getTelefono().trim() : "");
                pstProvUpd.setInt(5, proveedorId);
                pstProvUpd.executeUpdate();
            }
        }
        return proveedorId;
    }

    /**
     * Revierte (resta) el stock que se había sumado con el detalle previo de una orden, antes
     * de borrarlo, para que el UPDATE no duplique el efecto sobre el inventario.
     */
    private void revertirStockDeDetalles(Connection conn, String tablaDetalle, int ordenId, boolean sumaba) throws SQLException {
        String sqlLeer = "SELECT articulo_id, cantidad FROM " + tablaDetalle + " WHERE orden_id = ?";
        String sqlRevertir = "UPDATE inventario_articulos SET stock = stock " + (sumaba ? "- ?" : "+ ?") + " WHERE id = ?";

        try (PreparedStatement pstLeer = conn.prepareStatement(sqlLeer)) {
            pstLeer.setInt(1, ordenId);
            try (ResultSet rs = pstLeer.executeQuery();
                 PreparedStatement pstRevertir = conn.prepareStatement(sqlRevertir)) {
                while (rs.next()) {
                    pstRevertir.setDouble(1, rs.getDouble("cantidad"));
                    pstRevertir.setInt(2, rs.getInt("articulo_id"));
                    pstRevertir.executeUpdate(); // Si el artículo ya no existe, simplemente no afecta filas
                }
            }
        }
    }

    private void procesarDetallesYSumarStock(Connection conn, int ordenId, List<FilaOrdenCompra> detalles) throws SQLException {
        String sqlDetalle = "INSERT INTO detalles_orden_compra (orden_id, articulo_id, cantidad, precio_unitario, total) VALUES (?, ?, ?, ?, ?)";
        String sqlInsertArticulo = "INSERT INTO inventario_articulos (descripcion, unidad_medida, marca, precio_unitario, stock) VALUES (?, ?, ?, ?, ?)";
        String sqlUpdateArticulo = "UPDATE inventario_articulos SET stock = stock + ?, precio_unitario = ?, unidad_medida = ?, marca = ? WHERE id = ?";

        try (PreparedStatement pstDetalle = conn.prepareStatement(sqlDetalle);
             PreparedStatement pstInsArticulo = conn.prepareStatement(sqlInsertArticulo, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement pstUpdArticulo = conn.prepareStatement(sqlUpdateArticulo)) {

            for (FilaOrdenCompra fila : detalles) {
                double cantidad = evaluarFraccion(fila.getCantidad());
                double precio = fila.getPrecioUnitario() != null ? fila.getPrecioUnitario() : 0.0;
                int articuloId = 0;

                String marcaTexto = fila.getMarca();
                String marcaValor = (marcaTexto != null && !marcaTexto.trim().isEmpty() && !marcaTexto.trim().equals("-"))
                        ? marcaTexto.trim().toUpperCase() : null;

                if (fila.getArticulo() != null) {
                    articuloId = fila.getArticulo().getId();
                    pstUpdArticulo.setDouble(1, cantidad);
                    pstUpdArticulo.setDouble(2, precio);
                    pstUpdArticulo.setString(3, fila.getUnidadMedida());
                    if (marcaValor != null) {
                        pstUpdArticulo.setString(4, marcaValor);
                    } else {
                        pstUpdArticulo.setNull(4, Types.VARCHAR);
                    }
                    pstUpdArticulo.setInt(5, articuloId);
                    pstUpdArticulo.executeUpdate();

                } else if (fila.getDescripcionLibre() != null && !fila.getDescripcionLibre().trim().isEmpty()) {
                    pstInsArticulo.setString(1, fila.getDescripcionLibre().trim().toUpperCase());
                    pstInsArticulo.setString(2, fila.getUnidadMedida() != null ? fila.getUnidadMedida().trim().toUpperCase() : "UND");
                    if (marcaValor != null) {
                        pstInsArticulo.setString(3, marcaValor);
                    } else {
                        pstInsArticulo.setNull(3, Types.VARCHAR);
                    }
                    pstInsArticulo.setDouble(4, precio);
                    pstInsArticulo.setDouble(5, cantidad);
                    pstInsArticulo.executeUpdate();

                    try (ResultSet rsArt = pstInsArticulo.getGeneratedKeys()) {
                        if (rsArt.next()) {
                            articuloId = rsArt.getInt(1);
                        }
                    }
                } else {
                    continue;
                }

                pstDetalle.setInt(1, ordenId);
                pstDetalle.setInt(2, articuloId);
                pstDetalle.setDouble(3, cantidad);
                pstDetalle.setDouble(4, precio);
                pstDetalle.setDouble(5, fila.getTotal() != null ? fila.getTotal() : 0.0);
                pstDetalle.executeUpdate();
            }
        }
    }

    private String formatearCantidad(double valor) {
        if (valor == Math.floor(valor) && !Double.isInfinite(valor)) {
            return String.valueOf((long) valor);
        }
        return String.valueOf(valor);
    }

    private double evaluarFraccion(String valor) {
        if (valor == null || valor.trim().isEmpty()) return 0.0;
        try {
            if (valor.contains("/")) {
                String[] partes = valor.split("/");
                return Double.parseDouble(partes[0].trim()) / Double.parseDouble(partes[1].trim());
            }
            return Double.parseDouble(valor.trim().replace(",", "."));
        } catch (Exception e) {
            return 0.0;
        }
    }

    private void rollbackSilencioso(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
        }
    }

    private void cerrarSilencioso(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
}
