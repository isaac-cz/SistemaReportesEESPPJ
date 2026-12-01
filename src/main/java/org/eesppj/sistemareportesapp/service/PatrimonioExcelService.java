package org.eesppj.sistemareportesapp.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.eesppj.sistemareportesapp.dao.PatrimonioDAO;
import org.eesppj.sistemareportesapp.model.BienPatrimonial;
import org.eesppj.sistemareportesapp.model.OficinaPatrimonial;

import java.io.File;
import java.io.FileOutputStream;
import java.util.*;

/** Una hoja por oficina elegida; las once columnas visibles, con el estilo institucional existente. */
public final class PatrimonioExcelService {
    private PatrimonioExcelService() { }

    public static void exportar(File destino, List<OficinaPatrimonial> oficinas) throws Exception {
        if (oficinas == null || oficinas.isEmpty())
            throw new IllegalArgumentException("Seleccione al menos una oficina para generar el reporte Excel.");
        PatrimonioDAO dao = new PatrimonioDAO();
        Set<Integer> existentes = new HashSet<>();
        for (OficinaPatrimonial oficina : dao.oficinas()) existentes.add(oficina.id());
        try (XSSFWorkbook libro = new XSSFWorkbook()) {
            Map<String, CellStyle> estilos = ExcelExportService.crearEstilos(libro);
            Set<Integer> exportadas = new HashSet<>();
            Set<String> nombres = new HashSet<>();
            for (OficinaPatrimonial oficina : oficinas) {
                if (oficina == null || !existentes.contains(oficina.id()))
                    throw new IllegalArgumentException("Una oficina seleccionada ya no existe. Actualice la lista.");
                if (!exportadas.add(oficina.id())) continue;
                Sheet hoja = libro.createSheet(nombreHoja(oficina.nombre(), nombres));
                int columnas = BienPatrimonial.TITULOS.size();
                Row titulo = hoja.createRow(0);
                titulo.setHeightInPoints(28);
                for (int i = 0; i < columnas; i++) {
                    Cell celda = titulo.createCell(i);
                    celda.setCellStyle(estilos.get("HeaderMain"));
                    hoja.setColumnWidth(i, (i == 1 || i == 9 ? 260 : 170) * 36);
                }
                titulo.getCell(0).setCellValue("INVENTARIO DE BIENES PATRIMONIALES - " + oficina.nombre());
                hoja.addMergedRegion(new CellRangeAddress(0, 0, 0, columnas - 1));
                Row encabezado = hoja.createRow(2);
                encabezado.setHeightInPoints(22);
                for (int i = 0; i < columnas; i++) {
                    Cell celda = encabezado.createCell(i);
                    celda.setCellValue(BienPatrimonial.TITULOS.get(i));
                    celda.setCellStyle(estilos.get("TableHeader"));
                }
                int fila = 3;
                for (BienPatrimonial bien : dao.bienes(oficina.id())) {
                    Row registro = hoja.createRow(fila++);
                    for (int i = 0; i < columnas; i++) {
                        Cell celda = registro.createCell(i);
                        // Todos son datos textuales: conservar códigos, ceros, series y anotaciones.
                        celda.setCellValue(bien.texto(i));
                        celda.setCellStyle(estilos.get("RowText"));
                    }
                }
            }
            try (FileOutputStream salida = new FileOutputStream(destino)) { libro.write(salida); }
        }
    }

    private static String nombreHoja(String original, Set<String> usados) {
        String base = WorkbookUtil.createSafeSheetName(original);
        if (base.isBlank()) base = "Oficina";
        String nombre = base;
        for (int n = 2; !usados.add(nombre.toLowerCase(Locale.ROOT)); n++) {
            String sufijo = " (" + n + ")";
            nombre = base.substring(0, Math.min(base.length(), 31 - sufijo.length())) + sufijo;
        }
        return nombre;
    }
}
