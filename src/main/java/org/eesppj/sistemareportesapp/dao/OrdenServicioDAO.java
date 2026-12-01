package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.FilaOrdenServicio;
import org.eesppj.sistemareportesapp.model.OrdenResumen;
import org.eesppj.sistemareportesapp.model.OrdenServicioData;
import org.eesppj.sistemareportesapp.model.Proveedor;

import org.eesppj.sistemareportesapp.model.FilaPresupuesto;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrdenServicioDAO {
    private final NumeracionPeriodo numeracion = new NumeracionPeriodo(NumeracionPeriodo.Tipo.SERVICIO);
    public int periodoId() { return numeracion.periodo(); }
    public void seleccionarPeriodo(int id) { numeracion.seleccionar(id); }


    public int obtenerSiguienteNumeroOrden() {
        try (Connection conn = DatabaseManager.getConnection()) {
            return numeracion.siguiente(conn);
        } catch (SQLException e) { throw new IllegalStateException("No se pudo consultar la numeración del periodo.",e); }
    }

    /** Crea (INSERT) una nueva Orden de Servicio. */
    public int guardarOrdenServicio(int idManual, Proveedor proveedor, String referencia, String fecha,
                                    String tipoComprobante, int aplicaRetencion,
                                    String numeroComprobante, String tipoEmision, String fechaEmision, String ppd,
                                    double subTotal, double impuesto, double totalNeto,
                                    List<FilaOrdenServicio> detalles) {
        return guardarOrdenServicio(idManual, proveedor, referencia, fecha, tipoComprobante, aplicaRetencion, numeroComprobante, tipoEmision, fechaEmision, ppd, subTotal, impuesto, totalNeto, detalles, null);
    }

    public int guardarOrdenServicio(int idManual, Proveedor proveedor, String referencia, String fecha,
                                    String tipoComprobante, int aplicaRetencion,
                                    String numeroComprobante, String tipoEmision, String fechaEmision, String ppd,
                                    double subTotal, double impuesto, double totalNeto,
                                    List<FilaOrdenServicio> detalles, List<FilaPresupuesto> presupuesto) {

        // 1. Añadimos la columna 'id' al INSERT y un '?' extra
        String sqlOrden = "INSERT INTO ordenes_servicio (id, proveedor_id, referencia, fecha, tipo_comprobante, aplica_retencion, numero_comprobante, tipo_emision, fecha_emision, ppd, sub_total, impuesto, total) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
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
                pstOrden.setString(3, referencia.trim().toUpperCase());
                pstOrden.setString(4, fecha);
                pstOrden.setString(5, tipoComprobante);
                pstOrden.setInt(6, aplicaRetencion);
                pstOrden.setString(7, numeroComprobante != null ? numeroComprobante.trim() : "");
                pstOrden.setString(8, tipoEmision);
                pstOrden.setString(9, fechaEmision != null ? fechaEmision : "");
                pstOrden.setString(10, ppd != null ? ppd : "NO");
                pstOrden.setDouble(11, subTotal);
                pstOrden.setDouble(12, impuesto);
                pstOrden.setDouble(13, totalNeto);
                pstOrden.executeUpdate();
            }

            // 3. Procesamos los detalles usando el mismo ordenId manual
            insertarDetalles(conn, ordenId, detalles);

            ClasificadoresOrdenDAO.guardar(conn, ClasificadoresOrdenDAO.Tipo.SERVICIO, ordenId, presupuesto);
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
     * Actualiza (UPDATE) una Orden de Servicio ya existente conservando el mismo número (id).
     */
    public boolean actualizarOrdenServicio(int ordenId, Proveedor proveedor, String referencia, String fecha,
                                           String tipoComprobante, int aplicaRetencion, String numeroComprobante,
                                           String tipoEmision, String fechaEmision, String ppd, double subTotal, double impuesto, double totalNeto,
                                           List<FilaOrdenServicio> detalles) {
        return actualizarOrdenServicio(ordenId, proveedor, referencia, fecha, tipoComprobante, aplicaRetencion, numeroComprobante, tipoEmision, fechaEmision, ppd, subTotal, impuesto, totalNeto, detalles, null);
    }

    public boolean actualizarOrdenServicio(int ordenId, Proveedor proveedor, String referencia, String fecha,
                                           String tipoComprobante, int aplicaRetencion, String numeroComprobante,
                                           String tipoEmision, String fechaEmision, String ppd, double subTotal, double impuesto, double totalNeto,
                                           List<FilaOrdenServicio> detalles, List<FilaPresupuesto> presupuesto) {

        String sqlUpdateOrden = "UPDATE ordenes_servicio SET proveedor_id = ?, referencia = ?, fecha = ?, tipo_comprobante = ?, " +
                "aplica_retencion = ?, numero_comprobante = ?, tipo_emision = ?, fecha_emision = ?, ppd = ?, sub_total = ?, impuesto = ?, total = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);
            int numeroVisible = ordenId;
            ordenId = numeracion.interno(conn, numeroVisible);
            if (ordenId < 0) { conn.rollback(); return false; }

            int proveedorId = gestionarProveedor(conn, proveedor);

            try (PreparedStatement pstDel = conn.prepareStatement("DELETE FROM detalles_orden_servicio WHERE orden_id = ?")) {
                pstDel.setInt(1, ordenId);
                pstDel.executeUpdate();
            }

            try (PreparedStatement pstUpd = conn.prepareStatement(sqlUpdateOrden)) {
                pstUpd.setInt(1, proveedorId);
                pstUpd.setString(2, referencia.trim().toUpperCase());
                pstUpd.setString(3, fecha);
                pstUpd.setString(4, tipoComprobante);
                pstUpd.setInt(5, aplicaRetencion);
                pstUpd.setString(6, numeroComprobante != null ? numeroComprobante.trim() : "");
                pstUpd.setString(7, tipoEmision);
                pstUpd.setString(8, fechaEmision != null ? fechaEmision : "");
                pstUpd.setString(9, ppd != null ? ppd : "NO");
                pstUpd.setDouble(10, subTotal);
                pstUpd.setDouble(11, impuesto);
                pstUpd.setDouble(12, totalNeto);
                pstUpd.setInt(13, ordenId);
                int filas = pstUpd.executeUpdate();
                if (filas == 0) {
                    conn.rollback();
                    return false;
                }
            }

            insertarDetalles(conn, ordenId, detalles);

            ClasificadoresOrdenDAO.guardar(conn, ClasificadoresOrdenDAO.Tipo.SERVICIO, ordenId, presupuesto);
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
    public OrdenServicioData obtenerPorId(int ordenId) {
        String sqlCab = "SELECT * FROM ordenes_servicio WHERE id = ?";
        String sqlDet = "SELECT * FROM detalles_orden_servicio WHERE orden_id = ?";
        String sqlProv = "SELECT * FROM proveedores_compra WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            int numeroVisible = ordenId;
            ordenId = numeracion.interno(conn, numeroVisible);
            if (ordenId < 0) return null;
            OrdenServicioData data = new OrdenServicioData();

            try (PreparedStatement pst = conn.prepareStatement(sqlCab)) {
                pst.setInt(1, ordenId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next()) return null;
                    data.id = numeroVisible;
                    data.referencia = rs.getString("referencia");
                    data.fecha = rs.getString("fecha");
                    data.tipoComprobante = rs.getString("tipo_comprobante");
                    data.aplicaRetencion = rs.getInt("aplica_retencion");
                    data.numeroComprobante = rs.getString("numero_comprobante");
                    data.tipoEmision = rs.getString("tipo_emision");
                    data.fechaEmision = rs.getString("fecha_emision");
                    data.ppd = rs.getString("ppd");
                    data.subTotal = rs.getDouble("sub_total");
                    data.impuesto = rs.getDouble("impuesto");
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
                        FilaOrdenServicio fila = new FilaOrdenServicio();
                        fila.setCodigo(rsDet.getString("codigo"));
                        fila.setUnidadMedida(rsDet.getString("unidad_medida"));
                        fila.setDescripcion(rsDet.getString("descripcion"));
                        fila.setTotal(rsDet.getDouble("total"));
                        data.detalles.add(fila);
                    }
                }
            }
            data.clasificadoresGasto = ClasificadoresOrdenDAO.obtener(conn, ClasificadoresOrdenDAO.Tipo.SERVICIO, ordenId);
            return data;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Lista resumida de todas las Órdenes de Servicio guardadas, para el buscador de edición. */
    public List<OrdenResumen> obtenerResumenes() {
        List<OrdenResumen> lista = new ArrayList<>();
        String sql = "SELECT os.numero AS id, os.fecha, os.referencia, os.total, p.senores, p.ruc " +
                "FROM ordenes_servicio os LEFT JOIN proveedores_compra p ON os.proveedor_id = p.id " +
                "WHERE os." + numeracion.filtro() + " ORDER BY os.numero DESC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String referencia = rs.getString("senores") != null ? rs.getString("senores") : "(Sin proveedor)";
                String ruc = rs.getString("ruc");
                String detalleExtra = (ruc != null ? "RUC " + ruc + " — " : "") + rs.getString("referencia");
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

    private void insertarDetalles(Connection conn, int ordenId, List<FilaOrdenServicio> detalles) throws SQLException {
        String sqlDetalle = "INSERT INTO detalles_orden_servicio (orden_id, codigo, unidad_medida, descripcion, total) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstDetalle = conn.prepareStatement(sqlDetalle)) {
            for (FilaOrdenServicio fila : detalles) {
                if (fila.getTotal() != null && fila.getTotal() > 0) {
                    pstDetalle.setInt(1, ordenId);
                    pstDetalle.setString(2, fila.getCodigo() != null ? fila.getCodigo().trim() : "");
                    pstDetalle.setString(3, fila.getUnidadMedida() != null ? fila.getUnidadMedida().trim().toUpperCase() : "");
                    pstDetalle.setString(4, fila.getDescripcion() != null ? fila.getDescripcion().trim().toUpperCase() : "");
                    pstDetalle.setDouble(5, fila.getTotal());
                    pstDetalle.addBatch();
                }
            }
            pstDetalle.executeBatch();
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