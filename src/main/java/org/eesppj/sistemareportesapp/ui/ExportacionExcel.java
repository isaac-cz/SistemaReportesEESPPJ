package org.eesppj.sistemareportesapp.ui;

import javafx.event.ActionEvent;
import javafx.scene.control.*;
import org.eesppj.sistemareportesapp.service.ExcelExportService;

import java.io.File;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/** Flujo compartido de confirmación, guardado y apertura; no modifica los formatos de las hojas. */
public final class ExportacionExcel {
    @FunctionalInterface public interface Generador { void exportar(File destino) throws Exception; }
    public enum Modulo {
        ARTICULOS("Inventario de Artículos", "Inventario_Articulos"),
        BANDA("Inventario de Banda Sinfónica", "Inventario_Banda_Sinfonica"),
        PERSONAL("Personal", "Personal"), PROVEEDORES("Proveedores", "Proveedores");
        final String titulo, prefijo;
        Modulo(String titulo, String prefijo) { this.titulo = titulo; this.prefijo = prefijo; }
    }
    private ExportacionExcel() { }

    public static void modulo(Modulo modulo) {
        generar(modulo.titulo, "Reporte_" + modulo.prefijo + "_EESPPJ", archivo ->
            ExcelExportService.exportarReporteCompleto(archivo, false, false, false,
                modulo == Modulo.ARTICULOS, modulo == Modulo.PERSONAL,
                modulo == Modulo.PROVEEDORES, modulo == Modulo.BANDA));
    }

    /** False mantiene abierto el selector en cancelación o error. */
    public static boolean generar(String descripcion, String prefijo, Generador generador) {
        Alert confirmar = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirmar.setTitle("Confirmar exportación Excel");
        confirmar.setHeaderText(null);
        confirmar.setContentText("¿Está seguro de generar el presente reporte Excel?\n\n" + descripcion
            + "\n\nSe incluirán todos los registros de los módulos u oficinas seleccionados, sin limitarse al filtro ni a la página visible.");
        ButtonType continuar = new ButtonType("Continuar", ButtonBar.ButtonData.OK_DONE);
        confirmar.getButtonTypes().setAll(continuar, ButtonType.CANCEL);
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != continuar) return false;
        try {
            File archivo = guardar(prefijo, generador);
            resultado(archivo);
            return true;
        } catch (Exception e) { error("No se pudo generar el reporte Excel", e); return false; }
    }

    /** Publica solo una exportación completada; nunca sobrescribe un archivo anterior. */
    public static File guardar(String prefijo, Generador generador) throws Exception {
        Path carpeta = Files.createDirectories(org.eesppj.sistemareportesapp.service.RutasPeriodo.excelActual());
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        Path destino = carpeta.resolve(prefijo + "_" + fecha + "_" + UUID.randomUUID() + ".xlsx");
        Path temporal = Files.createTempFile(carpeta, ".exportacion-", ".tmp");
        try {
            generador.exportar(temporal.toFile());
            Files.move(temporal, destino);
            return destino.toFile();
        } finally { Files.deleteIfExists(temporal); }
    }

    private static void resultado(File archivo) {
        Alert aviso = Dialogos.alerta(Alert.AlertType.INFORMATION);
        aviso.setTitle("Exportación Exitosa");
        aviso.setHeaderText("¡Reporte de Excel generado correctamente!");
        aviso.setContentText("El archivo se guardó automáticamente en:\n" + archivo.getAbsolutePath());
        ButtonType abrir = new ButtonType("Abrir Excel"), carpeta = new ButtonType("Mostrar en carpeta");
        aviso.getButtonTypes().setAll(abrir, carpeta, new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        for (ButtonType opcion : List.of(abrir, carpeta)) {
            aviso.getDialogPane().lookupButton(opcion).addEventFilter(ActionEvent.ACTION, evento -> {
                try { ArchivosGenerados.abrir(opcion == abrir ? archivo : ArchivosGenerados.carpeta(archivo)); }
                catch (Exception e) { evento.consume(); error("No se pudo abrir el archivo o la carpeta", e); }
            });
        }
        aviso.showAndWait();
    }

    public static void seleccionRequerida(String elemento) {
        Alert aviso = Dialogos.alerta(Alert.AlertType.ERROR);
        aviso.setTitle("Seleccione una opción"); aviso.setHeaderText(null);
        aviso.setContentText("No se seleccionó ninguna opción. Seleccione al menos " + elemento + " para generar el reporte Excel.");
        aviso.showAndWait();
    }

    private static void error(String titulo, Exception e) {
        e.printStackTrace();
        Alert aviso = Dialogos.alerta(Alert.AlertType.ERROR);
        aviso.setTitle(titulo); aviso.setHeaderText(null); aviso.setContentText(org.eesppj.sistemareportesapp.ui.Errores.mensaje(e)); aviso.showAndWait();
    }
}
