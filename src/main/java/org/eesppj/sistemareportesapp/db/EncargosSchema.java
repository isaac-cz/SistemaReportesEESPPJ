package org.eesppj.sistemareportesapp.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.*;

/** Migración inicial del módulo, ejecutada al acceder a él; idempotente y atómica. */
public final class EncargosSchema {
    private EncargosSchema() {}
    public static void inicializar() throws SQLException {
        try (var in = EncargosSchema.class.getResourceAsStream("/encargos/schema.sql")) {
            if (in == null) throw new SQLException("No se encontró la migración de Encargos Internos.");
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = conexion(); Statement s = c.createStatement()) {
                s.execute("BEGIN IMMEDIATE");
                try {
                    for (String sentencia : sql.split("-- @statement")) {
                        if (!sentencia.isBlank()) s.execute(sentencia.trim());
                    }
                    agregarTipoGasto(c);
                    s.execute("COMMIT");
                } catch (SQLException e) {
                    try { s.execute("ROLLBACK"); }
                    catch (SQLException fallo) { e.addSuppressed(fallo); }
                    throw e;
                }
            }
        } catch (IOException e) { throw new SQLException("No se pudo leer la migración.", e); }
    }
    /** Migración idempotente: conserva todos los registros anteriores. */
    private static void agregarTipoGasto(Connection c) throws SQLException {
        boolean existe = false;
        try (Statement s = c.createStatement();
             ResultSet r = s.executeQuery("PRAGMA table_info(encargos_internos_gastos)")) {
            while (r.next()) {
                if ("tipo_gasto".equalsIgnoreCase(r.getString("name"))) {
                    existe = true;
                    break;
                }
            }
        }
        if (!existe) {
            try (Statement s = c.createStatement()) {
                s.execute("ALTER TABLE encargos_internos_gastos "
                        + "ADD COLUMN tipo_gasto TEXT NOT NULL DEFAULT ''");
            }
        }
    }
    public static Connection conexion() throws SQLException {
        Connection c = DatabaseManager.getConnection();
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys=ON"); s.execute("PRAGMA busy_timeout=10000");
        } catch (SQLException e) { c.close(); throw e; }
        return c;
    }
}
