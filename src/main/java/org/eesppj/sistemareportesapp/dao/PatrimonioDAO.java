package org.eesppj.sistemareportesapp.dao;
import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.*;
import java.sql.*;
import java.util.*;

/** Todas las operaciones patrimoniales quedan aisladas de artículos, PECOSA y Banda Sinfónica. */
public final class PatrimonioDAO {
    private static final String CAMPOS="codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros";
    private static final String INSERT="INSERT INTO patrimonio_bienes(oficina_id,"+CAMPOS+",huella_importacion) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
    public List<OficinaPatrimonial> oficinas() throws SQLException {
        try(Connection c=DatabaseManager.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id,nombre FROM patrimonio_oficinas ORDER BY id")) {
            List<OficinaPatrimonial> lista=new ArrayList<>();while(r.next())lista.add(new OficinaPatrimonial(r.getInt(1),r.getString(2)));return lista;
        }
    }
    private String nombre(String n) throws SQLException {if(n==null||n.isBlank())throw new SQLException("Escriba el nombre de la oficina.");return n.strip();}
    public int crearOficina(String nombre) throws SQLException {
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO patrimonio_oficinas(nombre) VALUES(?)",Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1,nombre(nombre));s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){if(r.next())return r.getInt(1);throw new SQLException("No se obtuvo el ID de la oficina.");}
        }
    }
    public void renombrarOficina(int id,String nombre) throws SQLException {
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement("UPDATE patrimonio_oficinas SET nombre=? WHERE id=?")) {
            s.setString(1,nombre(nombre));s.setInt(2,id);exigir(s.executeUpdate());
        }
    }
    /** La UI confirma expresamente el número de bienes que se eliminarán junto con la oficina. */
    public void eliminarOficina(int id) throws SQLException {
        try(Connection c=DatabaseManager.getConnection()) {c.setAutoCommit(false);
            try(PreparedStatement b=c.prepareStatement("DELETE FROM patrimonio_bienes WHERE oficina_id=?");PreparedStatement o=c.prepareStatement("DELETE FROM patrimonio_oficinas WHERE id=?")) {
                b.setInt(1,id);b.executeUpdate();o.setInt(1,id);exigir(o.executeUpdate());c.commit();
            } catch(SQLException e){c.rollback();throw e;}
        }
    }
    public List<BienPatrimonial> bienes(int oficina) throws SQLException {
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement("SELECT id,oficina_id,"+CAMPOS+" FROM patrimonio_bienes WHERE oficina_id=? ORDER BY id")) {
            s.setInt(1,oficina);try(ResultSet r=s.executeQuery()){List<BienPatrimonial> l=new ArrayList<>();while(r.next())l.add(new BienPatrimonial(r.getInt(1),r.getInt(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8),r.getString(9),r.getString(10),r.getString(11),r.getString(12),r.getString(13),r.getString(14)));return l;}
        }
    }
    private void comprobarOficina(Connection c,int id) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM patrimonio_oficinas WHERE id=?")){s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(!r.next())throw new SQLException("La oficina ya no existe. Actualice la lista.");}}
    }
    private void valores(PreparedStatement s,int inicio,BienPatrimonial b) throws SQLException {
        int n=inicio;for(String v:b.valores())s.setString(n++,v);s.setString(n,b.otros());
    }
    public int guardar(BienPatrimonial b) throws SQLException {
        try(Connection c=DatabaseManager.getConnection()) {comprobarOficina(c,b.oficinaId());
            if(b.id()==0)try(PreparedStatement s=c.prepareStatement(INSERT,Statement.RETURN_GENERATED_KEYS)) {
                s.setInt(1,b.oficinaId());valores(s,2,b);s.setString(14,null);s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){if(r.next())return r.getInt(1);throw new SQLException("No se obtuvo el ID del bien.");}
            }
            String asignaciones=Arrays.stream(CAMPOS.split(",")).map(v->v+"=?").collect(java.util.stream.Collectors.joining(","));
            try(PreparedStatement s=c.prepareStatement("UPDATE patrimonio_bienes SET "+asignaciones+" WHERE id=? AND oficina_id=?")) {
                valores(s,1,b);s.setInt(13,b.id());s.setInt(14,b.oficinaId());exigir(s.executeUpdate());return b.id();
            }
        }
    }
    public void eliminarBien(int id,int oficina) throws SQLException {
        try(Connection c=DatabaseManager.getConnection();PreparedStatement s=c.prepareStatement("DELETE FROM patrimonio_bienes WHERE id=? AND oficina_id=?")){s.setInt(1,id);s.setInt(2,oficina);exigir(s.executeUpdate());}
    }
    /** Traslado atómico: si falta un bien o su origen cambió, ninguno se mueve. */
    public void trasladar(int origen,int destino,List<Integer> ids) throws SQLException {
        if(origen==destino||ids.isEmpty())throw new SQLException("Seleccione bienes y una oficina de destino diferente.");
        try(Connection c=DatabaseManager.getConnection()) {c.setAutoCommit(false);
            try {comprobarOficina(c,origen);comprobarOficina(c,destino);
                try(PreparedStatement s=c.prepareStatement("UPDATE patrimonio_bienes SET oficina_id=? WHERE id=? AND oficina_id=?")) {
                    for(int id:new LinkedHashSet<>(ids)){s.setInt(1,destino);s.setInt(2,id);s.setInt(3,origen);exigir(s.executeUpdate());}
                }c.commit();
            }catch(SQLException e){c.rollback();throw e;}
        }
    }
    public record Importado(BienPatrimonial bien,String huella) { }
    /** Importación aditiva; la huella de hoja, fila y contenido evita repetir la misma importación. */
    public int importar(int oficina,List<Importado> datos) throws SQLException {
        try(Connection c=DatabaseManager.getConnection()) {c.setAutoCommit(false);int nuevos=0;
            try {comprobarOficina(c,oficina);
                try(PreparedStatement existe=c.prepareStatement("SELECT 1 FROM patrimonio_bienes WHERE huella_importacion=?");PreparedStatement s=c.prepareStatement(INSERT)) {
                    for(Importado d:datos) {if(d.huella()==null||d.huella().isBlank())throw new SQLException("Falta la identificación de la fila importada.");
                        existe.setString(1,d.huella());try(ResultSet r=existe.executeQuery()){if(r.next())continue;}
                        s.setInt(1,oficina);valores(s,2,d.bien());s.setString(14,d.huella());s.executeUpdate();nuevos++;
                    }
                }c.commit();return nuevos;
            }catch(SQLException e){c.rollback();throw e;}
        }
    }
    private void exigir(int cantidad) throws SQLException {if(cantidad!=1)throw new SQLException("El registro ya no está disponible o cambió de oficina. Actualice la lista.");}
}
