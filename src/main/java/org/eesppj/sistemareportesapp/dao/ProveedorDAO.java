package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Proveedor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProveedorDAO {

    public Proveedor buscarPorRuc(String ruc) {
        String sql = "SELECT * FROM proveedores_compra WHERE ruc = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, ruc.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Proveedor(
                            rs.getInt("id"),
                            rs.getString("ruc"),
                            rs.getString("senores"),
                            rs.getString("direccion"),
                            rs.getString("ciudad"),
                            rs.getString("telefono")
                    );
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo consultar el proveedor.", e);
        }
        return null;
    }

    public List<Proveedor> obtenerTodos() {
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT * FROM proveedores_compra ORDER BY senores ASC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new Proveedor(
                        rs.getInt("id"),
                        rs.getString("ruc"),
                        rs.getString("senores"),
                        rs.getString("direccion"),
                        rs.getString("ciudad"),
                        rs.getString("telefono")
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo cargar proveedores.", e);
        }
        return lista;
    }

    public boolean insertar(Proveedor proveedor) {
        proveedor.setRuc(org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(proveedor.getRuc()));
        String sql = "INSERT INTO proveedores_compra (ruc, senores, direccion, ciudad, telefono) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, proveedor.getRuc().trim());
            pstmt.setString(2, proveedor.getSenores().trim().toUpperCase());
            pstmt.setString(3, proveedor.getDireccion() != null ? proveedor.getDireccion().trim().toUpperCase() : "");
            pstmt.setString(4, proveedor.getCiudad() != null && !proveedor.getCiudad().trim().isEmpty() ? proveedor.getCiudad().trim() : "Puno / San Román / Juliaca");
            pstmt.setString(5, proveedor.getTelefono() != null ? proveedor.getTelefono().trim() : "");

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        proveedor.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar el proveedor.", e);
        }
        return false;
    }

    public boolean actualizar(Proveedor proveedor) {
        proveedor.setRuc(org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(proveedor.getRuc()));
        String sql = "UPDATE proveedores_compra SET ruc = ?, senores = ?, direccion = ?, ciudad = ?, telefono = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, proveedor.getRuc().trim());
            pstmt.setString(2, proveedor.getSenores().trim().toUpperCase());
            pstmt.setString(3, proveedor.getDireccion() != null ? proveedor.getDireccion().trim().toUpperCase() : "");
            pstmt.setString(4, proveedor.getCiudad() != null && !proveedor.getCiudad().trim().isEmpty() ? proveedor.getCiudad().trim() : "Puno / San Román / Juliaca");
            pstmt.setString(5, proveedor.getTelefono() != null ? proveedor.getTelefono().trim() : "");
            pstmt.setInt(6, proveedor.getId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("El proveedor ya no existe o no se pudo guardar.");
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar el proveedor.", e);
        }
    }

    /**
     * Guarda el proveedor: si ya existe el RUC lo actualiza; si es nuevo lo inserta.
     * Es el método que llama directamente el BuscadorProveedorController.
     */
    public boolean guardar(Proveedor proveedor) {
        Proveedor existente = buscarPorRuc(proveedor.getRuc());
        if (existente != null) {
            proveedor.setId(existente.getId());
            return actualizar(proveedor);
        } else {
            return insertar(proveedor);
        }
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM proveedores_compra WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            if (pstmt.executeUpdate() != 1) throw new SQLException("El proveedor ya no existe o no se pudo guardar.");
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo eliminar el proveedor.", e);
        }
    }
}
