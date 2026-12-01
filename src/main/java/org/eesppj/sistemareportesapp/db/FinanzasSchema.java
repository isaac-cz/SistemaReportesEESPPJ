package org.eesppj.sistemareportesapp.db;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
/** Migración aditiva y atómica. No reemplaza tablas ni datos del sistema original. */
public final class FinanzasSchema {
    private FinanzasSchema() {}
    public static void inicializar() throws SQLException {
        try (var in = FinanzasSchema.class.getResourceAsStream("/caja-chica/schema.sql")) {
            if (in == null) throw new SQLException("No se encontró el esquema de Caja Chica.");
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = DatabaseManager.getConnection(); Statement s = c.createStatement()) {
                boolean migrarPersonal = true;
                try (ResultSet r = s.executeQuery("PRAGMA table_info(personal)")) {
                    while (r.next()) if ("oficina".equalsIgnoreCase(r.getString("name"))) migrarPersonal = false;
                }
                if (migrarPersonal) {
                    try {
                        org.eesppj.sistemareportesapp.service.BackupService.crear(
                            java.nio.file.Path.of("sistema_reportes.db"),
                            java.nio.file.Path.of("Backups", "Antes_Integracion_Finanzas"));
                    } catch (Exception e) { throw new SQLException("No se pudo crear la copia previa a la integración.",e); }
                }
                c.setAutoCommit(false);
                try {
                    columna(c,"personal","oficina","TEXT NOT NULL DEFAULT ''");
                    for (String sentencia : sql.split("-- @statement")) if (!sentencia.isBlank()) s.execute(sentencia.trim());
                    columna(c,"caja_chica_periodos","fecha_cierre","TEXT");
                    columna(c,"caja_chica_periodos","observaciones_cierre","TEXT");
                    columna(c,"caja_chica_periodos","fecha_reapertura","TEXT");
                    columna(c,"caja_chica_periodos","fecha_nuevo_cierre","TEXT");
                    columna(c,"caja_chica_gastos","fecha_registro","TEXT");
                    columna(c,"caja_chica_gastos","dj_dni","TEXT");
                    columna(c,"caja_chica_gastos","dj_nombres","TEXT");
                    columna(c,"caja_chica_gastos","dj_personal_id","INTEGER");
                    columna(c,"caja_chica_gastos","dj_cargo","TEXT NOT NULL DEFAULT ''");
                    columna(c,"caja_chica_gastos","dj_oficina","TEXT NOT NULL DEFAULT ''");
                    c.commit();
                } catch (SQLException e) { c.rollback(); throw e; }
            }
        } catch (IOException e) { throw new SQLException("No se pudo leer la migración financiera.",e); }
    }
    private static void columna(Connection c,String tabla,String nombre,String definicion) throws SQLException {
        try (Statement s=c.createStatement();ResultSet rs=s.executeQuery("PRAGMA table_info("+tabla+")")) {
            while(rs.next()) if(nombre.equalsIgnoreCase(rs.getString("name"))) return;
        }
        try(Statement s=c.createStatement()) { s.execute("ALTER TABLE "+tabla+" ADD COLUMN "+nombre+" "+definicion); }
    }
}
