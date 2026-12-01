package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.net.URL;
import java.util.*;

public class CajaChicaHistorialPdfController implements Initializable {

    @FXML private TextField txtBuscar;
    @FXML private TabPane tabPane;
    @FXML private ListView<String> listaPdfs;
    @FXML private ListView<String> listaExcels;

    private List<String> todosLosPdfs = new ArrayList<>();
    private List<String> todosLosExcels = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cargarArchivos();

        // Listener para el buscador en tiempo real (Filtra ambas listas a la vez)
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> filtrarListas(newVal));

        // Evento de Doble Clic para abrir el archivo más rápido
        listaPdfs.setOnMouseClicked(this::manejarDobleClic);
        listaExcels.setOnMouseClicked(this::manejarDobleClic);
    }

    private void cargarArchivos() {
        todosLosPdfs.clear();
        todosLosExcels.clear();

        // 1. Cargar documentos PDF
        File dirPdf = new File("Finanzas/Reportes_PDF/Caja_Chica");
        if (dirPdf.exists() && dirPdf.isDirectory()) {
            File[] archivosPdf = dirPdf.listFiles((dir, nombre) -> nombre.toLowerCase().endsWith(".pdf"));
            if (archivosPdf != null) {
                for (File f : archivosPdf) {
                    todosLosPdfs.add(f.getName());
                }
            }
        }

        // 2. Cargar documentos Excel
        File dirExcel = new File("Finanzas/Reportes_Excel/Caja_Chica");
        if (dirExcel.exists() && dirExcel.isDirectory()) {
            File[] archivosExcel = dirExcel.listFiles((dir, nombre) -> nombre.toLowerCase().endsWith(".xlsx"));
            if (archivosExcel != null) {
                for (File f : archivosExcel) {
                    todosLosExcels.add(f.getName());
                }
            }
        }

        // Ordenar alfabéticamente (Los más recientes arriba por fecha)
        Collections.sort(todosLosPdfs, Collections.reverseOrder());
        Collections.sort(todosLosExcels, Collections.reverseOrder());

        listaPdfs.getItems().setAll(todosLosPdfs);
        listaExcels.getItems().setAll(todosLosExcels);
    }

    private void filtrarListas(String texto) {
        if (texto == null || texto.isEmpty()) {
            listaPdfs.getItems().setAll(todosLosPdfs);
            listaExcels.getItems().setAll(todosLosExcels);
            return;
        }

        String busqueda = texto.toLowerCase();

        // Filtrar PDFs
        List<String> pdfsFiltrados = new ArrayList<>();
        for (String p : todosLosPdfs) {
            if (p.toLowerCase().contains(busqueda)) pdfsFiltrados.add(p);
        }
        listaPdfs.getItems().setAll(pdfsFiltrados);

        // Filtrar Excels
        List<String> excelsFiltrados = new ArrayList<>();
        for (String e : todosLosExcels) {
            if (e.toLowerCase().contains(busqueda)) excelsFiltrados.add(e);
        }
        listaExcels.getItems().setAll(excelsFiltrados);
    }

    private void manejarDobleClic(MouseEvent event) {
        if (event.getClickCount() == 2) {
            abrirArchivoSeleccionado();
        }
    }

    @FXML
    private void abrirArchivoSeleccionado() {
        String archivoSeleccionado = null;
        File archivoParaAbrir = null;

        // Validamos en qué pestaña se encuentra el usuario (0 = PDF, 1 = Excel)
        if (tabPane.getSelectionModel().getSelectedIndex() == 0) {
            archivoSeleccionado = listaPdfs.getSelectionModel().getSelectedItem();
            if (archivoSeleccionado != null) {
                archivoParaAbrir = new File("Finanzas/Reportes_PDF/Caja_Chica/" + archivoSeleccionado);
            }
        } else {
            archivoSeleccionado = listaExcels.getSelectionModel().getSelectedItem();
            if (archivoSeleccionado != null) {
                archivoParaAbrir = new File("Finanzas/Reportes_Excel/Caja_Chica/" + archivoSeleccionado);
            }
        }

        if (archivoSeleccionado == null) {
            Alert alert = Dialogos.alerta(Alert.AlertType.WARNING, "Por favor seleccione un documento de la lista actual.", ButtonType.OK);
            alert.showAndWait();
            return;
        }

        try {
            if (archivoParaAbrir != null && archivoParaAbrir.exists() && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(archivoParaAbrir);
            } else {
                Alert alert = Dialogos.alerta(Alert.AlertType.ERROR, "No se pudo abrir o el archivo no existe en la ruta.", ButtonType.OK);
                alert.showAndWait();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = Dialogos.alerta(Alert.AlertType.ERROR, "Ocurrió un error al intentar abrir el archivo: " + e.getMessage(), ButtonType.OK);
            alert.showAndWait();
        }
    }

    @FXML
    private void cerrarVentana() {
        Stage stage = (Stage) txtBuscar.getScene().getWindow();
        stage.close();
    }
}