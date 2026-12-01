package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.RegistroBanda;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class InventarioBandaDAO {
    public List<RegistroBanda> obtenerTodos() throws SQLException {
        try (Connection c=DatabaseManager.getConnection();Statement s=c.createStatement();
             ResultSet r=s.executeQuery("SELECT id, cantidad, detalle, observaciones FROM inventario_banda_sinfonica ORDER BY id")) {
            List<RegistroBanda> registros=new ArrayList<>();
            while(r.next()) registros.add(new RegistroBanda(r.getInt("id"),r.getString("cantidad"),r.getString("detalle"),r.getString("observaciones")));
            return registros;
        }
    }
    public RegistroBanda obtenerPorId(Connection c,int id) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT id, cantidad, detalle, observaciones FROM inventario_banda_sinfonica WHERE id=?")) {
            s.setInt(1,id);
            try(ResultSet r=s.executeQuery()) {
                return r.next()?new RegistroBanda(r.getInt("id"),r.getString("cantidad"),r.getString("detalle"),r.getString("observaciones")):null;
            }
        }
    }
    public int guardar(RegistroBanda registro) throws SQLException {
        boolean nuevo=registro.id()==0;
        String sql=nuevo?"INSERT INTO inventario_banda_sinfonica(cantidad,detalle,observaciones) VALUES (?,?,?)":
                "UPDATE inventario_banda_sinfonica SET cantidad=?,detalle=?,observaciones=? WHERE id=?";
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setString(1,registro.cantidad());s.setString(2,registro.detalle());s.setString(3,registro.observaciones());
            if(!nuevo)s.setInt(4,registro.id());
            if(s.executeUpdate()!=1) throw new SQLException("El registro ya no está disponible. Actualice la lista.");
            if(!nuevo)return registro.id();
            try(Statement identidad=c.createStatement();ResultSet r=identidad.executeQuery("SELECT last_insert_rowid()")) {
                if(!r.next())throw new SQLException("No se obtuvo el ID del nuevo registro.");
                return r.getInt(1);
            }
        }
    }
    public void eliminar(int id) throws SQLException {
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement("DELETE FROM inventario_banda_sinfonica WHERE id=?")) {
            s.setInt(1,id);
            if(s.executeUpdate()!=1)throw new SQLException("El registro ya no está disponible. Actualice la lista.");
        }
    }
}
