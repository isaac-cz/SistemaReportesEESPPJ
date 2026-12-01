package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.CajaChicaGasto;
import org.eesppj.sistemareportesapp.model.CajaChicaPeriodo;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CajaChicaDAO {
    private static Connection conexion() throws SQLException {
        org.eesppj.sistemareportesapp.db.FinanzasSchema.inicializar();
        return DatabaseManager.getConnection();
    }

    public static boolean guardarOActualizarPeriodo(Integer periodoId, String periodo, double montoApertura, String responsable, String docEncargo, String fecha) {
        if (!Double.isFinite(montoApertura) || montoApertura <= 0 || periodo == null || periodo.isBlank()
                || responsable == null || responsable.isBlank() || fecha == null || fecha.isBlank()) return false;
        boolean esEdicion = (periodoId != null && periodoId > 0);

        // Agregamos la fecha de hoy por si el sistema auto-cierra un periodo anterior
        String sqlCierre = "UPDATE caja_chica_periodos SET estado = 'CERRADA', fecha_cierre = ?, observaciones_cierre = 'Cierre automático por apertura de nuevo periodo' WHERE estado = 'ABIERTA'";
        String sqlInsert = "INSERT INTO caja_chica_periodos (periodo, monto_apertura, responsable, documento_encargo, fecha_emision, estado, saldo_actual, total_gastado) VALUES (?, ?, ?, ?, ?, 'ABIERTA', ?, 0)";
        String sqlUpdate = "UPDATE caja_chica_periodos SET periodo = ?, monto_apertura = ?, responsable = ?, documento_encargo = ?, fecha_emision = ?, saldo_actual = ? - total_gastado WHERE id = ?";

        Connection conn = null;
        try {
            conn = conexion();
            conn.setAutoCommit(false);

            if (!esEdicion) {
                try (PreparedStatement stmtCierre = conn.prepareStatement(sqlCierre)) {
                    stmtCierre.setString(1, java.time.LocalDate.now().toString());
                    stmtCierre.executeUpdate();
                }
            }

            try (PreparedStatement pstmt = conn.prepareStatement(esEdicion ? sqlUpdate : sqlInsert)) {
                pstmt.setString(1, periodo);
                pstmt.setDouble(2, montoApertura);
                pstmt.setString(3, responsable);
                pstmt.setString(4, docEncargo);
                pstmt.setString(5, fecha);
                if (esEdicion) {
                    pstmt.setDouble(6, montoApertura);
                    pstmt.setInt(7, periodoId);
                } else {
                    pstmt.setDouble(6, montoApertura);
                }
                pstmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) {}
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
        }
    }

    // =========================================================================
    // MÉTODO REABRIR (ACTUALIZADO: No borra la fecha de cierre original)
    // =========================================================================
    public static boolean reabrirPeriodo(int periodoId) {
        Connection conn = null;
        try {
            conn = conexion();
            conn.setAutoCommit(false);

            // Si hay otra caja abierta, la cerramos automáticamente
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("UPDATE caja_chica_periodos SET estado = 'CERRADA', observaciones_cierre = 'Auto-cierre por reapertura de otra caja' WHERE estado = 'ABIERTA'");
            }

            // REABRIMOS LA CAJA: Estampamos cuándo se reabrió sin borrar el historial
            String sqlReabrir = "UPDATE caja_chica_periodos SET estado = 'ABIERTA', fecha_reapertura = ? WHERE id = ?";
            try (PreparedStatement pst = conn.prepareStatement(sqlReabrir)) {
                pst.setString(1, java.time.LocalDate.now().toString());
                pst.setInt(2, periodoId);
                pst.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) {}
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
        }
    }

    public static Map<String, Object> obtenerPeriodoPorId(Integer id) {
        String sql = (id == null)
                ? "SELECT * FROM caja_chica_periodos WHERE estado = 'ABIERTA' LIMIT 1"
                : "SELECT * FROM caja_chica_periodos WHERE id = ?";

        try (Connection conn = conexion();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (id != null) pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> datos = new HashMap<>();
                    datos.put("id", rs.getInt("id"));
                    datos.put("periodo", rs.getString("periodo"));
                    datos.put("estado", rs.getString("estado"));
                    datos.put("monto_apertura", rs.getDouble("monto_apertura"));
                    datos.put("total_gastado", rs.getDouble("total_gastado"));
                    datos.put("saldo_actual", rs.getDouble("saldo_actual"));
                    datos.put("responsable", rs.getString("responsable"));
                    datos.put("documento_encargo", rs.getString("documento_encargo"));
                    datos.put("fecha_emision", rs.getString("fecha_emision"));
                    return datos;
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // =========================================================================
    // MÉTODO OBTENER PERIODOS (ACTUALIZADO: Extrae las 4 fechas)
    // =========================================================================
    public static List<CajaChicaPeriodo> obtenerTodosLosPeriodos() {
        List<CajaChicaPeriodo> lista = new ArrayList<>();
        try (Connection conn = conexion();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM caja_chica_periodos ORDER BY id DESC")) {
            while (rs.next()) {
                CajaChicaPeriodo cp = new CajaChicaPeriodo(
                        rs.getInt("id"), rs.getString("periodo"), rs.getString("estado"),
                        rs.getDouble("monto_apertura"), rs.getDouble("total_gastado"),
                        rs.getDouble("saldo_actual"), rs.getString("responsable")
                );

                // Extraemos las 4 fechas de auditoría
                cp.setFechaEmision(rs.getString("fecha_emision"));
                cp.setFechaCierre(rs.getString("fecha_cierre") != null ? rs.getString("fecha_cierre") : "-");
                cp.setFechaReapertura(rs.getString("fecha_reapertura") != null ? rs.getString("fecha_reapertura") : "-");
                cp.setFechaNuevoCierre(rs.getString("fecha_nuevo_cierre") != null ? rs.getString("fecha_nuevo_cierre") : "-");

                lista.add(cp);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    public static boolean registrarGasto(CajaChicaGasto gasto) {
        String sqlGasto = "INSERT INTO caja_chica_gastos (periodo_id, indicador, clasificador, situacion, proveedor_id, tipo_comprobante, naturaleza_comprobante, numero_comprobante, fecha_emision, fecha_registro, descripcion, op_gravada, igv, importe_total, es_declaracion_jurada, dj_dni, dj_nombres, dj_personal_id, dj_cargo, dj_oficina) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = conexion();
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sqlGasto)) {
                pstmt.setInt(1, gasto.getPeriodoId());
                pstmt.setString(2, gasto.getIndicador());
                pstmt.setString(3, gasto.getClasificador());
                pstmt.setString(4, gasto.getSituacion());

                if (gasto.getProveedorId() > 0) {
                    pstmt.setInt(5, gasto.getProveedorId());
                } else {
                    pstmt.setNull(5, java.sql.Types.INTEGER);
                }

                pstmt.setString(6, gasto.getTipoComprobante());
                pstmt.setString(7, gasto.getNaturalezaComprobante());
                pstmt.setString(8, gasto.getNumeroComprobante());
                pstmt.setString(9, gasto.getFechaEmision());
                pstmt.setString(10, gasto.getFechaRegistro()); // <-- FECHA DE SISTEMA
                pstmt.setString(11, gasto.getDescripcion());
                pstmt.setDouble(12, gasto.getOpGravada());
                pstmt.setDouble(13, gasto.getIgv());
                pstmt.setDouble(14, gasto.getImporteTotal());
                pstmt.setInt(15, gasto.getEsDeclaracionJurada());
                pstmt.setString(16, gasto.getDjDni());
                pstmt.setString(17, gasto.getDjNombres());
                pstmt.setInt(18, gasto.getDjPersonalId());
                pstmt.setString(19, gasto.getDjCargo());
                pstmt.setString(20, gasto.getDjOficina());
                pstmt.executeUpdate();
            }
            try (PreparedStatement pstmt = conn.prepareStatement("UPDATE caja_chica_periodos SET total_gastado = (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?), saldo_actual = monto_apertura - (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?) WHERE id = ?")) {
                pstmt.setInt(1, gasto.getPeriodoId()); pstmt.setInt(2, gasto.getPeriodoId()); pstmt.setInt(3, gasto.getPeriodoId());
                pstmt.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) {}
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
        }
    }

    // =========================================================================
    // MÉTODO CERRAR PERIODO (ACTUALIZADO: Lógica de 1er y 2do Cierre)
    // =========================================================================
    public static boolean cerrarPeriodoActual(int periodoId, String fechaCierreIngresada, String observaciones) {
        // 1. Revisamos si ya existe una fecha_cierre previa (Para saber si es el primer cierre o el definitivo)
        String checkSql = "SELECT fecha_cierre FROM caja_chica_periodos WHERE id = ?";
        boolean esRecierre = false;

        try (Connection conn = conexion();
             PreparedStatement checkPst = conn.prepareStatement(checkSql)) {
            checkPst.setInt(1, periodoId);
            try (ResultSet rs = checkPst.executeQuery()) {
                if (rs.next() && rs.getString("fecha_cierre") != null && !rs.getString("fecha_cierre").isEmpty()) {
                    esRecierre = true; // Significa que ya fue cerrada antes y la reabrieron
                }
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }

        // 2. Ejecutamos el guardado dependiendo de si es primer cierre o segundo
        String sql;
        if (!esRecierre) {
            // PRIMER CIERRE
            sql = "UPDATE caja_chica_periodos SET estado = 'CERRADA', fecha_cierre = ?, observaciones_cierre = ? WHERE id = ?";
        } else {
            // SEGUNDO CIERRE (Definitivo) - Anexamos las observaciones
            sql = "UPDATE caja_chica_periodos SET estado = 'CERRADA', fecha_nuevo_cierre = ?, observaciones_cierre = observaciones_cierre || ' | 2DO CIERRE: ' || ? WHERE id = ?";
        }

        try (Connection conn = conexion();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, fechaCierreIngresada);
            pstmt.setString(2, observaciones != null ? observaciones : "");
            pstmt.setInt(3, periodoId);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static List<CajaChicaGasto> obtenerGastosPorPeriodo(int periodoId, String indicadorFiltro) {
        List<CajaChicaGasto> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT g.*, p.senores FROM caja_chica_gastos g LEFT JOIN proveedores_caja_chica p ON g.proveedor_id = p.id WHERE g.periodo_id = ?");

        if (indicadorFiltro != null && !indicadorFiltro.equals("TODOS")) {
            sql.append(" AND g.indicador = ?");
        }

        try (Connection conn = conexion();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            pstmt.setInt(1, periodoId);
            if (indicadorFiltro != null && !indicadorFiltro.equals("TODOS")) {
                pstmt.setString(2, indicadorFiltro);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {

                    CajaChicaGasto g = new CajaChicaGasto();
                    g.setId(rs.getInt("id"));
                    g.setPeriodoId(rs.getInt("periodo_id"));
                    g.setIndicador(rs.getString("indicador"));
                    g.setClasificador(rs.getString("clasificador"));
                    g.setSituacion(rs.getString("situacion"));
                    g.setProveedorId(rs.getInt("proveedor_id"));

                    String nomProv = rs.getString("senores");
                    g.setProveedorNombre(nomProv != null ? nomProv : "");
                    g.setTipoComprobante(rs.getString("tipo_comprobante"));
                    g.setNaturalezaComprobante(rs.getString("naturaleza_comprobante"));
                    g.setNumeroComprobante(rs.getString("numero_comprobante"));

                    g.setFechaEmision(rs.getString("fecha_emision"));
                    g.setFechaRegistro(rs.getString("fecha_registro"));

                    g.setDescripcion(rs.getString("descripcion"));
                    g.setOpGravada(rs.getDouble("op_gravada"));
                    g.setIgv(rs.getDouble("igv"));
                    g.setImporteTotal(rs.getDouble("importe_total"));
                    g.setEsDeclaracionJurada(rs.getInt("es_declaracion_jurada"));
                    g.setDjDni(rs.getString("dj_dni"));
                    g.setDjNombres(rs.getString("dj_nombres"));
                    g.setDjPersonalId(rs.getInt("dj_personal_id"));
                    g.setDjCargo(rs.getString("dj_cargo"));
                    g.setDjOficina(rs.getString("dj_oficina"));
                    lista.add(g);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public static double obtenerSaldoActual(int periodoId) {
        String sql = "SELECT saldo_actual FROM caja_chica_periodos WHERE id = ?";
        try (Connection conn = conexion();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, periodoId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) {}
        return 0.0;
    }

    public static String obtenerSiguientePeriodo() {
        int anioActual = java.time.LocalDate.now().getYear();
        String sufijo = "-" + anioActual;
        String sql = "SELECT periodo FROM caja_chica_periodos WHERE periodo LIKE ? ORDER BY id DESC LIMIT 1";

        try (Connection conn = conexion();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, "%" + sufijo);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    String ultimoPeriodo = rs.getString(1);
                    try {
                        int numero = Integer.parseInt(ultimoPeriodo.split("-")[0]);
                        return String.format("%02d%s", (numero + 1), sufijo);
                    } catch (Exception e) {
                        return "01" + sufijo;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "01" + sufijo;
    }

// =========================================================================
// MÉTODOS PARA RENDICIÓN Y REPOSICIÓN
// =========================================================================

    public static boolean guardarReposicion(
            int periodoId,
            String chequeRendicion,
            String tipoPago,
            String numOperacion,
            String numComprobante,
            String fecha,
            double monto,
            String observaciones) {

        String checkSql =
                "SELECT id FROM caja_chica_reposiciones WHERE periodo_id = ?";

        String insertSql =
                "INSERT INTO caja_chica_reposiciones " +
                        "(periodo_id, cheque_rendicion, tipo_pago, numero_operacion, " +
                        "numero_comprobante, fecha_reposicion, monto, observaciones) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        String updateSql =
                "UPDATE caja_chica_reposiciones SET " +
                        "cheque_rendicion = ?, " +
                        "tipo_pago = ?, " +
                        "numero_operacion = ?, " +
                        "numero_comprobante = ?, " +
                        "fecha_reposicion = ?, " +
                        "monto = ?, " +
                        "observaciones = ? " +
                        "WHERE periodo_id = ?";

        Connection conn = null;

        try {

            conn = conexion();

            conn.setAutoCommit(false);

            boolean existe = false;

            // ================================================================
            // VERIFICAR SI YA EXISTE UNA REPOSICIÓN
            // ================================================================

            try (PreparedStatement pstmtCheck =
                         conn.prepareStatement(checkSql)) {

                pstmtCheck.setInt(1, periodoId);

                try (ResultSet rs = pstmtCheck.executeQuery()) {

                    if (rs.next()) {
                        existe = true;
                    }
                }
            }

            // ================================================================
            // ACTUALIZAR
            // ================================================================

            if (existe) {

                try (PreparedStatement pstmt =
                             conn.prepareStatement(updateSql)) {

                    pstmt.setString(1, chequeRendicion);
                    pstmt.setString(2, tipoPago);
                    pstmt.setString(3, numOperacion);
                    pstmt.setString(4, numComprobante);
                    pstmt.setString(5, fecha);
                    pstmt.setDouble(6, monto);
                    pstmt.setString(7, observaciones);
                    pstmt.setInt(8, periodoId);

                    pstmt.executeUpdate();
                }

            } else {

                // ============================================================
                // INSERTAR
                // ============================================================

                try (PreparedStatement pstmt =
                             conn.prepareStatement(insertSql)) {

                    pstmt.setInt(1, periodoId);
                    pstmt.setString(2, chequeRendicion);
                    pstmt.setString(3, tipoPago);
                    pstmt.setString(4, numOperacion);
                    pstmt.setString(5, numComprobante);
                    pstmt.setString(6, fecha);
                    pstmt.setDouble(7, monto);
                    pstmt.setString(8, observaciones);

                    pstmt.executeUpdate();
                }
            }

            conn.commit();

            return true;

        } catch (SQLException e) {

            if (conn != null) {

                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }

            System.err.println(
                    "Error al guardar/actualizar reposición: "
                            + e.getMessage()
            );

            e.printStackTrace();

            return false;

        } finally {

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
    // =========================================================================
    // MÉTODO ACTUALIZAR GASTO
    // =========================================================================
    public static boolean actualizarGasto(CajaChicaGasto gasto) {
        String sqlGasto = "UPDATE caja_chica_gastos SET indicador = ?, clasificador = ?, situacion = ?, proveedor_id = ?, tipo_comprobante = ?, naturaleza_comprobante = ?, numero_comprobante = ?, fecha_emision = ?, fecha_registro = ?, descripcion = ?, op_gravada = ?, igv = ?, importe_total = ?, es_declaracion_jurada = ?, dj_dni = ?, dj_nombres = ?, dj_personal_id = ?, dj_cargo = ?, dj_oficina = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = conexion();
            conn.setAutoCommit(false);

            try (PreparedStatement pstmt = conn.prepareStatement(sqlGasto)) {
                pstmt.setString(1, gasto.getIndicador());
                pstmt.setString(2, gasto.getClasificador());
                pstmt.setString(3, gasto.getSituacion());

                if (gasto.getProveedorId() > 0) {
                    pstmt.setInt(4, gasto.getProveedorId());
                } else {
                    pstmt.setNull(4, java.sql.Types.INTEGER);
                }

                pstmt.setString(5, gasto.getTipoComprobante());
                pstmt.setString(6, gasto.getNaturalezaComprobante());
                pstmt.setString(7, gasto.getNumeroComprobante());
                pstmt.setString(8, gasto.getFechaEmision());
                pstmt.setString(9, gasto.getFechaRegistro());
                pstmt.setString(10, gasto.getDescripcion());
                pstmt.setDouble(11, gasto.getOpGravada());
                pstmt.setDouble(12, gasto.getIgv());
                pstmt.setDouble(13, gasto.getImporteTotal());
                pstmt.setInt(14, gasto.getEsDeclaracionJurada());
                pstmt.setString(15, gasto.getDjDni());
                pstmt.setString(16, gasto.getDjNombres());

                // Se utiliza el ID del gasto para el WHERE
                pstmt.setInt(17, gasto.getDjPersonalId());
                pstmt.setString(18, gasto.getDjCargo());
                pstmt.setString(19, gasto.getDjOficina());
                pstmt.setInt(20, gasto.getId());
                pstmt.executeUpdate();
            }

            // Recalcular los montos (Total Gastado y Saldo Actual) en la tabla del periodo
            String sqlUpdateTotales = "UPDATE caja_chica_periodos SET total_gastado = (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?), saldo_actual = monto_apertura - (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?) WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlUpdateTotales)) {
                pstmt.setInt(1, gasto.getPeriodoId());
                pstmt.setInt(2, gasto.getPeriodoId());
                pstmt.setInt(3, gasto.getPeriodoId());
                pstmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) {}
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
        }
    }

    // =========================================================================
    // MÉTODO ELIMINAR GASTO
    // =========================================================================
    public static boolean eliminarGasto(int idGasto) {
        Connection conn = null;
        try {
            conn = conexion();
            conn.setAutoCommit(false);

            // 1. Obtener el periodo_id antes de eliminar el gasto para poder recalcular los totales
            int periodoId = -1;
            String sqlSelectPeriodo = "SELECT periodo_id FROM caja_chica_gastos WHERE id = ?";
            try (PreparedStatement pstSelect = conn.prepareStatement(sqlSelectPeriodo)) {
                pstSelect.setInt(1, idGasto);
                try (ResultSet rs = pstSelect.executeQuery()) {
                    if (rs.next()) {
                        periodoId = rs.getInt("periodo_id");
                    }
                }
            }

            if (periodoId != -1) {
                // 2. Eliminar el gasto
                String sqlDelete = "DELETE FROM caja_chica_gastos WHERE id = ?";
                try (PreparedStatement pstDelete = conn.prepareStatement(sqlDelete)) {
                    pstDelete.setInt(1, idGasto);
                    pstDelete.executeUpdate();
                }

                // 3. Recalcular los montos del periodo
                String sqlUpdateTotales = "UPDATE caja_chica_periodos SET total_gastado = (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?), saldo_actual = monto_apertura - (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?) WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlUpdateTotales)) {
                    pstmt.setInt(1, periodoId);
                    pstmt.setInt(2, periodoId);
                    pstmt.setInt(3, periodoId);
                    pstmt.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) {}
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
        }
    }
// =========================================================================
// OBTENER REPOSICIÓN POR PERÍODO
// =========================================================================

    public static String[] obtenerReposicionPorPeriodo(int periodoId) {

        String sql =
                "SELECT cheque_rendicion, " +
                        "tipo_pago, " +
                        "numero_operacion, " +
                        "numero_comprobante, " +
                        "fecha_reposicion, " +
                        "monto, " +
                        "observaciones " +
                        "FROM caja_chica_reposiciones " +
                        "WHERE periodo_id = ? " +
                        "LIMIT 1";

        try (
                Connection conn = conexion();
                PreparedStatement pstmt =
                        conn.prepareStatement(sql)
        ) {

            pstmt.setInt(1, periodoId);

            try (ResultSet rs = pstmt.executeQuery()) {

                if (rs.next()) {

                    return new String[]{

                            rs.getString("cheque_rendicion"),

                            rs.getString("tipo_pago"),

                            rs.getString("numero_operacion"),

                            rs.getString("numero_comprobante"),

                            rs.getString("fecha_reposicion"),

                            String.valueOf(
                                    rs.getDouble("monto")
                            ),

                            rs.getString("observaciones")
                    };
                }
            }

        } catch (SQLException e) {

            System.err.println(
                    "Error al obtener reposición: "
                            + e.getMessage()
            );

            e.printStackTrace();
        }

        return null;
    }
}
