package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Periodo;
import java.sql.*;
import java.util.*;

public final class PeriodoDAO {
    public List<Periodo> todos() {
        List<Periodo> lista = new ArrayList<>();
        try(Connection c=DatabaseManager.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id,nombre,activo FROM periodos ORDER BY id DESC")) {
            while(r.next()) lista.add(new Periodo(r.getInt(1),r.getString(2),r.getInt(3)==0));
        } catch(SQLException e) { throw new IllegalStateException("No se pudieron consultar los periodos.",e); }
        return lista;
    }
    public Periodo activo() { return todos().stream().filter(p->!p.terminado()).findFirst().orElseThrow(()->new IllegalStateException("No hay un periodo activo.")); }
    public Periodo obtener(int id) { return todos().stream().filter(p->p.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("El periodo no existe.")); }
}
