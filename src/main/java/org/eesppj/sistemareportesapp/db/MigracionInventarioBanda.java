package org.eesppj.sistemareportesapp.db;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

/** Extensión idempotente; nunca reconstruye tablas ni modifica registros existentes. */
final class MigracionInventarioBanda {
    private MigracionInventarioBanda() { }
    static void aplicar(Connection conexion) throws SQLException {
        try(Statement s=conexion.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS inventario_banda_sinfonica (id INTEGER PRIMARY KEY AUTOINCREMENT, cantidad TEXT, detalle TEXT, observaciones TEXT)");
            Set<String> columnas=new HashSet<>();
            try(ResultSet r=s.executeQuery("PRAGMA table_info(inventario_banda_sinfonica)")) {
                while(r.next())columnas.add(r.getString("name"));
            }
            if(!columnas.contains("observaciones"))s.execute("ALTER TABLE inventario_banda_sinfonica ADD COLUMN observaciones TEXT");
        }
    }
}
