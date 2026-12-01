package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Usuario;
import org.eesppj.sistemareportesapp.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAO {

    /**
     * Valida usuario y contraseña. Devuelve el Usuario si las credenciales son correctas, o null si no lo son.
     */
    public Usuario autenticar(String usuario, String passwordPlano) {
        if (usuario == null || passwordPlano == null) return null;

        String sql = "SELECT * FROM usuarios WHERE usuario = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, usuario.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String hashGuardado = rs.getString("password_hash");
                    String hashIngresado = PasswordUtil.hash(passwordPlano);
                    if (hashGuardado != null && hashGuardado.equals(hashIngresado)) {
                        return new Usuario(rs.getInt("id"), rs.getString("usuario"), hashGuardado);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean existeUsuario(String usuario) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE usuario = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, usuario.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Usuario> obtenerTodos() {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT * FROM usuarios ORDER BY usuario ASC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new Usuario(rs.getInt("id"), rs.getString("usuario"), rs.getString("password_hash")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Actualiza el nombre de usuario y/o la contraseña de un usuario existente.
     * Pasar null (o cadena vacía) en cualquiera de los dos parámetros para no modificar ese dato.
     */
    public boolean actualizarCredenciales(int id, String nuevoUsuario, String nuevaPasswordPlano) {
        boolean cambiaUsuario = nuevoUsuario != null && !nuevoUsuario.trim().isEmpty();
        boolean cambiaPassword = nuevaPasswordPlano != null && !nuevaPasswordPlano.trim().isEmpty();

        if (!cambiaUsuario && !cambiaPassword) return false;

        List<String> sets = new ArrayList<>();
        if (cambiaUsuario) sets.add("usuario = ?");
        if (cambiaPassword) sets.add("password_hash = ?");

        String sql = "UPDATE usuarios SET " + String.join(", ", sets) + " WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            int idx = 1;
            if (cambiaUsuario) pstmt.setString(idx++, nuevoUsuario.trim());
            if (cambiaPassword) pstmt.setString(idx++, PasswordUtil.hash(nuevaPasswordPlano.trim()));
            pstmt.setInt(idx, id);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}