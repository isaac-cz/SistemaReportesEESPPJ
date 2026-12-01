package org.eesppj.sistemareportesapp.service;
import org.apache.poi.ss.usermodel.*;
import org.eesppj.sistemareportesapp.model.BienPatrimonial;
import org.eesppj.sistemareportesapp.dao.PatrimonioDAO.Importado;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Lee el Anexo 007 sin escribir el archivo de origen; respeta columnas reales y formato de códigos. */
public final class ImportadorPatrimonio {
    private ImportadorPatrimonio() { }
    public record Hoja(String nombre,String oficina,int registros) { @Override public String toString(){return nombre+" — "+oficina+" ("+registros+" bienes)";} }
    public static List<Hoja> hojas(File archivo) throws Exception {
        try(InputStream in=new FileInputStream(archivo);Workbook w=WorkbookFactory.create(in)) {
            List<Hoja> lista=new ArrayList<>();DataFormatter f=new DataFormatter(Locale.ROOT);FormulaEvaluator e=w.getCreationHelper().createFormulaEvaluator();
            for(int n=1;n<w.getNumberOfSheets();n++) {Sheet s=w.getSheetAt(n);String oficina=valorEncabezado(celda(s.getRow(7),2,f,e));if(oficina.isBlank())oficina=valorEncabezado(celda(s.getRow(8),2,f,e));
                lista.add(new Hoja(s.getSheetName(),oficina,leer(s,0,f,e).size()));}return lista;
        }
    }
    public static List<Importado> leer(File archivo,String hoja,int oficina) throws Exception {
        try(InputStream in=new FileInputStream(archivo);Workbook w=WorkbookFactory.create(in)) {
            Sheet s=w.getSheet(hoja);if(s==null||w.getSheetIndex(s)==0)throw new IOException("Seleccione una hoja de oficina, no la portada.");
            return leer(s,oficina,new DataFormatter(Locale.ROOT),w.getCreationHelper().createFormulaEvaluator());
        }
    }
    private static List<Importado> leer(Sheet s,int oficina,DataFormatter f,FormulaEvaluator e) throws Exception {
        List<Importado> lista=new ArrayList<>();
        for(int n=12;n<=s.getLastRowNum();n++) {Row r=s.getRow(n);if(r==null)continue;
            // También se conservan bienes con N° ausente o erróneo: el Anexo contiene dos casos.
            String orden=celda(r,1,f,e);
            if(celda(r,3,f,e).isBlank()&&!orden.matches("\\d+(?:[.,]0+)?"))continue;
            String[] v=new String[14];for(int k=0;k<14;k++)v[k]=celda(r,k+1,f,e);
            if(Arrays.stream(v).skip(1).allMatch(String::isBlank))continue;
            BienPatrimonial b=new BienPatrimonial(0,oficina,v[1],v[2],v[3],v[4],v[6],v[7],v[8],v[10],v[11],v[12],v[13],v[9]);
            // Longitudes explícitas evitan colisiones por delimitadores presentes en textos.
            StringBuilder identidad=new StringBuilder(s.getSheetName()).append(':').append(n+1);
            for(String texto:v)identidad.append(':').append(texto.length()).append(':').append(texto);
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(identidad.toString().getBytes(StandardCharsets.UTF_8)));
            lista.add(new Importado(b,hash));
        }return lista;
    }
    private static String celda(Row r,int c,DataFormatter f,FormulaEvaluator e) {
        if(r==null||r.getCell(c)==null)return "";
        Cell cell=r.getCell(c);String valor=f.formatCellValue(cell,e).strip();
        // Los códigos y series son identificadores; General no debe reducirlos a notación científica.
        if((c==2||c==8)&&cell.getCellStyle().getDataFormatString().equalsIgnoreCase("General")) {
            CellValue numero=cell.getCellType()==CellType.FORMULA?e.evaluate(cell):null;
            if(cell.getCellType()==CellType.NUMERIC)valor=java.math.BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            else if(numero!=null&&numero.getCellType()==CellType.NUMERIC)valor=java.math.BigDecimal.valueOf(numero.getNumberValue()).stripTrailingZeros().toPlainString();
        }
        return valor;
    }
    private static String valorEncabezado(String texto){int separador=texto.indexOf(':');return (separador<0?texto:texto.substring(separador+1)).strip();}
}
