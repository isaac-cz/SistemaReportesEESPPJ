package org.eesppj.sistemareportesapp.dao;

import org.eesppj.sistemareportesapp.db.EncargosSchema;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.EncargoImportes;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Persistencia exclusiva del módulo. Los catálogos existentes se consultan sin modificarlos. */
public final class EncargosDAO {
    public static final List<String> COMPROBANTES = List.of("Factura", "Boleta de Venta", "Recibo por Honorarios", "Ticket autorizado");
    public EncargosDAO() throws SQLException { org.eesppj.sistemareportesapp.db.FinanzasSchema.inicializar(); EncargosSchema.inicializar(); }
    @FunctionalInterface private interface Operacion<T> { T ejecutar(Connection c) throws SQLException; }
    private <T> T escribir(Operacion<T> accion) throws SQLException {
        try (Connection c = EncargosSchema.conexion(); Statement s = c.createStatement()) {
            s.execute("BEGIN IMMEDIATE");
            try { T dato = accion.ejecutar(c); s.execute("COMMIT"); return dato; }
            catch (SQLException | RuntimeException e) { try { s.execute("ROLLBACK"); } catch(SQLException fallo) { e.addSuppressed(fallo); } throw e; }
        }
    }
    public List<Personal> personal() throws SQLException {
        try (Connection c = EncargosSchema.conexion(); PreparedStatement s = c.prepareStatement("SELECT id,dni,nombres_apellidos,centro_costo_oficina,oficina FROM personal ORDER BY nombres_apellidos"); ResultSet r = s.executeQuery()) {
            List<Personal> lista = new ArrayList<>();
            while(r.next()) lista.add(new Personal(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
            return lista;
        }
    }
    /** Solo completa el nuevo dato opcional; conserva todos los campos originales. */
    public void actualizarOficina(int id, String oficina) throws SQLException {
        texto(oficina,"Oficina",150,false);
        escribir(c -> {
            try (PreparedStatement s=c.prepareStatement("UPDATE personal SET oficina=? WHERE id=?")) {
                s.setString(1,oficina.trim()); s.setInt(2,id);
                if(s.executeUpdate()!=1) throw new IllegalArgumentException("El responsable ya no existe en Personal.");
            }
            return null;
        });
    }
    public record ProveedorEncargo(String documento, String nombre) { @Override public String toString() { return nombre + " · " + documento; } }
    public List<ProveedorEncargo> proveedores() throws SQLException {
        try (Connection c = EncargosSchema.conexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT ruc,senores FROM proveedores_compra ORDER BY senores")) {
            List<ProveedorEncargo> lista = new ArrayList<>();
            while(r.next()) lista.add(new ProveedorEncargo(r.getString(1),r.getString(2)));
            return lista;
        }
    }
    public List<EncargoInterno> listar() throws SQLException {
        try (Connection c = EncargosSchema.conexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM encargos_internos ORDER BY id DESC")) {
            List<EncargoInterno> lista = new ArrayList<>(); while(r.next()) lista.add(encargo(r)); return lista;
        }
    }
    private EncargoInterno obtener(Connection c, long id) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM encargos_internos WHERE id=?")) {
            s.setLong(1,id); try(ResultSet r = s.executeQuery()) { if(!r.next()) throw new IllegalArgumentException("El encargo ya no existe."); return encargo(r); }
        }
    }
    private static EncargoInterno encargo(ResultSet r) throws SQLException {
        return new EncargoInterno(r.getLong("id"),r.getInt("personal_id"),r.getString("responsable"),r.getString("dni"),r.getString("cargo"),r.getString("oficina"),r.getString("actividad"),LocalDate.parse(r.getString("fecha_actividad")),r.getLong("recibido_centimos"),LocalDate.parse(r.getString("fecha_apertura")),LocalDate.parse(r.getString("fecha_rendicion")),r.getString("documento"),r.getString("estado"));
    }
    private List<EncargoGasto> gastos(Connection c, long id) throws SQLException {
        try(PreparedStatement s = c.prepareStatement("SELECT * FROM encargos_internos_gastos WHERE encargo_id=? ORDER BY fecha,id")) {
            s.setLong(1,id); try(ResultSet r = s.executeQuery()) {
                List<EncargoGasto> lista = new ArrayList<>();
                while(r.next()) lista.add(new EncargoGasto(r.getLong("id"),r.getLong("encargo_id"),EncargoGasto.Tipo.valueOf(r.getString("tipo_registro")),r.getString("comprobante"),r.getString("naturaleza"),r.getString("numero"),LocalDate.parse(r.getString("fecha")),LocalDate.parse(r.getString("fecha_registro")),r.getString("proveedor_documento"),r.getString("proveedor"),r.getString("descripcion"),r.getLong("gravada_centimos"),r.getLong("igv_centimos"),r.getLong("importe_centimos"),r.getString("observaciones"),r.getString("situacion"),r.getString("tipo_gasto")));
                return lista;
            }
        }
    }
    public EncargoRendicion rendicion(long id) throws SQLException {
        try(Connection c = EncargosSchema.conexion()) {
            c.setAutoCommit(false);
            try { EncargoRendicion datos = new EncargoRendicion(obtener(c,id),gastos(c,id)); c.commit(); return datos; }
            catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    /** Todas las hojas del Excel se obtienen con la misma lectura de la base de datos. */
    public List<EncargoRendicion> rendiciones() throws SQLException {
        try(Connection c=EncargosSchema.conexion()) {
            c.setAutoCommit(false);
            try {
                List<EncargoInterno> lista=new ArrayList<>();
                try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM encargos_internos ORDER BY id")) {
                    while(r.next())lista.add(encargo(r));
                }
                List<EncargoRendicion> resultado=new ArrayList<>();
                for(EncargoInterno e:lista)resultado.add(new EncargoRendicion(e,gastos(c,e.id())));
                c.commit();return List.copyOf(resultado);
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    /** El nombre, DNI, cargo y oficina siempre se leen del personal elegido en la BD. */
    public long guardarEncargo(long id, int personalId, String actividad, LocalDate fecha,
            long recibido, LocalDate rendicion, String documento) throws SQLException {
        texto(actividad,"Actividad / evento",250,true); texto(documento,"Documento de encargo",150,false);
        if(fecha==null || rendicion==null) throw new IllegalArgumentException("Indique la fecha de la actividad y de la rendición.");
        importe(recibido);
        return escribir(c -> {
            if(id!=0) {
                EncargoInterno anterior = obtener(c,id); exigirAbierto(anterior);
                // La identidad histórica del responsable se conserva si no se cambia la selección.
                if(anterior.personalId()==personalId) {
                    actualizar(c,id,personalId,anterior.responsable(),anterior.dni(),anterior.cargo(),anterior.oficina(),actividad,fecha,recibido,rendicion,documento);
                    return id;
                }
            }
            try(PreparedStatement s=c.prepareStatement("SELECT * FROM personal WHERE id=?")) {
                s.setInt(1,personalId); try(ResultSet r=s.executeQuery()) {
                    if(!r.next()) throw new IllegalArgumentException("Seleccione un responsable registrado en Personal.");
                    String nombre=r.getString("nombres_apellidos"),dni=r.getString("dni"),cargo=r.getString("centro_costo_oficina"),oficina=r.getString("oficina");
                    texto(nombre,"Nombres del responsable",200,true); texto(cargo,"Cargo del responsable (en Personal)",150,true);
                    if(dni==null || !dni.matches("[0-9]{8}")) throw new IllegalArgumentException("El responsable debe tener un DNI de ocho dígitos en Personal.");
                    if(id!=0) { actualizar(c,id,personalId,nombre,dni,cargo,oficina,actividad,fecha,recibido,rendicion,documento); return id; }
                    try(PreparedStatement ins=c.prepareStatement("INSERT INTO encargos_internos(personal_id,responsable,dni,cargo,oficina,actividad,fecha_actividad,recibido_centimos,fecha_rendicion,documento,fecha_apertura,estado) VALUES(?,?,?,?,?,?,?,?,?,?,?,'ABIERTO')")) {
                        cabecera(ins,personalId,nombre,dni,cargo,oficina,actividad,fecha,recibido,rendicion,documento);
                        ins.setString(11,LocalDate.now().toString()); ins.executeUpdate(); return ultimoId(c);
                    }
                }
            }
        });
    }
    private static void cabecera(PreparedStatement s,int personal,String nombre,String dni,String cargo,String oficina,String actividad,LocalDate fecha,long recibido,LocalDate rendicion,String documento) throws SQLException {
        s.setInt(1,personal); s.setString(2,nombre.trim()); s.setString(3,dni.trim()); s.setString(4,cargo.trim()); s.setString(5,oficina==null?"":oficina.trim()); s.setString(6,actividad.trim()); s.setString(7,fecha.toString()); s.setLong(8,recibido); s.setString(9,rendicion.toString()); s.setString(10,documento.trim());
    }
    private static void actualizar(Connection c,long id,int personal,String nombre,String dni,String cargo,String oficina,String actividad,LocalDate fecha,long recibido,LocalDate rendicion,String documento) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("UPDATE encargos_internos SET personal_id=?,responsable=?,dni=?,cargo=?,oficina=?,actividad=?,fecha_actividad=?,recibido_centimos=?,fecha_rendicion=?,documento=? WHERE id=?")) {
            cabecera(s,personal,nombre,dni,cargo,oficina,actividad,fecha,recibido,rendicion,documento); s.setLong(11,id); s.executeUpdate();
        }
    }
    public void cambiarEstado(long id, boolean abrir) throws SQLException {
        escribir(c->{ obtener(c,id); try(PreparedStatement s=c.prepareStatement("UPDATE encargos_internos SET estado=? WHERE id=?")) { s.setString(1,abrir?"ABIERTO":"CERRADO"); s.setLong(2,id); s.executeUpdate(); } return null; });
    }
    public long guardarGasto(EncargoGasto g) throws SQLException {
        validar(g);
        return escribir(c -> {
            EncargoInterno e=obtener(c,g.encargoId()); exigirAbierto(e);
            if(g.id()!=0) {
                try(PreparedStatement s=c.prepareStatement("SELECT id FROM encargos_internos_gastos WHERE id=? AND encargo_id=?")) {
                    s.setLong(1,g.id());s.setLong(2,g.encargoId());try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El gasto no pertenece al encargo o ya fue eliminado.");}
                }
            }
            long gastado=0;
            for(EncargoGasto fila:gastos(c,e.id())) if(fila.id()!=g.id()){gastado+=fila.importe();}
            if(g.importe()>e.recibido()-gastado)throw new IllegalArgumentException("El importe supera el saldo disponible: "+EncargoImportes.soles(e.recibido()-gastado));
            String campos="tipo_registro=?,comprobante=?,naturaleza=?,numero=?,fecha=?,fecha_registro=?,proveedor_documento=?,proveedor=?,descripcion=?,gravada_centimos=?,igv_centimos=?,importe_centimos=?,observaciones=?,situacion=?,tipo_gasto=?";
            String sql=g.id()==0?"INSERT INTO encargos_internos_gastos(tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto,encargo_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)":"UPDATE encargos_internos_gastos SET "+campos+" WHERE id=? AND encargo_id=?";
            try(PreparedStatement s=c.prepareStatement(sql)) {
                s.setString(1,g.tipo().name());s.setString(2,g.comprobante().trim());s.setString(3,g.naturaleza());s.setString(4,g.numero().trim());s.setString(5,g.fecha().toString());s.setString(6,g.fechaRegistro().toString());s.setString(7,g.proveedorDocumento().trim());s.setString(8,g.proveedor().trim());s.setString(9,g.descripcion().trim());s.setLong(10,g.gravada());s.setLong(11,g.igv());s.setLong(12,g.importe());s.setString(13,g.observaciones().trim());s.setString(14,g.situacion().trim());s.setString(15,g.tipoGasto());
                if(g.id()==0)s.setLong(16,g.encargoId());else{s.setLong(16,g.id());s.setLong(17,g.encargoId());}
                s.executeUpdate();return g.id()==0?ultimoId(c):g.id();
            }
        });
    }
    public void eliminarGasto(long encargoId,long gastoId) throws SQLException {
        escribir(c->{exigirAbierto(obtener(c,encargoId));try(PreparedStatement s=c.prepareStatement("DELETE FROM encargos_internos_gastos WHERE encargo_id=? AND id=?")){s.setLong(1,encargoId);s.setLong(2,gastoId);if(s.executeUpdate()!=1)throw new IllegalArgumentException("El gasto ya no existe.");}return null;});
    }
    private static long ultimoId(Connection c) throws SQLException { try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT last_insert_rowid()")){r.next();return r.getLong(1);} }
    private static void exigirAbierto(EncargoInterno e) { if(!e.abierto())throw new IllegalArgumentException("El encargo está cerrado. Reábralo para registrar cambios."); }
    private static void importe(long n){if(n<=0 || n>EncargoImportes.MAXIMO)throw new IllegalArgumentException("El importe debe ser mayor que cero y estar dentro del rango permitido.");}
    private static void texto(String s,String nombre,int max,boolean obligatorio){if(s==null || obligatorio && s.isBlank() || s.length()>max)throw new IllegalArgumentException(nombre+": "+(obligatorio?"es obligatorio; ":"")+"máximo "+max+" caracteres.");}
    private static void validar(EncargoGasto g) {
        if(g.tipo()==null || g.fecha()==null || g.fechaRegistro()==null)throw new IllegalArgumentException("Indique tipo y fechas del gasto.");
        texto(g.tipoGasto(),"Tipo de gasto",100,false);
        importe(g.importe());texto(g.descripcion(),g.tipo()==EncargoGasto.Tipo.DJ?"Concepto":"Descripción",1000,true);texto(g.observaciones(),"Observaciones",1500,false);texto(g.situacion(),"Situación",80,true);
        texto(g.comprobante(),"Tipo de comprobante",80,false);texto(g.naturaleza(),"Naturaleza",30,false);texto(g.numero(),"Número de comprobante",80,g.tipo()==EncargoGasto.Tipo.COMPROBANTE);texto(g.proveedor(),"Proveedor",200,g.tipo()==EncargoGasto.Tipo.COMPROBANTE);texto(g.proveedorDocumento(),"RUC / DNI",20,false);
        if(g.tipo()==EncargoGasto.Tipo.COMPROBANTE) {
            if(!COMPROBANTES.contains(g.comprobante()) || !List.of("FÍSICO","ELECTRÓNICO").contains(g.naturaleza()))throw new IllegalArgumentException("Seleccione un tipo y naturaleza de comprobante válidos.");
            if(g.gravada()<0 || g.igv()<0 || g.gravada()>EncargoImportes.MAXIMO || g.igv()>EncargoImportes.MAXIMO || g.gravada()+g.igv()!=g.importe())throw new IllegalArgumentException("La operación gravada más el IGV deben coincidir con el importe.");
            if(!g.observaciones().isEmpty())throw new IllegalArgumentException("Las observaciones corresponden a declaraciones juradas.");
        } else if(!g.comprobante().isEmpty() || !g.naturaleza().isEmpty() || !g.numero().isEmpty() || !g.proveedor().isEmpty() || !g.proveedorDocumento().isEmpty() || g.gravada()!=0 || g.igv()!=0)throw new IllegalArgumentException("Una declaración jurada no admite campos de comprobante ni proveedor.");
    }
}
