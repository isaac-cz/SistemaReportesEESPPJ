package org.eesppj.sistemareportesapp.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Tablas complementarias: no modifica ni reconstruye cabeceras o detalles existentes. */
final class MigracionClasificadoresOrden {
    private MigracionClasificadoresOrden() { }
    static void aplicar(Connection conexion) throws SQLException {
        try (Statement sentencia = conexion.createStatement()) {
            for (String tipo : new String[]{"compra", "servicio"}) {
                sentencia.execute("CREATE TABLE IF NOT EXISTS clasificadores_orden_" + tipo + " ("
                    + "orden_id INTEGER NOT NULL, fila INTEGER NOT NULL CHECK(fila >= 0), "
                    + "clasificador TEXT NOT NULL, descripcion TEXT, PRIMARY KEY(orden_id, fila), "
                    + "FOREIGN KEY(orden_id) REFERENCES ordenes_" + tipo + "(id))");
            }
        }
    }
}
