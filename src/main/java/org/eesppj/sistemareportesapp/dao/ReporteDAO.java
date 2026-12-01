package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Articulo;
import org.eesppj.sistemareportesapp.model.FilaReporte;
import org.eesppj.sistemareportesapp.model.OrdenResumen;
import org.eesppj.sistemareportesapp.model.ReporteData;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReporteDAO {
    private final NumeracionPeriodo numeracion = new NumeracionPeriodo(NumeracionPeriodo.Tipo.PECOSA);
    public int periodoId() { return numeracion.periodo(); }
    public void seleccionarPeriodo(int id) { numeracion.seleccionar(id); }


    private final ArticuloDAO articuloDAO = new ArticuloDAO();

    /**
     * Obtiene el siguiente número correlativo de la tabla de reportes.
     */
    public int obtenerSiguienteNumeroReporte() {
        try (Connection conn = DatabaseManager.getConnection()) {
            return numeracion.siguiente(conn);
        } catch (SQLException e) { throw new IllegalStateException("No se pudo consultar la numeración del periodo.",e); }
    }

    /** Crea (INSERT) un nuevo Pedido de Salida (PECOSA) forzando el ID manual y descuenta el stock despachado. */
    public int guardarReporteYDescontarStock(int idManual, String entregarA, String centroCosto, String destino,
                                             String justificacion, String fecha, List<FilaReporte> detalles) {

        // 1. Añadimos la columna "id" a la consulta SQL y un "?" extra
        String sqlReporte = "INSERT INTO reportes (id, entregar_a, centro_costo, destino, justificacion, fecha) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalles_reporte (reporte_id, articulo_id, cant_solicitada, cant_despachada, precio, total, doc_fuente) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlStock = "UPDATE inventario_articulos SET stock = stock - ? WHERE id = ? AND stock >= ?";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            int idInterno = numeracion.reservarId(conn, idManual);
            // 2. Insertamos el reporte usando el idManual proporcionado
            try (PreparedStatement pstmtRep = conn.prepareStatement(sqlReporte)) {
                pstmtRep.setInt(1, idInterno);
                pstmtRep.setString(2, entregarA);
                pstmtRep.setString(3, centroCosto);
                pstmtRep.setString(4, destino);
                pstmtRep.setString(5, justificacion);
                pstmtRep.setString(6, fecha);
                pstmtRep.executeUpdate();
            }

            // Ya no necesitamos buscar el ID generado, usamos directamente idManual
            int reporteId = idInterno;

            // 3. Guardar detalles y descontar stock
            try (PreparedStatement pstmtDet = conn.prepareStatement(sqlDetalle);
                 PreparedStatement pstmtStock = conn.prepareStatement(sqlStock)) {

                for (FilaReporte fila : detalles) {
                    if (fila.getArticulo() == null) continue;

                    pstmtDet.setInt(1, reporteId);
                    pstmtDet.setInt(2, fila.getArticulo().getId());
                    pstmtDet.setString(3, fila.cantidadSolicitadaProperty().get());
                    pstmtDet.setString(4, fila.getCantidadDespachada());
                    pstmtDet.setObject(5, fila.precioUnitarioProperty().get());
                    pstmtDet.setObject(6, fila.totalProperty().get());
                    pstmtDet.setString(7, fila.documentoFuenteProperty().get());
                    pstmtDet.executeUpdate();

                    String cantStr = (fila.getCantidadDespachada() != null && !fila.getCantidadDespachada().isEmpty())
                            ? fila.getCantidadDespachada()
                            : fila.cantidadSolicitadaProperty().get();
                    double cantADescontar = evaluarFraccion(cantStr);

                    pstmtStock.setDouble(1, cantADescontar);
                    pstmtStock.setInt(2, fila.getArticulo().getId());
                    pstmtStock.setDouble(3, cantADescontar);

                    int filasActualizadas = pstmtStock.executeUpdate();
                    if (filasActualizadas == 0) {
                        conn.rollback();
                        return -2;
                    }
                }
            }

            numeracion.asociar(conn, reporteId, idManual);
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
     * Actualiza (UPDATE) un Pedido de Salida (PECOSA) ya existente conservando el mismo número.
     * Devuelve al stock lo que había descontado la versión anterior, reemplaza el detalle y
     * vuelve a descontar el stock validando que haya existencias suficientes. Todo en una
     * única transacción.
     *
     * @return el mismo reporteId si tuvo éxito, -1 si hubo un error general,
     *         -2 si no hay stock suficiente para los nuevos datos.
     */
    public int actualizarReporteYAjustarStock(int reporteId, String entregarA, String centroCosto, String destino,
                                              String justificacion, String fecha, List<FilaReporte> detalles) {

        String sqlUpdateCab = "UPDATE reportes SET entregar_a = ?, centro_costo = ?, destino = ?, justificacion = ?, fecha = ? WHERE id = ?";
        String sqlDetalle = "INSERT INTO detalles_reporte (reporte_id, articulo_id, cant_solicitada, cant_despachada, precio, total, doc_fuente) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlDescontar = "UPDATE inventario_articulos SET stock = stock - ? WHERE id = ? AND stock >= ?";
        String sqlRevertir = "UPDATE inventario_articulos SET stock = stock + ? WHERE id = ?";
        String sqlLeerDetalleViejo = "SELECT articulo_id, cant_solicitada, cant_despachada FROM detalles_reporte WHERE reporte_id = ?";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);
            int numeroVisible = reporteId;
            reporteId = numeracion.interno(conn, numeroVisible);
            if (reporteId < 0) { conn.rollback(); return -1; }

            // 1. Devolver al stock lo que se había descontado con el detalle anterior
            try (PreparedStatement pstLeer = conn.prepareStatement(sqlLeerDetalleViejo)) {
                pstLeer.setInt(1, reporteId);
                try (ResultSet rs = pstLeer.executeQuery();
                     PreparedStatement pstRevertir = conn.prepareStatement(sqlRevertir)) {
                    while (rs.next()) {
                        String cantStr = rs.getString("cant_despachada");
                        if (cantStr == null || cantStr.trim().isEmpty()) cantStr = rs.getString("cant_solicitada");
                        double cant = evaluarFraccion(cantStr);
                        pstRevertir.setDouble(1, cant);
                        pstRevertir.setInt(2, rs.getInt("articulo_id"));
                        pstRevertir.executeUpdate();
                    }
                }
            }

            // 2. Borrar el detalle anterior
            try (PreparedStatement pstDel = conn.prepareStatement("DELETE FROM detalles_reporte WHERE reporte_id = ?")) {
                pstDel.setInt(1, reporteId);
                pstDel.executeUpdate();
            }

            // 3. Actualizar la cabecera (conserva el mismo id / número de PECOSA)
            try (PreparedStatement pstUpd = conn.prepareStatement(sqlUpdateCab)) {
                pstUpd.setString(1, entregarA);
                pstUpd.setString(2, centroCosto);
                pstUpd.setString(3, destino);
                pstUpd.setString(4, justificacion);
                pstUpd.setString(5, fecha);
                pstUpd.setInt(6, reporteId);
                int filas = pstUpd.executeUpdate();
                if (filas == 0) {
                    conn.rollback();
                    return -1;
                }
            }

            // 4. Insertar el nuevo detalle y volver a descontar el stock (validando suficiencia)
            try (PreparedStatement pstmtDet = conn.prepareStatement(sqlDetalle);
                 PreparedStatement pstmtStock = conn.prepareStatement(sqlDescontar)) {

                for (FilaReporte fila : detalles) {
                    if (fila.getArticulo() == null) continue;

                    pstmtDet.setInt(1, reporteId);
                    pstmtDet.setInt(2, fila.getArticulo().getId());
                    pstmtDet.setString(3, fila.cantidadSolicitadaProperty().get());
                    pstmtDet.setString(4, fila.getCantidadDespachada());
                    pstmtDet.setObject(5, fila.precioUnitarioProperty().get());
                    pstmtDet.setObject(6, fila.totalProperty().get());
                    pstmtDet.setString(7, fila.documentoFuenteProperty().get());
                    pstmtDet.executeUpdate();

                    String cantStr = (fila.getCantidadDespachada() != null && !fila.getCantidadDespachada().isEmpty())
                            ? fila.getCantidadDespachada()
                            : fila.cantidadSolicitadaProperty().get();
                    double cantADescontar = evaluarFraccion(cantStr);

                    pstmtStock.setDouble(1, cantADescontar);
                    pstmtStock.setInt(2, fila.getArticulo().getId());
                    pstmtStock.setDouble(3, cantADescontar);

                    int filasActualizadas = pstmtStock.executeUpdate();
                    if (filasActualizadas == 0) {
                        conn.rollback();
                        return -2; // Stock insuficiente, incluso después de revertir la versión anterior
                    }
                }
            }

            conn.commit();
            return numeroVisible;

        } catch (SQLException e) {
            rollbackSilencioso(conn);
            e.printStackTrace();
            return -1;
        } finally {
            cerrarSilencioso(conn);
        }
    }

    /** Recupera la cabecera + detalle de un PECOSA para precargarlo en la pantalla de edición. */
    public ReporteData obtenerPorId(int reporteId) {
        String sqlCab = "SELECT * FROM reportes WHERE id = ?";
        String sqlDet = "SELECT * FROM detalles_reporte WHERE reporte_id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            int numeroVisible = reporteId;
            reporteId = numeracion.interno(conn, numeroVisible);
            if (reporteId < 0) return null;
            ReporteData data = new ReporteData();

            try (PreparedStatement pst = conn.prepareStatement(sqlCab)) {
                pst.setInt(1, reporteId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next()) return null;
                    data.id = numeroVisible;
                    data.entregarA = rs.getString("entregar_a");
                    data.centroCosto = rs.getString("centro_costo");
                    data.destino = rs.getString("destino");
                    data.justificacion = rs.getString("justificacion");
                    data.fecha = rs.getString("fecha");
                }
            }

            data.detalles = new ArrayList<>();
            try (PreparedStatement pstDet = conn.prepareStatement(sqlDet)) {
                pstDet.setInt(1, reporteId);
                try (ResultSet rsDet = pstDet.executeQuery()) {
                    int numero = 1;
                    while (rsDet.next()) {
                        FilaReporte fila = new FilaReporte(numero++);
                        int articuloId = rsDet.getInt("articulo_id");
                        Articulo art = articuloDAO.obtenerPorId(articuloId);
                        fila.setArticulo(art);
                        fila.cantidadSolicitadaProperty().set(rsDet.getString("cant_solicitada"));
                        fila.cantidadDespachadaProperty().set(rsDet.getString("cant_despachada"));
                        fila.setMarca(art != null && art.getMarca() != null ? art.getMarca() : "");
                        fila.setUnidadMedida(art != null ? art.getUnidadMedida() : "");
                        Object precioObj = rsDet.getObject("precio");
                        fila.setPrecioUnitario(precioObj != null ? rsDet.getDouble("precio") : null);
                        Object totalObj = rsDet.getObject("total");
                        fila.setTotal(totalObj != null ? rsDet.getDouble("total") : null);
                        fila.documentoFuenteProperty().set(rsDet.getString("doc_fuente"));
                        data.detalles.add(fila);
                    }
                }
            }
            return data;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Lista resumida de todos los PECOSA guardados, para el buscador de edición. */
    public List<OrdenResumen> obtenerResumenes() {
        List<OrdenResumen> lista = new ArrayList<>();
        // Incluimos 'justificacion' en la consulta SQL
        String sql = "SELECT numero AS id, fecha, entregar_a, destino, justificacion FROM reportes WHERE " + numeracion.filtro() + " ORDER BY numero DESC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String destino = rs.getString("destino");
                String justificacion = rs.getString("justificacion");

                // Usamos el nuevo constructor de 6 parámetros
                lista.add(new OrdenResumen(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getString("entregar_a"),
                        "Destino: " + (destino != null ? destino : "-"),
                        null,
                        justificacion));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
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