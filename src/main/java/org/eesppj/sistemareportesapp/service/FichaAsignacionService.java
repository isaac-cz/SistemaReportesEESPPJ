package org.eesppj.sistemareportesapp.service;
import org.eesppj.sistemareportesapp.model.*;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Reporte nuevo y autónomo. No mueve bienes, no toca stock ni modifica plantillas anteriores. */
public final class FichaAsignacionService {
    public static final String DIRECCION="EESPPJ. UBICADO EN AV. INFANCIA No 303";
    public static final Path CARPETA=Path.of("Reportes_PDF","Ficha_Asignación");
    public record Usuario(String nombres,String dni,String correo,String local) { }
    private static volatile JasperReport plantilla;
    private static JasperReport plantilla() throws Exception {
        if(plantilla==null)synchronized(FichaAsignacionService.class){if(plantilla==null){
            try(InputStream in=FichaAsignacionService.class.getResourceAsStream("/ficha_asignacion.jrxml")) {
                if(in==null)throw new IOException("No se encontró ficha_asignacion.jrxml.");plantilla=JasperCompileManager.compileReport(in);
            }
        }}return plantilla;
    }
    public File generar(OficinaPatrimonial oficina,Usuario usuario,List<BienPatrimonial> bienes) throws Exception {
        if(oficina==null||usuario==null||bienes==null||bienes.isEmpty())throw new IllegalArgumentException("Seleccione una oficina y al menos un bien para la ficha.");
        if(bienes.stream().anyMatch(b->b.oficinaId()!=oficina.id()))throw new IllegalArgumentException("Todos los bienes deben pertenecer a la oficina seleccionada.");
        validarUsuario(usuario);
        Map<String,Object> parametros=new HashMap<>();parametros.put("NOMBRES",usuario.nombres());parametros.put("DNI",usuario.dni());parametros.put("CORREO",usuario.correo());parametros.put("LOCAL",usuario.local());parametros.put("OFICINA",oficina.nombre());parametros.put("DIRECCION",DIRECCION);
        parametros.put("FECHA",LocalDate.now(ZoneId.of("America/Lima")).format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        List<Map<String,?>> filas=new ArrayList<>();int n=0;
        for(BienPatrimonial b:bienes) {
            Map<String,Object> f=new HashMap<>();f.put("orden",++n);f.put("pagina",(n-1)/14);
            f.put("codigo",texto(b.codigo()));f.put("denominacion",texto(b.denominacion()));f.put("marca",texto(b.marca()));f.put("modelo",texto(b.modelo()));f.put("color",texto(b.color()));f.put("serie",texto(b.serie()));f.put("otros",texto(b.otros()));f.put("estado",texto(b.estado()));filas.add(f);
        }
        JasperPrint impresion=JasperFillManager.fillReport(plantilla(),parametros,new JRMapCollectionDataSource(filas));
        Path carpeta=RutasPeriodo.pdfActual().resolve("Ficha_Asignación");
        Files.createDirectories(carpeta);String nombreOficina=oficina.nombre().replaceAll("[^\\p{L}\\p{N}._-]","_");
        if(nombreOficina.length()>65)nombreOficina=nombreOficina.substring(0,65);
        String nombre="Ficha_Asignacion_"+nombreOficina+"_"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"))+"_"+UUID.randomUUID().toString().substring(0,8)+".pdf";
        Path destino=carpeta.resolve(nombre),temporal=Files.createTempFile(carpeta,"ficha-",".tmp");
        try {JasperExportManager.exportReportToPdfFile(impresion,temporal.toString());if(Files.size(temporal)==0)throw new IOException("El PDF generado está vacío.");Files.move(temporal,destino);return destino.toAbsolutePath().toFile();}
        finally{Files.deleteIfExists(temporal);}
    }
    public static void validarUsuario(Usuario usuario) {
        if (usuario == null) throw new IllegalArgumentException("Complete los datos del usuario.");
        org.eesppj.sistemareportesapp.util.ValidacionDatos.requerido(usuario.nombres(), "nombres y apellidos");
        org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(usuario.dni());
        org.eesppj.sistemareportesapp.util.ValidacionDatos.correo(usuario.correo());
        org.eesppj.sistemareportesapp.util.ValidacionDatos.requerido(usuario.local(), "el local o sede");
    }
    private static String texto(String valor){return valor==null?"":valor;}
}
