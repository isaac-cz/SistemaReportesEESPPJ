package org.eesppj.sistemareportesapp.service;

import org.eesppj.sistemareportesapp.dao.PeriodoDAO;
import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Periodo;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Cierre explícito. Journal durable para recuperar movimientos interrumpidos sin restaurar la BD. */
public final class CierrePeriodosService {
    private static final Path DIARIO=Path.of(".cierre-periodo.properties");
    private CierrePeriodosService() { }

    public static void validar(int actual, String anterior, String nuevo) throws IOException {
        Periodo p=new PeriodoDAO().activo();
        if(p.id()!=actual)throw new IllegalStateException("El periodo activo cambió. Vuelva a iniciar el proceso.");
        String viejo=p.inicial()?RutasPeriodo.validarNombre(anterior):p.nombre();
        String siguiente=RutasPeriodo.validarNombre(nuevo);
        if(viejo.equalsIgnoreCase(siguiente))throw new IllegalArgumentException("El nuevo periodo debe tener otra denominación.");
        for(Periodo existente:new PeriodoDAO().todos())
            if(existente.nombre()!=null && (existente.nombre().equalsIgnoreCase(siguiente) || (p.inicial() && existente.nombre().equalsIgnoreCase(viejo))))
                throw new IllegalArgumentException("Ya existe un periodo con esa denominación.");
        if(Files.exists(RutasPeriodo.carpeta(siguiente)))throw new IllegalArgumentException("Ya existe una carpeta con el nombre del nuevo periodo. Elija otro nombre.");
        if(p.inicial() && Files.exists(RutasPeriodo.carpeta(viejo)))throw new IllegalArgumentException("Ya existe una carpeta con el nombre del periodo terminado. Elija otro nombre.");
        if(Files.exists(DIARIO))throw new IllegalStateException("Hay un cierre pendiente de recuperación. Reinicie el sistema antes de continuar.");
        revisarArbol(RutasPeriodo.pdf(p.id()));
        revisarArbol(RutasPeriodo.base(p).resolve("Reportes_Excel"));
    }

    private static void revisarArbol(Path ruta) throws IOException {
        if(!Files.exists(ruta))return;
        if(!Files.isDirectory(ruta))throw new IOException("La ruta de reportes no es una carpeta: "+ruta);
        try(var caminos=Files.walk(ruta)) {
            if(caminos.anyMatch(Files::isSymbolicLink))throw new IOException("La carpeta de reportes contiene enlaces simbólicos. No se movió ningún archivo.");
        }
    }

    public static synchronized Periodo cerrar(int actual,String anterior,String nuevo) throws Exception {
        validar(actual,anterior,nuevo);
        Periodo p=new PeriodoDAO().activo();
        String viejo=p.inicial()?RutasPeriodo.validarNombre(anterior):p.nombre();
        String siguiente=RutasPeriodo.validarNombre(nuevo);
        Path oldDir=RutasPeriodo.carpeta(viejo), newDir=RutasPeriodo.carpeta(siguiente);
        Properties diario=new Properties();
        diario.setProperty("actual",Integer.toString(actual));diario.setProperty("anterior",viejo);
        diario.setProperty("nuevo",siguiente);diario.setProperty("inicial",Boolean.toString(p.inicial()));
        String archivo="Reporte_General_Cierre_"+UUID.randomUUID()+".xlsx";
        diario.setProperty("excel",archivo);
        Path temporal=Path.of(".cierre-"+UUID.randomUUID()+".xlsx");diario.setProperty("temporal",temporal.toString());
        boolean confirmado=false;
        try(Connection c=DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Adquirir el bloqueo SQLite antes de obtener la foto de cierre.
                try(PreparedStatement s=c.prepareStatement("UPDATE periodos SET activo=activo WHERE id=? AND activo=1")) {
                    s.setInt(1,actual);if(s.executeUpdate()!=1)throw new IllegalStateException("El periodo activo cambió.");
                }
                Path backup=BackupService.crear(Path.of("sistema_reportes.db"),Path.of("Backups"));
                diario.setProperty("backup",backup.toString());
                escribirDiario(diario);
                ExcelExportService.exportarReportePeriodo(temporal.toFile(),true,true,true,true,true,true,true,actual);
                try(var datos=Files.newInputStream(temporal);var in=new org.apache.poi.xssf.usermodel.XSSFWorkbook(datos)) {
                    if(in.getNumberOfSheets()!=7)throw new IOException("El reporte de cierre no contiene las siete hojas esperadas.");
                }
                if(p.inicial()) {
                    Files.createDirectory(oldDir);
                    for(String nombre:List.of("Reportes_PDF","Reportes_Excel")) {
                        Path origen=RutasPeriodo.raiz().resolve(nombre),destino=oldDir.resolve(nombre);
                        if(Files.exists(origen))Files.move(origen,destino);else Files.createDirectory(destino);
                    }
                } else {
                    Files.createDirectories(oldDir.resolve("Reportes_PDF"));Files.createDirectories(oldDir.resolve("Reportes_Excel"));
                }
                Files.move(temporal,oldDir.resolve(archivo));
                Files.createDirectory(newDir);Files.createDirectory(newDir.resolve("Reportes_PDF"));Files.createDirectory(newDir.resolve("Reportes_Excel"));
                try(PreparedStatement s=c.prepareStatement("UPDATE periodos SET nombre=?,activo=0,cerrado=? WHERE id=? AND activo=1")) {
                    s.setString(1,viejo);s.setString(2,LocalDateTime.now().toString());s.setInt(3,actual);
                    if(s.executeUpdate()!=1)throw new SQLException("No se pudo cerrar el periodo activo.");
                }
                try(PreparedStatement s=c.prepareStatement("INSERT INTO periodos(nombre,activo) VALUES(?,1)")){s.setString(1,siguiente);s.executeUpdate();}
                c.commit();confirmado=true;
            } catch(Exception e) {
                if(!confirmado)c.rollback();
                try { if(Files.exists(DIARIO))recuperar(); }catch(Exception recuperacion){e.addSuppressed(recuperacion);}
                throw e;
            }
        }
        // Si limpiar el journal falla, el siguiente inicio reconoce el commit y lo termina.
        try { Files.deleteIfExists(DIARIO); }catch(IOException e){System.err.println("Cierre completado; journal pendiente: "+e.getMessage());}
        return new PeriodoDAO().activo();
    }

    private static void escribirDiario(Properties p) throws IOException {
        Path temp=Files.createTempFile(RutasPeriodo.raiz(),".cierre-journal-",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temp)){p.store(out,"Cierre de periodo en curso");}
            try(FileChannel c=FileChannel.open(temp,StandardOpenOption.WRITE)){c.force(true);}
            Files.move(temp,DIARIO,StandardCopyOption.ATOMIC_MOVE);
        } finally { Files.deleteIfExists(temp); }
    }

    /** Revierte solo carpetas de un cierre que SQLite no confirmó; nunca restaura la base automáticamente. */
    public static synchronized void recuperar() throws Exception {
        if(!Files.exists(DIARIO))return;
        Properties p=new Properties();try(InputStream in=Files.newInputStream(DIARIO)){p.load(in);}
        int id=Integer.parseInt(p.getProperty("actual"));
        Periodo anterior=new PeriodoDAO().obtener(id);
        String nuevo=RutasPeriodo.validarNombre(p.getProperty("nuevo"));
        if(anterior.terminado() && new PeriodoDAO().todos().stream().anyMatch(x->nuevo.equals(x.nombre()))) {
            Files.delete(DIARIO);return;
        }
        if(anterior.terminado())throw new IOException("No se pudo determinar el estado del cierre. Conserve el journal y la copia de seguridad para diagnóstico.");
        Path viejo=RutasPeriodo.carpeta(p.getProperty("anterior"));
        Path nuevoDir=RutasPeriodo.carpeta(nuevo);
        String archivo=p.getProperty("excel");
        if(archivo==null || !archivo.matches("Reporte_General_Cierre_[a-f0-9-]+\\.xlsx"))throw new IOException("Journal de cierre no válido.");
        Path snapshot=viejo.resolve(archivo);
        if(Files.exists(snapshot)) {
            Path resguardo=Files.createDirectories(Path.of("Backups","Cierres_incompletos"));
            Files.move(snapshot,resguardo.resolve(archivo));
        }
        if(Boolean.parseBoolean(p.getProperty("inicial")) && Files.exists(viejo)) {
            for(String nombre:List.of("Reportes_PDF","Reportes_Excel")) {
                Path origen=viejo.resolve(nombre),destino=RutasPeriodo.raiz().resolve(nombre);
                if(Files.exists(origen)) {
                    if(Files.exists(destino))throw new IOException("Recuperación pendiente: existen ambas carpetas "+nombre+". No se sobrescribió ninguna.");
                    Files.move(origen,destino);
                }
            }
            Files.delete(viejo); // Solo borra un directorio vacío creado por este cierre.
        }
        if(Files.exists(nuevoDir)) {
            for(String nombre:List.of("Reportes_PDF","Reportes_Excel"))Files.deleteIfExists(nuevoDir.resolve(nombre));
            Files.delete(nuevoDir);
        }
        String temp=p.getProperty("temporal");
        if(temp!=null && temp.matches("\\.cierre-[a-f0-9-]+\\.xlsx"))Files.deleteIfExists(Path.of(temp));
        Files.delete(DIARIO);
    }
}
