package org.eesppj.sistemareportesapp.db;

import org.eesppj.sistemareportesapp.service.BackupService;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** Completa únicamente DNI vacíos con números provisionales, sin cambiar IDs ni documentos históricos. */
public final class MigracionDniPersonal {
    private MigracionDniPersonal() { }
    public static void aplicar(Connection c) throws SQLException {
        List<Integer> vacios = new ArrayList<>(); Set<String> usados = new HashSet<>();
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT id,dni FROM personal ORDER BY id")) {
            while (r.next()) {
                String dni = r.getString("dni");
                if (dni == null || dni.isBlank()) vacios.add(r.getInt("id")); else usados.add(dni.trim());
            }
        }
        if (!vacios.isEmpty()) {
            try { BackupService.crear(Path.of("sistema_reportes.db"), Path.of("Backups", "Antes_DNI_Obligatorio")); }
            catch (Exception e) { throw new SQLException("No se pudo respaldar la base antes de completar los DNI provisionales.", e); }
        }
        boolean auto = c.getAutoCommit(); c.setAutoCommit(false);
        try {
            int candidato = 90000001;
            try (PreparedStatement s = c.prepareStatement("UPDATE personal SET dni=? WHERE id=? AND (dni IS NULL OR TRIM(dni)='')")) {
                for (int id : vacios) {
                    while (usados.contains(Integer.toString(candidato))) candidato++;
                    if (candidato > 99999999) throw new SQLException("No hay números provisionales de DNI disponibles.");
                    String dni = Integer.toString(candidato++); usados.add(dni);
                    s.setString(1, dni); s.setInt(2, id); s.executeUpdate();
                }
            }
            try (Statement s = c.createStatement()) {
                String condicion = "NEW.dni IS NULL OR LENGTH(NEW.dni)<>8 OR NEW.dni GLOB '*[^0-9]*'";
                s.execute("CREATE TRIGGER IF NOT EXISTS personal_dni_insert BEFORE INSERT ON personal WHEN " + condicion + " BEGIN SELECT RAISE(ABORT,'DNI debe tener 8 digitos'); END");
                s.execute("CREATE TRIGGER IF NOT EXISTS personal_dni_update BEFORE UPDATE OF dni ON personal WHEN " + condicion + " BEGIN SELECT RAISE(ABORT,'DNI debe tener 8 digitos'); END");
            }
            c.commit();
        } catch (SQLException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(auto); }
    }
}
