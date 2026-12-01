package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.CreditoPresupuestario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CreditoPresupuestarioDAO {

    public List<CreditoPresupuestario> obtenerTodos() {
        List<CreditoPresupuestario> lista = new ArrayList<>();
        String sql = "SELECT * FROM credito_presupuestario";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new CreditoPresupuestario(rs.getInt("id"), rs.getString("clasificador"), rs.getString("descripcion")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
}