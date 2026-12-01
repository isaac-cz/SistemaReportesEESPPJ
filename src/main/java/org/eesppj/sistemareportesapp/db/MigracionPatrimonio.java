package org.eesppj.sistemareportesapp.db;
import java.sql.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
/** Extensión aditiva. La marca de inicialización evita resucitar oficinas renombradas o eliminadas. */
final class MigracionPatrimonio {
    private MigracionPatrimonio() { }
    static void aplicar(Connection c) throws SQLException {
        boolean auto=c.getAutoCommit();c.setAutoCommit(false);
        try(Statement s=c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS patrimonio_oficinas(id INTEGER PRIMARY KEY AUTOINCREMENT,nombre TEXT NOT NULL UNIQUE COLLATE NOCASE)");
            s.execute("CREATE TABLE IF NOT EXISTS patrimonio_bienes(id INTEGER PRIMARY KEY AUTOINCREMENT,oficina_id INTEGER NOT NULL REFERENCES patrimonio_oficinas(id),codigo TEXT,denominacion TEXT,marca TEXT,modelo TEXT,color TEXT,serie TEXT,dimensiones TEXT,situacion TEXT,estado TEXT,observaciones TEXT,procedimiento TEXT,otros TEXT,huella_importacion TEXT UNIQUE)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_patrimonio_oficina ON patrimonio_bienes(oficina_id)");
            s.execute("CREATE TABLE IF NOT EXISTS patrimonio_migraciones(clave TEXT PRIMARY KEY)");
            boolean inicializado;
            try(ResultSet rs=s.executeQuery("SELECT 1 FROM patrimonio_migraciones WHERE clave='oficinas-anexo007'")) { inicializado=rs.next(); }
            if(!inicializado) {
                InputStream in=MigracionPatrimonio.class.getResourceAsStream("/patrimonio/oficinas.txt");
                if(in==null)throw new SQLException("No se encontró el catálogo inicial de oficinas.");
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
                    PreparedStatement insert=c.prepareStatement("INSERT OR IGNORE INTO patrimonio_oficinas(nombre) VALUES(?)")) {
                    for(String nombre:reader.lines().toList())if(!nombre.isBlank()) {insert.setString(1,nombre.strip());insert.executeUpdate();}
                }
                s.executeUpdate("INSERT INTO patrimonio_migraciones(clave) VALUES('oficinas-anexo007')");
            }
            c.commit();
        } catch(SQLException | IOException | RuntimeException e) {
            c.rollback();throw new SQLException("No se pudo preparar el inventario patrimonial: "+e.getMessage(),e);
        } finally { c.setAutoCommit(auto); }
    }
}
