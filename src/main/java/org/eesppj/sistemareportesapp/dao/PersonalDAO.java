package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Personal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PersonalDAO {
    public void insertar(Personal personal) {
        personal.setDni(org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(personal.getDni()));
        String sql = "INSERT INTO personal (dni, nombres_apellidos, centro_costo_oficina, anio_ingreso, situacion, tipo_contrato, oficina) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, personal.getDni());
            pstmt.setString(2, personal.getNombresApellidos());
            pstmt.setString(3, personal.getCentroCostoOficina());
            pstmt.setString(4, personal.getAnioIngreso());
            pstmt.setString(5, personal.getSituacion());
            pstmt.setString(6, personal.getTipoContrato());
            pstmt.setString(7, personal.getOficina());
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo insertar personal.", e);
        }
    }

    public List<Personal> obtenerTodos() {
        List<Personal> lista = new ArrayList<>();
        String sql = "SELECT * FROM personal";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Personal p = new Personal(
                        rs.getInt("id"),
                        rs.getString("dni"),
                        rs.getString("nombres_apellidos"),
                        rs.getString("centro_costo_oficina"),
                        rs.getString("anio_ingreso"),
                        rs.getString("situacion"),
                        rs.getString("tipo_contrato")
                );
                p.setOficina(rs.getString("oficina"));
                lista.add(p);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo obtener personal.", e);
        }
        return lista;
    }

    public void actualizar(Personal personal) {
        actualizar(personal, false);
    }

    /** El formulario de Personal incluye oficina; los consumidores anteriores la conservan. */
    public void actualizar(Personal personal, boolean incluirOficina) {
        personal.setDni(org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(personal.getDni()));
        String sql = "UPDATE personal SET dni = ?, nombres_apellidos = ?, centro_costo_oficina = ?, anio_ingreso = ?, situacion = ?, tipo_contrato = ?, oficina = COALESCE(?, oficina) WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, personal.getDni());
            pstmt.setString(2, personal.getNombresApellidos());
            pstmt.setString(3, personal.getCentroCostoOficina());
            pstmt.setString(4, personal.getAnioIngreso());
            pstmt.setString(5, personal.getSituacion());
            pstmt.setString(6, personal.getTipoContrato());
            pstmt.setString(7, incluirOficina ? personal.getOficina() : null);
            pstmt.setInt(8, personal.getId());
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar personal.", e);
        }
    }

    public void eliminar(int id) {
        String sql = "DELETE FROM personal WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            if (pstmt.executeUpdate() != 1) throw new SQLException("El registro ya no existe o no se pudo guardar.");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo eliminar personal.", e);
        }
    }
}
