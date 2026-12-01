package org.eesppj.sistemareportesapp.db;

import java.sql.*;

/** Mantiene los ID internos y todas sus relaciones; separa el número visible por periodo. */
final class MigracionPeriodos {
    private MigracionPeriodos() { }
    static void aplicar(Connection c) throws SQLException {
        c.setAutoCommit(false);
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS periodos (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT COLLATE NOCASE UNIQUE, activo INTEGER NOT NULL DEFAULT 0 CHECK(activo IN (0,1)), cerrado TEXT)");
            s.execute("CREATE UNIQUE INDEX IF NOT EXISTS un_periodo_activo ON periodos(activo) WHERE activo=1");
            s.execute("INSERT INTO periodos(id,nombre,activo) SELECT 1,NULL,1 WHERE NOT EXISTS(SELECT 1 FROM periodos)");
            for (String tabla : new String[]{"ordenes_compra", "ordenes_servicio", "reportes"}) {
                if (!columna(c, tabla, "periodo_id")) s.execute("ALTER TABLE " + tabla + " ADD COLUMN periodo_id INTEGER NOT NULL DEFAULT 1 REFERENCES periodos(id)");
                if (!columna(c, tabla, "numero")) s.execute("ALTER TABLE " + tabla + " ADD COLUMN numero INTEGER");
                s.executeUpdate("UPDATE " + tabla + " SET numero=id WHERE numero IS NULL");
                s.execute("CREATE UNIQUE INDEX IF NOT EXISTS " + tabla + "_periodo_numero ON " + tabla + "(periodo_id,numero)");
            }
            c.commit();
        } catch (SQLException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(true); }
    }
    private static boolean columna(Connection c, String tabla, String nombre) throws SQLException {
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery("PRAGMA table_info("+tabla+")")) {
            while(r.next()) if(nombre.equals(r.getString("name"))) return true;
        }
        return false;
    }
}
