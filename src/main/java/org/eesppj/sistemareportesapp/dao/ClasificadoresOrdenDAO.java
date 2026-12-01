package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.model.CreditoPresupuestario;
import org.eesppj.sistemareportesapp.model.FilaPresupuesto;
import java.sql.*;
import java.util.*;

/** Guarda la selección en la misma transacción de la orden, respetando la posición de cada fila. */
final class ClasificadoresOrdenDAO {
    enum Tipo { COMPRA("compra"), SERVICIO("servicio");
        final String tabla;
        Tipo(String sufijo) { tabla = "clasificadores_orden_" + sufijo; }
    }
    private ClasificadoresOrdenDAO() { }

    static void guardar(Connection conexion, Tipo tipo, int orden, List<FilaPresupuesto> filas) throws SQLException {
        // Las firmas anteriores siguen funcionando sin borrar una selección ya guardada.
        if (filas == null) return;
        try (PreparedStatement borrar = conexion.prepareStatement("DELETE FROM " + tipo.tabla + " WHERE orden_id = ?")) {
            borrar.setInt(1, orden); borrar.executeUpdate();
        }
        try (PreparedStatement insertar = conexion.prepareStatement("INSERT INTO " + tipo.tabla
                + "(orden_id, fila, clasificador, descripcion) VALUES(?, ?, ?, ?)")) {
            for (int n = 0; n < filas.size(); n++) {
                CreditoPresupuestario clasificador = filas.get(n).getClasificador();
                if (clasificador == null) continue;
                insertar.setInt(1, orden); insertar.setInt(2, n);
                insertar.setString(3, clasificador.getClasificador()); insertar.setString(4, clasificador.getDescripcion());
                insertar.executeUpdate();
            }
        }
    }

    static Map<Integer, CreditoPresupuestario> obtener(Connection conexion, Tipo tipo, int orden) throws SQLException {
        Map<Integer, CreditoPresupuestario> resultado = new LinkedHashMap<>();
        try (PreparedStatement consulta = conexion.prepareStatement("SELECT fila, clasificador, descripcion FROM "
                + tipo.tabla + " WHERE orden_id = ? ORDER BY fila")) {
            consulta.setInt(1, orden);
            try (ResultSet datos = consulta.executeQuery()) {
                while (datos.next()) resultado.put(datos.getInt("fila"), new CreditoPresupuestario(0,
                    datos.getString("clasificador"), datos.getString("descripcion")));
            }
        }
        return resultado;
    }
}
