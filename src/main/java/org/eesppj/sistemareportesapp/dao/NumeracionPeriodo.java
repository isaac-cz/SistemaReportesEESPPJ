package org.eesppj.sistemareportesapp.dao;

import java.sql.*;

/** Contexto por instancia de DAO: elegir un periodo en una vista no cambia las otras. */
public final class NumeracionPeriodo {
    public enum Tipo {
        COMPRA("ordenes_compra"), SERVICIO("ordenes_servicio"), PECOSA("reportes");
        final String tabla;
        Tipo(String tabla) { this.tabla=tabla; }
    }
    private final Tipo tipo;
    private Integer periodo;
    public NumeracionPeriodo(Tipo tipo) { this.tipo=tipo; }
    public int periodo() { return periodo==null ? new PeriodoDAO().activo().id() : periodo; }
    public void seleccionar(int id) { new PeriodoDAO().obtener(id); periodo=id; }
    public String filtro() { return "periodo_id="+periodo(); }
    public int siguiente(Connection c) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT COALESCE(MAX(numero),0)+1 FROM "+tipo.tabla+" WHERE periodo_id=?")) {
            s.setInt(1,periodo());try(ResultSet r=s.executeQuery()){return r.next()?r.getInt(1):1;}
        }
    }
    public int interno(Connection c,int numero) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT id FROM "+tipo.tabla+" WHERE periodo_id=? AND numero=?")) {
            s.setInt(1,periodo());s.setInt(2,numero);try(ResultSet r=s.executeQuery()){return r.next()?r.getInt(1):-1;}
        }
    }
    public int reservarId(Connection c,int numero) throws SQLException {
        // Conserva la identidad previa cuando es posible; los periodos posteriores pueden repetir el número.
        try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM "+tipo.tabla+" WHERE id=?")) {
            s.setInt(1,numero);try(ResultSet r=s.executeQuery()){if(!r.next())return numero;}
        }
        try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COALESCE(MAX(id),0)+1 FROM "+tipo.tabla)){return r.next()?r.getInt(1):1;}
    }
    public void asociar(Connection c,int id,int numero) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE "+tipo.tabla+" SET periodo_id=?,numero=? WHERE id=?")) {
            s.setInt(1,periodo());s.setInt(2,numero);s.setInt(3,id);s.executeUpdate();
        }
    }
}
