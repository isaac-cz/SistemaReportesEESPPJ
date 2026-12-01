package org.eesppj.sistemareportesapp.service;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.eesppj.sistemareportesapp.dao.EncargosDAO;
import org.eesppj.sistemareportesapp.model.*;
import java.io.*;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Exportadores nuevos. Obtienen una lectura consistente de la BD al generar cada archivo. */
public final class EncargosReportes {
    private final EncargosDAO dao;
    public static final String TITULO_RENDICION="RENDICIÓN DE CUENTA DEL ENCARGO INTERNO OTORGADO";
    public static final String FORMATO_RENDICION="FORMATO No 1 RENDICIÓN DE CUENTAS POR ENCARGO INTERNOS";
    private static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_LARGA=DateTimeFormatter.ofPattern("d 'DE' MMMM 'DEL' yyyy",Locale.forLanguageTag("es-PE"));
    public EncargosReportes(EncargosDAO dao){this.dao=dao;}
    /** Almacén privado y escribible aunque el ejecutable esté en Program Files. */
    private static Path almacen() {
        String configurado=System.getProperty("encargos.reportes.dir");
        if(configurado!=null && !configurado.isBlank())return Path.of(configurado).toAbsolutePath().normalize();
        // Carpeta propia: el cierre de periodos del sistema original no mueve estos anexos.
        return Path.of("Finanzas").toAbsolutePath().normalize();
    }
    public static Path carpetaPDF() { return almacen().resolve(Path.of("Reportes_PDF","Encargos_Internos")); }
    public static Path carpetaExcel() { return almacen().resolve(Path.of("Reportes_Excel","Encargos_Internos")); }
    /** Guarda en la misma estructura de carpetas que Caja Chica, sin selector de destino. */
    public Path guardarAutomatico(long id,boolean dj,boolean excel) throws Exception {
        Path carpeta=excel?carpetaExcel():carpetaPDF();Files.createDirectories(carpeta);
        String nombre="EI_"+String.format(Locale.ROOT,"%06d",id)+"_"+(excel?(dj?"Declaracion_Jurada":"Rendicion"):"Rendicion_Completa")+"_"+
                java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        String extension=excel?".xlsx":".pdf";
        Path archivo;int numero=0;
        while(true) {
            archivo=carpeta.resolve(nombre+(numero==0?"":"_"+numero)+extension);
            try { Files.createFile(archivo);break; }
            catch(FileAlreadyExistsException e) { numero++; }
        }
        try { exportar(id,dj,excel,archivo);return archivo; }
        catch(Exception e) { try{Files.deleteIfExists(archivo);}catch(IOException limpieza){e.addSuppressed(limpieza);}throw e; }
    }
    public record ArchivoReporte(Path ruta,long bytes,java.time.Instant fecha) {
        @Override public String toString() { return ruta.getFileName().toString(); }
    }
    public static List<ArchivoReporte> historial(boolean excel) throws IOException {
        Set<Path> carpetas=new LinkedHashSet<>();
        carpetas.add(excel?carpetaExcel():carpetaPDF());
        // Conserva la consulta de archivos generados por versiones anteriores.
        carpetas.add(Path.of(excel?"Reportes_Excel":"Reportes_PDF","Encargos_Internos").toAbsolutePath().normalize());
        List<ArchivoReporte> archivos=new ArrayList<>();
        for(Path carpeta:carpetas) {
            if(!Files.isDirectory(carpeta))continue;
            try(var entradas=Files.list(carpeta)) {
            for(Path p:entradas.toList()) {
                String n=p.getFileName().toString().toLowerCase(Locale.ROOT);
                if(!Files.isRegularFile(p) || !(excel?(n.endsWith(".xlsx")||n.endsWith(".xls")):n.endsWith(".pdf")))continue;
                try {
                    var atributos=Files.readAttributes(p,java.nio.file.attribute.BasicFileAttributes.class);
                    if(atributos.size()>0)archivos.add(new ArchivoReporte(p.toAbsolutePath().normalize(),atributos.size(),atributos.lastModifiedTime().toInstant()));
                }catch(NoSuchFileException desaparecido){ /* Eliminado externamente durante la lectura. */ }
            }
        }
        }
        archivos.sort(Comparator.comparing(ArchivoReporte::fecha).reversed().thenComparing(a->a.ruta().getFileName().toString()));
        return List.copyOf(archivos);
    }
    public static String parrafoLegal(EncargoInterno e) {
        // Texto del Anexo 2 del Word; únicamente se sustituyen nombre, DNI y cargo.
        return "Yo, "+e.responsable()+"  identificado con  DNI N° "+e.dni()+", trabajador administrativo con cargo "+e.cargo()+" que presta servicios en la ESCUELA DE EDUCACION SUPERIOR PEDAGOGICA PÚBLICA JULIACA, en virtud del artículo 71 de la directiva de tesorería N° 001-2007-EF/77.15, aprobada por resolución directoral N° 002-2007-EF-77.15, declaro bajo juramento haber efectuado gastos que detallo a continuación, de los cuales no ha sido posible obtener comprobantes de pago autorizados por la SUNAT  del monto total.";
    }
    public void exportar(long id,boolean dj,boolean excel,Path destino) throws Exception {
        EncargoRendicion r=dao.rendicion(id);
        Path archivo=destino.toAbsolutePath().normalize();Files.createDirectories(archivo.getParent());
        Path temporal=Files.createTempFile(archivo.getParent(),".encargo-",".tmp");
        try {
            try(OutputStream out=new BufferedOutputStream(new FileOutputStream(temporal.toFile()))) {
                if(excel)excel(List.of(r),out);
                else {
                    JRPdfExporter exportador=new JRPdfExporter();
                    exportador.setExporterInput(SimpleExporterInput.getInstance(pdfCompleto(r)));
                    exportador.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
                    exportador.exportReport();
                }
            }
            try{Files.move(temporal,archivo,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temporal,archivo,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temporal);}
    }
    /** Un solo expediente: Anexo 1 y, únicamente si hay gastos DJ, Anexo 2. */
    public List<JasperPrint> pdfCompleto(EncargoRendicion r) throws Exception {
        List<JasperPrint> anexos=new ArrayList<>();
        anexos.add(pdf(r,false));
        if(r.gastos().stream().anyMatch(g->g.tipo()==EncargoGasto.Tipo.DJ))anexos.add(pdf(r,true));
        return List.copyOf(anexos);
    }
    public JasperPrint pdf(EncargoRendicion r,boolean dj) throws Exception {
        String recurso="/encargos/"+(dj?"declaracion_jurada":"rendicion")+".jrxml";
        try(InputStream in=recurso(recurso)) {
            var design=JRXmlLoader.load(in);
            Map<String,Object> p=parametros(r);List<Map<String,?>> filas=new ArrayList<>();int item=0;
            for(EncargoGasto g:r.gastos())if((g.tipo()==EncargoGasto.Tipo.DJ)==dj){
                Map<String,Object> f=new HashMap<>();f.put("ITEM",Integer.toString(++item));f.put("COMPROBANTE",g.documentoCompleto());f.put("FECHA",FECHA.format(g.fecha()));f.put("PROVEEDOR",g.proveedor());f.put("CONCEPTO",g.descripcion());f.put("MONTO",(dj?"S/ ":"")+EncargoImportes.numero(g.importe()));f.put("OBSERVACIONES",g.observaciones());filas.add(f);
            }
            return JasperFillManager.fillReport(JasperCompileManager.compileReport(design),p,new JRMapCollectionDataSource(filas));
        }
    }
    private static InputStream recurso(String nombre)throws IOException{InputStream in=EncargosReportes.class.getResourceAsStream(nombre);if(in==null)throw new IOException("Falta el recurso "+nombre);return in;}
    private Map<String,Object> parametros(EncargoRendicion r)throws IOException {
        EncargoInterno e=r.encargo();Map<String,Object> p=new HashMap<>();
        p.put("RESPONSABLE",e.responsable());p.put("DNI",e.dni());p.put("ACTIVIDAD",e.actividad());p.put("FECHA_ACTIVIDAD",FECHA_LARGA.format(e.fechaActividad()).toUpperCase(Locale.ROOT));
        p.put("DIA",String.format(Locale.ROOT,"%02d",e.fechaRendicion().getDayOfMonth()));p.put("MES",String.format(Locale.ROOT,"%02d",e.fechaRendicion().getMonthValue()));p.put("ANIO",Integer.toString(e.fechaRendicion().getYear()));
        p.put("GASTO",EncargoImportes.numero(r.totalGasto()));p.put("RECIBIDO",EncargoImportes.numero(e.recibido()));p.put("SALDO",EncargoImportes.numero(r.saldo()));p.put("COMPROBANTES",EncargoImportes.numero(r.totalGasto()-r.totalDJ()));
        p.put("TOTAL_DJ",EncargoImportes.numero(r.totalDJ()));p.put("LETRAS",EncargoImportes.letras(r.totalDJ()));p.put("LEGAL",parrafoLegal(e));
        try(InputStream in=recurso("/encargos/logo-anexos.png")){p.put("LOGO",javax.imageio.ImageIO.read(in));}return p;
    }
    /** Un archivo .xlsx: una hoja por encargo, con ambos tipos de gasto y sin imágenes. */
    public Path guardarExcelCompleto() throws Exception {
        List<EncargoRendicion> datos=dao.rendiciones();
        if(datos.isEmpty())throw new IllegalArgumentException("No hay encargos internos para exportar.");
        Path carpeta=carpetaExcel();Files.createDirectories(carpeta);
        String base="Encargos_Internos_"+java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        Path archivo;int numero=0;
        while(true){archivo=carpeta.resolve(base+(numero==0?"":"_"+numero)+".xlsx");try{Files.createFile(archivo);break;}catch(FileAlreadyExistsException e){numero++;}}
        Path temporal=null;
        try {
            temporal=Files.createTempFile(carpeta,".encargos-",".tmp");
            try(OutputStream out=new BufferedOutputStream(new FileOutputStream(temporal.toFile()))){excel(datos,out);}
            try{Files.move(temporal,archivo,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temporal,archivo,StandardCopyOption.REPLACE_EXISTING);}
            return archivo;
        }catch(Exception e){try{Files.deleteIfExists(archivo);}catch(IOException limpieza){e.addSuppressed(limpieza);}throw e;}
        finally{if(temporal!=null)Files.deleteIfExists(temporal);}
    }
    private void excel(List<EncargoRendicion> encargos,OutputStream out) throws IOException {
        try(XSSFWorkbook wb=new XSSFWorkbook()) {
            CellStyle normal=estilo(wb,false,false,false),titulo=estilo(wb,true,false,false);
            CellStyle borde=estilo(wb,false,true,false),cabecera=estilo(wb,true,true,false),moneda=estilo(wb,false,true,true),total=estilo(wb,true,true,true);
            CellStyle fecha=estilo(wb,false,true,false);fecha.setDataFormat(wb.createDataFormat().getFormat("dd/mm/yyyy"));
            int[] anchos={7,22,25,22,14,32,28,45,45,16};
            List<String> columnas=List.of("ITEM","TIPO DE REGISTRO","COMPROBANTE / NATURALEZA","NÚMERO DE COMPROBANTE","FECHA","NOMBRE PROVEEDOR","TIPO DE GASTO","DESCRIPCIÓN / CONCEPTO","OBSERVACIONES","IMPORTE S/");
            for(EncargoRendicion r:encargos) {
                EncargoInterno e=r.encargo();Sheet hoja=wb.createSheet("EI-"+String.format(Locale.ROOT,"%06d",e.id()));
                for(int i=0;i<anchos.length;i++)hoja.setColumnWidth(i,anchos[i]*256);
                hoja.setDisplayGridlines(false);hoja.setPrintGridlines(false);hoja.setFitToPage(true);
                PrintSetup ps=hoja.getPrintSetup();ps.setPaperSize(PrintSetup.A4_PAPERSIZE);ps.setLandscape(true);ps.setFitWidth((short)1);ps.setFitHeight((short)0);
                fusion(hoja,0,0,9,"ENCARGO INTERNO EI-"+String.format(Locale.ROOT,"%06d",e.id())+" · "+e.actividad(),titulo,32);
                fusion(hoja,1,0,9,"RESPONSABLE: "+e.responsable()+" · DNI: "+e.dni()+" · CARGO: "+e.cargo(),normal,26);
                fusion(hoja,2,0,9,"ACTIVIDAD: "+FECHA.format(e.fechaActividad())+" · RENDICIÓN: "+FECHA.format(e.fechaRendicion())+" · ESTADO: "+e.estado()+(e.documento().isBlank()?"":" · DOCUMENTO: "+e.documento()),normal,26);
                for(int i=0;i<columnas.size();i++)celda(hoja,4,i,columnas.get(i),cabecera);
                hoja.getRow(4).setHeightInPoints(32);int fila=5,item=0;
                for(EncargoGasto g:r.gastos()) {
                    boolean dj=g.tipo()==EncargoGasto.Tipo.DJ;
                    celda(hoja,fila,0,++item,borde);celda(hoja,fila,1,g.tipo().toString(),borde);
                    celda(hoja,fila,2,dj?"":g.comprobante()+" "+g.naturaleza(),borde);
                    celda(hoja,fila,3,g.numero(),borde);celda(hoja,fila,4,java.sql.Date.valueOf(g.fecha()),fecha);
                    celda(hoja,fila,5,g.proveedor(),borde);celda(hoja,fila,6,g.tipoGasto(),borde);celda(hoja,fila,7,g.descripcion(),borde);
                    celda(hoja,fila,8,g.observaciones(),borde);celda(hoja,fila,9,g.importe()/100.0,moneda);
                    int lineas=Math.max(lineas(g.tipoGasto(),28),Math.max(lineas(g.descripcion(),45),lineas(g.observaciones(),45)));
                    hoja.getRow(fila++).setHeightInPoints(Math.min(409,Math.max(30,lineas*14+8)));
                }
                int ultimaFilaDatos=fila-1;
                for(var t:List.of(new Object[]{"TOTAL GASTO",r.totalGasto()},new Object[]{"TOTAL RECIBIDO",e.recibido()},new Object[]{"SALDO",r.saldo()},new Object[]{"TOTAL DECLARACIONES JURADAS",r.totalDJ()})) {
                    fusion(hoja,fila,0,8,(String)t[0],cabecera,24);celda(hoja,fila++,9,((Long)t[1])/100.0,total);
                }
                hoja.createFreezePane(0,5);hoja.setRepeatingRows(new CellRangeAddress(4,4,-1,-1));
                if(ultimaFilaDatos>=5)hoja.setAutoFilter(new CellRangeAddress(4,ultimaFilaDatos,0,9));
                wb.setPrintArea(wb.getSheetIndex(hoja),0,9,0,fila-1);
            }
            wb.write(out);
        }
    }
    private static int lineas(String t,int ancho){return Arrays.stream(t.split("\\R",-1)).mapToInt(l->Math.max(1,(l.length()+ancho-1)/ancho)).sum();}
    private static CellStyle estilo(Workbook w,boolean negrita,boolean borde,boolean moneda){
        CellStyle s=w.createCellStyle();Font f=w.createFont();f.setFontName("Calibri");f.setFontHeightInPoints((short)11);f.setBold(negrita);s.setFont(f);s.setWrapText(true);s.setVerticalAlignment(VerticalAlignment.CENTER);
        if(borde){s.setBorderBottom(BorderStyle.THIN);s.setBorderTop(BorderStyle.THIN);s.setBorderLeft(BorderStyle.THIN);s.setBorderRight(BorderStyle.THIN);}
        if(moneda){s.setDataFormat(w.createDataFormat().getFormat("0.00"));s.setAlignment(HorizontalAlignment.RIGHT);}return s;
    }
    private static void celda(Sheet s,int fila,int columna,Object valor,CellStyle estilo){Row r=s.getRow(fila);if(r==null)r=s.createRow(fila);Cell c=r.createCell(columna);if(valor instanceof java.util.Date fecha)c.setCellValue(fecha);else if(valor instanceof Number n)c.setCellValue(n.doubleValue());else c.setCellValue(valor.toString());c.setCellStyle(estilo);}
    private static void fusion(Sheet s,int fila,int inicio,int fin,String valor,CellStyle estilo,float alto){for(int i=inicio;i<=fin;i++)celda(s,fila,i,i==inicio?valor:"",estilo);if(fin>inicio)s.addMergedRegion(new CellRangeAddress(fila,fila,inicio,fin));s.getRow(fila).setHeightInPoints(alto);}
}
