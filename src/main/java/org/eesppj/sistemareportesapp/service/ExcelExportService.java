package org.eesppj.sistemareportesapp.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.eesppj.sistemareportesapp.db.DatabaseManager;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ExcelExportService {

    public static void exportarReporteCompleto(File destino, boolean incServicio, boolean incCompra,
                                               boolean incPecosa, boolean incInventario,
                                               boolean incPersonal, boolean incProveedores) throws Exception {
        exportarReporteCompleto(destino,incServicio,incCompra,incPecosa,incInventario,incPersonal,incProveedores,false);
    }

    public static void exportarReporteCompleto(File destino, boolean incServicio, boolean incCompra,
                                               boolean incPecosa, boolean incInventario,
                                               boolean incPersonal, boolean incProveedores, boolean incBanda) throws Exception {

        exportarReportePeriodo(destino, incServicio, incCompra, incPecosa, incInventario, incPersonal, incProveedores, incBanda,
                new org.eesppj.sistemareportesapp.dao.PeriodoDAO().activo().id());
    }

    public static void exportarReportePeriodo(File destino, boolean incServicio, boolean incCompra,
                                              boolean incPecosa, boolean incInventario, boolean incPersonal, boolean incProveedores, boolean incBanda, int periodo) throws Exception {
        exportarReportePeriodos(destino, incServicio, incCompra, incPecosa, incInventario, incPersonal, incProveedores, incBanda,
                periodo, periodo, periodo);
    }

    /** Cada hoja documental puede utilizar un periodo independiente; los catálogos son compartidos. */
    public static void exportarReportePeriodos(File destino, boolean incServicio, boolean incCompra,
                                               boolean incPecosa, boolean incInventario, boolean incPersonal, boolean incProveedores, boolean incBanda,
                                               int periodoServicio, int periodoCompra, int periodoPecosa) throws Exception {
        var periodos = new org.eesppj.sistemareportesapp.dao.PeriodoDAO();
        if (incServicio) periodos.obtener(periodoServicio);
        if (incCompra) periodos.obtener(periodoCompra);
        if (incPecosa) periodos.obtener(periodoPecosa);
        if (!(incServicio || incCompra || incPecosa || incInventario || incPersonal || incProveedores || incBanda)) {
            throw new IllegalArgumentException("No se seleccionó ninguna opción. Seleccione al menos un módulo para generar el reporte Excel.");
        }

        List<String> hojasConError = new ArrayList<>();

        // 1. Crear el Libro de Trabajo XLSX real (Apache POI)
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             Connection conn = DatabaseManager.getConnection()) {

            // 2. Crear todos los estilos (Colores, Bordes, Fuentes, Moneda)
            Map<String, CellStyle> estilos = crearEstilos(workbook);

            // 3. Generar las Hojas
            if (incInventario) {
                exportarHojaDinamica(workbook, conn, "SELECT * FROM inventario_articulos", "Inventario de Artículos", "REPORTE CONSOLIDADO DE INVENTARIO Y STOCKS", estilos, hojasConError);
            }
            if (incBanda) {
                exportarHojaDinamica(workbook, conn,
                        "SELECT id, cantidad, detalle, observaciones FROM inventario_banda_sinfonica ORDER BY id",
                        "Inventario de Banda Sinfónica", "REPORTE CONSOLIDADO DE INVENTARIO - BANDA SINFÓNICA",
                        estilos, hojasConError, Set.of("cantidad", "detalle", "observaciones"));
            }

            if (incServicio) {
                String sqlServicio = "SELECT os.numero AS ID, p.ruc AS RUC_PROVEEDOR, p.senores AS NOMBRES_PROVEEDOR, " +
                        "(SELECT GROUP_CONCAT(descripcion, ' | ') FROM detalles_orden_servicio WHERE orden_id = os.id) AS DESCRIPCION_SERVICIO, " +
                        "os.referencia AS REFERENCIA, os.fecha AS FECHA_ORDEN, os.tipo_comprobante AS TIPO_COMPROBANTE, " +
                        "os.aplica_retencion AS APLICA_RETENCION, os.numero_comprobante AS NUMERO_COMPROBANTE, " +
                        "os.tipo_emision AS TIPO_EMISION, os.fecha_emision AS FECHA_EMISION, os.ppd AS PPD, " +
                        "(SELECT GROUP_CONCAT(total, ' | ') FROM detalles_orden_servicio WHERE orden_id = os.id) AS TOTAL_POR_SERVICIO, os.sub_total AS SUB_TOTAL, " +
                        "os.impuesto AS IMPUESTO, os.total AS TOTAL, " +
                        "(SELECT GROUP_CONCAT(clasificador, '; ') FROM (SELECT clasificador FROM clasificadores_orden_servicio " +
                        "WHERE orden_id = os.id ORDER BY fila)) AS CLASIFICADOR_DE_GASTO " +
                        "FROM ordenes_servicio os " +
                        "LEFT JOIN proveedores_compra p ON os.proveedor_id = p.id WHERE os.periodo_id="+periodoServicio;
                exportarHojaConMerge(workbook, conn, sqlServicio, "Órdenes de Servicio", "REPORTE HISTÓRICO DE ÓRDENES DE SERVICIO", estilos, hojasConError);
            }

            if (incCompra) {
                String sqlCompra = "SELECT oc.numero AS ID, p.ruc AS RUC_PROVEEDOR, p.senores AS NOMBRES_PROVEEDOR, " +
                        "(SELECT GROUP_CONCAT(ia.descripcion, ' | ') FROM detalles_orden_compra doc JOIN inventario_articulos ia ON doc.articulo_id = ia.id WHERE doc.orden_id = oc.id) AS ARTICULOS_COMPRADOS, " +
                        "oc.concepto AS CONCEPTO, oc.fecha AS FECHA_ORDEN, oc.tipo_comprobante AS TIPO_COMPROBANTE, " +
                        "oc.numero_comprobante AS NUMERO_COMPROBANTE, oc.tipo_emision AS TIPO_EMISION, oc.fecha_emision AS FECHA_EMISION, " +
                        "(SELECT GROUP_CONCAT(doc.total, ' | ') FROM detalles_orden_compra doc WHERE doc.orden_id = oc.id) AS TOTAL_POR_ARTICULO, oc.sub_total AS SUB_TOTAL, " +
                        "oc.igv AS IGV, oc.total AS TOTAL, " +
                        "(SELECT GROUP_CONCAT(clasificador, '; ') FROM (SELECT clasificador FROM clasificadores_orden_compra " +
                        "WHERE orden_id = oc.id ORDER BY fila)) AS CLASIFICADOR_DE_GASTO " +
                        "FROM ordenes_compra oc " +
                        "LEFT JOIN proveedores_compra p ON oc.proveedor_id = p.id WHERE oc.periodo_id="+periodoCompra;
                exportarHojaConMerge(workbook, conn, sqlCompra, "Órdenes de Compra", "REPORTE HISTÓRICO DE ÓRDENES DE COMPRA", estilos, hojasConError);
            }

            if (incPecosa) {
                String sqlPecosa = "SELECT r.numero AS ID, r.entregar_a AS ENTREGAR_A, r.centro_costo AS CARGO, r.destino AS DESTINO, r.justificacion AS JUSTIFICACION, " +
                        "(SELECT GROUP_CONCAT(ia.descripcion, ' | ') FROM detalles_reporte dr JOIN inventario_articulos ia ON dr.articulo_id = ia.id WHERE dr.reporte_id = r.id) AS DESCRIPCION_ARTICULO, " +
                        "(SELECT GROUP_CONCAT(dr.cant_solicitada, ' | ') FROM detalles_reporte dr WHERE dr.reporte_id = r.id) AS CANTIDAD_SOLICITADA, " +
                        "(SELECT GROUP_CONCAT(ia.unidad_medida, ' | ') FROM detalles_reporte dr JOIN inventario_articulos ia ON dr.articulo_id = ia.id WHERE dr.reporte_id = r.id) AS UNIDAD_MEDIDA, " +
                        "(SELECT GROUP_CONCAT(COALESCE(ia.marca, '-'), ' | ') FROM detalles_reporte dr JOIN inventario_articulos ia ON dr.articulo_id = ia.id WHERE dr.reporte_id = r.id) AS MARCA, " +
                        "(SELECT GROUP_CONCAT(dr.precio, ' | ') FROM detalles_reporte dr WHERE dr.reporte_id = r.id) AS PRECIO_UNITARIO, " +
                        "(SELECT GROUP_CONCAT(dr.total, ' | ') FROM detalles_reporte dr WHERE dr.reporte_id = r.id) AS TOTAL, " +
                        "r.fecha AS FECHA " +
                        "FROM reportes r WHERE r.periodo_id="+periodoPecosa;
                exportarHojaConMerge(workbook, conn, sqlPecosa, "Comprobantes de Salida", "REPORTE DE PEDIDOS - COMPROBANTES DE SALIDA (PECOSA)", estilos, hojasConError);
            }

            if (incPersonal) exportarHojaDinamica(workbook, conn, "SELECT * FROM personal", "Personal", "DIRECTORIO DE PERSONAL INSTITUCIONAL", estilos, hojasConError);
            if (incProveedores) exportarHojaDinamica(workbook, conn, "SELECT * FROM proveedores_compra", "Proveedores", "DIRECTORIO DE PROVEEDORES DE COMPRA Y SERVICIO", estilos, hojasConError);

            // 4. Guardar físicamente el archivo XLSX
            try (FileOutputStream fos = new FileOutputStream(destino)) {
                workbook.write(fos);
            }

            if (!hojasConError.isEmpty()) {
                throw new Exception("El Excel se generó, pero fallaron: " + String.join(", ", hojasConError));
            }
        }
    }

    // ==================== LÓGICA DE EXPORTACIÓN ====================

    private static void exportarHojaConMerge(XSSFWorkbook wb, Connection conn, String consultaSQL, String tituloHoja, String tituloEncabezado, Map<String, CellStyle> estilos, List<String> hojasConError) {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(consultaSQL)) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();
            if (columnCount == 0) return;

            Sheet sheet = wb.createSheet(tituloHoja);

            // Configurar anchos de columna (POI usa 1/256 de carácter, multiplicamos x 36 aprox. para emular pixeles)
            for (int i = 1; i <= columnCount; i++) {
                String colName = meta.getColumnName(i).toLowerCase();
                int widthPix = 110;
                if (colName.equals("clasificador_de_gasto")) widthPix = 240;
                else if (colName.contains("descripcion") || colName.contains("articulo") || colName.contains("justificacion")) widthPix = 300;
                else if (colName.contains("concepto") || colName.contains("referencia") || colName.contains("entregar") || colName.contains("centro") || colName.contains("destino") || colName.contains("nombres")) widthPix = 200;
                else if (colName.contains("cant") || colName.contains("unidad") || colName.contains("medida")) widthPix = 140;
                else if (colName.equals("id")) widthPix = 60;
                sheet.setColumnWidth(i - 1, widthPix * 36);
            }

            // Fila de Título Principal
            Row rowTitle = sheet.createRow(0);
            rowTitle.setHeightInPoints(28);
            Cell titleCell = rowTitle.createCell(0);
            titleCell.setCellValue(tituloEncabezado);
            titleCell.setCellStyle(estilos.get("HeaderMain"));
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columnCount - 1));
            // Rellenar las demás celdas ocultas con el estilo para que el borde se vea bien
            for (int i = 1; i < columnCount; i++) rowTitle.createCell(i).setCellStyle(estilos.get("HeaderMain"));

            // Fila de Cabeceras
            Row rowHeader = sheet.createRow(2);
            rowHeader.setHeightInPoints(22);
            for (int i = 1; i <= columnCount; i++) {
                Cell c = rowHeader.createCell(i - 1);
                c.setCellValue(meta.getColumnName(i).toUpperCase().replace("_", " "));
                c.setCellStyle(estilos.get("TableHeader"));
            }

            int rowIndex = 3;

            // Filas de Datos
            while (rs.next()) {
                int filasExtra = 0;
                List<String[]> desgloses = new ArrayList<>();
                desgloses.add(null); // Índice 0 vacío para alinear con SQL (que empieza en 1)

                // Analizar cuántas filas extra genera el " | "
                for (int i = 1; i <= columnCount; i++) {
                    String val = rs.getString(i);
                    if (val != null && val.contains("|")) {
                        String[] partes = val.split("\\|");
                        desgloses.add(partes);
                        if (partes.length - 1 > filasExtra) filasExtra = partes.length - 1;
                    } else {
                        desgloses.add(null);
                    }
                }

                int startRow = rowIndex;
                List<Row> blockRows = new ArrayList<>();
                for (int j = 0; j <= filasExtra; j++) {
                    blockRows.add(sheet.createRow(rowIndex++));
                }

                // Rellenar las celdas
                for (int i = 1; i <= columnCount; i++) {
                    String colName = meta.getColumnName(i).toUpperCase();
                    int cellIndex = i - 1;
                    boolean isCurrency = colName.contains("IGV") || colName.contains("IMPUESTO") || colName.contains("TOTAL") || colName.contains("PRECIO") || colName.contains("SUB");
                    boolean isNumber = colName.contains("CANT");

                    String[] partes = desgloses.get(i);

                    if (partes != null) {
                        // Desglosar artículos uno por fila
                        for (int j = 0; j <= filasExtra; j++) {
                            Cell c = blockRows.get(j).createCell(cellIndex);
                            String val = (j < partes.length) ? partes[j].trim() : "-";
                            aplicarValorYEstilo(c, val, isCurrency, isNumber, false, estilos);
                        }
                    } else {
                        // Es un dato único (Ej: ID, Proveedor), se escribe en la primera fila y se combina (Merge) hacia abajo
                        String val = rs.getString(i) != null ? rs.getString(i) : "-";
                        Cell cTop = blockRows.get(0).createCell(cellIndex);
                        aplicarValorYEstilo(cTop, val, isCurrency, isNumber, true, estilos);

                        for (int j = 1; j <= filasExtra; j++) {
                            Cell cEmpty = blockRows.get(j).createCell(cellIndex);
                            aplicarValorYEstilo(cEmpty, "", isCurrency, isNumber, true, estilos); // Celdas vacías para mantener bordes
                        }

                        if (filasExtra > 0) {
                            sheet.addMergedRegion(new CellRangeAddress(startRow, startRow + filasExtra, cellIndex, cellIndex));
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            hojasConError.add(tituloHoja + " (" + e.getMessage() + ")");
        }
    }

    private static void exportarHojaDinamica(XSSFWorkbook wb, Connection conn, String consultaSQL, String tituloHoja, String tituloEncabezado, Map<String, CellStyle> estilos, List<String> hojasConError) {
        exportarHojaDinamica(wb,conn,consultaSQL,tituloHoja,tituloEncabezado,estilos,hojasConError,Set.of());
    }

    private static void exportarHojaDinamica(XSSFWorkbook wb, Connection conn, String consultaSQL, String tituloHoja, String tituloEncabezado, Map<String, CellStyle> estilos, List<String> hojasConError, Set<String> columnasTexto) {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(consultaSQL)) {
            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();
            if (columnCount == 0) return;

            Sheet sheet = wb.createSheet(tituloHoja);

            for (int i = 1; i <= columnCount; i++) {
                String col = meta.getColumnName(i).toLowerCase();
                int widthPix = 130;
                if (col.contains("descripcion") || col.contains("concepto") || col.contains("justificacion") || col.contains("direccion") || col.contains("nombres")) widthPix = 260;
                else if (col.contains("id") || col.contains("stock") || col.contains("cant")) widthPix = 75;
                if (columnasTexto.contains(col) && !col.contains("cant")) widthPix = 260;
                sheet.setColumnWidth(i - 1, widthPix * 36);
            }

            Row rowTitle = sheet.createRow(0);
            rowTitle.setHeightInPoints(28);
            Cell cellTitle = rowTitle.createCell(0);
            cellTitle.setCellValue(tituloEncabezado);
            cellTitle.setCellStyle(estilos.get("HeaderMain"));
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columnCount - 1));
            for(int i = 1; i < columnCount; i++) rowTitle.createCell(i).setCellStyle(estilos.get("HeaderMain"));

            Row rowHeader = sheet.createRow(2);
            rowHeader.setHeightInPoints(22);
            for (int i = 1; i <= columnCount; i++) {
                Cell c = rowHeader.createCell(i - 1);
                c.setCellValue(meta.getColumnName(i).toUpperCase().replace("_", " "));
                c.setCellStyle(estilos.get("TableHeader"));
            }

            int rowIndex = 3;
            while (rs.next()) {
                Row row = sheet.createRow(rowIndex++);
                for (int i = 1; i <= columnCount; i++) {
                    Cell c = row.createCell(i - 1);
                    int tipo = meta.getColumnType(i);
                    String colName = meta.getColumnName(i).toLowerCase();
                    Object valor = rs.getObject(i);

                    if (valor == null) {
                        c.setCellValue("-");
                        c.setCellStyle(estilos.get("RowTextCenter"));
                    } else if (columnasTexto.contains(colName)) {
                        // Banda admite texto opcional: preservar «01», fracciones y anotaciones.
                        c.setCellValue(rs.getString(i));
                        c.setCellStyle(estilos.get(colName.contains("cant") ? "RowNumber" : "RowText"));
                    } else if (colName.contains("total") || colName.contains("sub_total") || colName.contains("igv") || colName.contains("precio") || colName.contains("monto")) {
                        c.setCellValue(rs.getDouble(i));
                        c.setCellStyle(estilos.get("RowCurrency"));
                    } else if (colName.contains("stock") || colName.contains("cant") || (tipo == java.sql.Types.DOUBLE || tipo == java.sql.Types.FLOAT)) {
                        c.setCellValue(rs.getDouble(i));
                        c.setCellStyle(estilos.get("RowNumber"));
                    } else if (tipo == java.sql.Types.INTEGER || tipo == java.sql.Types.BIGINT) {
                        c.setCellValue(rs.getLong(i));
                        c.setCellStyle(estilos.get("RowTextCenter"));
                    } else {
                        c.setCellValue(rs.getString(i));
                        c.setCellStyle(estilos.get("RowText"));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            hojasConError.add(tituloHoja + " (" + e.getMessage() + ")");
        }
    }

    // ==================== UTILIDADES (ESTILOS Y PARSEOS) ====================

    private static void aplicarValorYEstilo(Cell cell, String val, boolean isCurrency, boolean isNumber, boolean isMerged, Map<String, CellStyle> estilos) {
        if (isCurrency || isNumber) {
            double num = 0.0;
            if (!val.trim().equals("-") && !val.trim().isEmpty()) {
                try { num = Double.parseDouble(val.replace(",", ".")); } catch (Exception ignored) {}
            }
            if (!val.isEmpty()) cell.setCellValue(num); // Se deja en blanco si es Merge fantasma
            cell.setCellStyle(estilos.get(isCurrency ? "RowCurrency" : "RowNumber"));
        } else {
            cell.setCellValue(val);
            cell.setCellStyle(estilos.get(isMerged ? "RowTextCenter" : "RowText"));
        }
    }

    static Map<String, CellStyle> crearEstilos(XSSFWorkbook wb) {
        Map<String, CellStyle> estilos = new HashMap<>();

        // Fuentes
        Font fBlanca13 = wb.createFont(); fBlanca13.setFontName("Segoe UI"); fBlanca13.setFontHeightInPoints((short)13); fBlanca13.setBold(true); fBlanca13.setColor(IndexedColors.WHITE.getIndex());
        Font fBlanca10 = wb.createFont(); fBlanca10.setFontName("Segoe UI"); fBlanca10.setFontHeightInPoints((short)10); fBlanca10.setBold(true); fBlanca10.setColor(IndexedColors.WHITE.getIndex());
        Font fNormal = wb.createFont(); fNormal.setFontName("Segoe UI"); fNormal.setFontHeightInPoints((short)10);

        DataFormat formato = wb.createDataFormat();
        short moneda = formato.getFormat("\"S/\" #,##0.00");
        short numero = formato.getFormat("#,##0.00");

        // 1. Título Principal (#1E293B Azul Oscuro)
        CellStyle sMain = wb.createCellStyle();
        sMain.setFont(fBlanca13); sMain.setAlignment(HorizontalAlignment.CENTER); sMain.setVerticalAlignment(VerticalAlignment.CENTER);
        sMain.setFillForegroundColor(new XSSFColor(new byte[]{(byte)30, (byte)41, (byte)59}, null)); sMain.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        ponerBordes(sMain); estilos.put("HeaderMain", sMain);

        // 2. Cabeceras Columnas (#2563EB Azul Vivo)
        CellStyle sHeader = wb.createCellStyle();
        sHeader.setFont(fBlanca10); sHeader.setAlignment(HorizontalAlignment.CENTER); sHeader.setVerticalAlignment(VerticalAlignment.CENTER);
        sHeader.setFillForegroundColor(new XSSFColor(new byte[]{(byte)37, (byte)99, (byte)235}, null)); sHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        ponerBordes(sHeader); estilos.put("TableHeader", sHeader);

        // 3. Textos (Normal y Centrado)
        CellStyle sText = wb.createCellStyle(); sText.setFont(fNormal); sText.setVerticalAlignment(VerticalAlignment.CENTER); ponerBordes(sText); estilos.put("RowText", sText);
        CellStyle sTextCenter = wb.createCellStyle(); sTextCenter.setFont(fNormal); sTextCenter.setAlignment(HorizontalAlignment.CENTER); sTextCenter.setVerticalAlignment(VerticalAlignment.CENTER); ponerBordes(sTextCenter); estilos.put("RowTextCenter", sTextCenter);

        // 4. Números y Moneda
        CellStyle sCurr = wb.createCellStyle(); sCurr.setFont(fNormal); sCurr.setAlignment(HorizontalAlignment.RIGHT); sCurr.setVerticalAlignment(VerticalAlignment.CENTER); sCurr.setDataFormat(moneda); ponerBordes(sCurr); estilos.put("RowCurrency", sCurr);
        CellStyle sNum = wb.createCellStyle(); sNum.setFont(fNormal); sNum.setAlignment(HorizontalAlignment.RIGHT); sNum.setVerticalAlignment(VerticalAlignment.CENTER); sNum.setDataFormat(numero); ponerBordes(sNum); estilos.put("RowNumber", sNum);

        return estilos;
    }

    private static void ponerBordes(CellStyle style) {
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
