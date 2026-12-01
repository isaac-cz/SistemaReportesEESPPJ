package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Articulo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ArticuloDAO {

    public void insertar(Articulo articulo) {
        String sql = "INSERT INTO inventario_articulos (descripcion, unidad_medida, marca, precio_unitario, stock) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, articulo.getDescripcion());
            pstmt.setString(2, articulo.getUnidadMedida());
            pstmt.setString(3, articulo.getMarca());

            if (articulo.getPrecioUnitario() != null) {
                pstmt.setDouble(4, articulo.getPrecioUnitario());
            } else {
                pstmt.setNull(4, Types.DOUBLE);
            }

            pstmt.setDouble(5, articulo.getStock());
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo insertar artículo.", e);
        }
    }

    public List<Articulo> obtenerTodos() {
        List<Articulo> lista = new ArrayList<>();
        String sql = "SELECT * FROM inventario_articulos";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Double precioUnit = rs.getObject("precio_unitario") != null ? rs.getDouble("precio_unitario") : null;
                Articulo a = new Articulo(
                        rs.getInt("id"),
                        rs.getString("descripcion"),
                        rs.getString("unidad_medida"),
                        rs.getString("marca"),
                        precioUnit,
                        rs.getDouble("stock")
                );
                lista.add(a);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo obtener artículos.", e);
        }
        return lista;
    }

    public void actualizar(Articulo articulo) {
        String sql = "UPDATE inventario_articulos SET descripcion = ?, unidad_medida = ?, marca = ?, precio_unitario = ?, stock = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, articulo.getDescripcion());
            pstmt.setString(2, articulo.getUnidadMedida());
            pstmt.setString(3, articulo.getMarca());

            if (articulo.getPrecioUnitario() != null) {
                pstmt.setDouble(4, articulo.getPrecioUnitario());
            } else {
                pstmt.setNull(4, Types.DOUBLE);
            }

            pstmt.setDouble(5, articulo.getStock());
            pstmt.setInt(6, articulo.getId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar artículo.", e);
        }
    }

    public void eliminar(int id) {
        String sql = "DELETE FROM inventario_articulos WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo eliminar artículo.", e);
        }
    }

    /** Necesario para reconstruir las filas de detalle al cargar una orden en modo edición. */
    public Articulo obtenerPorId(int id) {
        String sql = "SELECT * FROM inventario_articulos WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Double precioUnit = rs.getObject("precio_unitario") != null ? rs.getDouble("precio_unitario") : null;
                    return new Articulo(
                            rs.getInt("id"),
                            rs.getString("descripcion"),
                            rs.getString("unidad_medida"),
                            rs.getString("marca"),
                            precioUnit,
                            rs.getDouble("stock")
                    );
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo obtener artículo por id.", e);
        }
        return null;
    }

    // Este método es crucial para cuando generemos el reporte "Pedido Comprobante Salida"
    public void descontarStock(int idArticulo, double cantidadADescontar) {
        String sql = "UPDATE inventario_articulos SET stock = stock - ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setDouble(1, cantidadADescontar);
            pstmt.setInt(2, idArticulo);
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo descontar stock.", e);
        }
    }
}