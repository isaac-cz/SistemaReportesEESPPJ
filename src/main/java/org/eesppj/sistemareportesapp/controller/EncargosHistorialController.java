package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.eesppj.sistemareportesapp.service.EncargosReportes;
import org.eesppj.sistemareportesapp.service.EncargosReportes.ArchivoReporte;
import org.eesppj.sistemareportesapp.ui.EncargosReporteVentana;
import java.nio.file.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class EncargosHistorialController {
    @FXML private TextField txtBuscar;
    @FXML private TabPane tabReportes;
    @FXML private ListView<ArchivoReporte> listaPDF,listaExcel;
    @FXML private Label lblInfo;
    @FXML private Button btnAbrir;
    private List<ArchivoReporte> pdf=List.of(),excel=List.of();
    @FXML public void initialize() {
        configurarLista(listaPDF);configurarLista(listaExcel);
        txtBuscar.textProperty().addListener((o,a,b)->filtrar());
        tabReportes.getSelectionModel().selectedIndexProperty().addListener((o,a,b)->seleccion());
        listaPDF.getSelectionModel().selectedItemProperty().addListener((o,a,b)->seleccion());
        listaExcel.getSelectionModel().selectedItemProperty().addListener((o,a,b)->seleccion());
        refrescar();
    }
    private void configurarLista(ListView<ArchivoReporte> lista) {
        lista.setPlaceholder(new Label("Sin reportes para mostrar"));
        lista.setCellFactory(l->new ListCell<>() {
            @Override protected void updateItem(ArchivoReporte a,boolean vacio) {
                super.updateItem(a,vacio);
                if(vacio||a==null){setText(null);setTooltip(null);return;}
                String fecha=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault()).format(a.fecha());
                setText(a.ruta().getFileName()+"\n"+fecha+" · "+String.format(Locale.ROOT,"%.1f KB",a.bytes()/1024.0));
                setTooltip(new Tooltip(a.ruta().getFileName().toString()));
            }
        });
        lista.setOnMouseClicked(e->{if(e.getClickCount()==2 && lista.getSelectionModel().getSelectedItem()!=null)abrirSeleccionado();});
    }
    @FXML private void refrescar() {
        try {pdf=EncargosReportes.historial(false);excel=EncargosReportes.historial(true);filtrar();}
        catch(Exception e){lblInfo.setText("No se pudo cargar el historial. Intente actualizarlo.");e.printStackTrace();}
        seleccion();
    }
    private void filtrar() {
        String q=txtBuscar.getText().trim().toLowerCase(Locale.ROOT);
        listaPDF.getItems().setAll(pdf.stream().filter(a->a.toString().toLowerCase(Locale.ROOT).contains(q)).toList());
        listaExcel.getItems().setAll(excel.stream().filter(a->a.toString().toLowerCase(Locale.ROOT).contains(q)).toList());
        lblInfo.setText("PDF: "+listaPDF.getItems().size()+" · Excel: "+listaExcel.getItems().size());seleccion();
    }
    private boolean esExcel(){return tabReportes.getSelectionModel().getSelectedIndex()==1;}
    private void seleccion(){btnAbrir.setDisable((esExcel()?listaExcel:listaPDF).getSelectionModel().getSelectedItem()==null);}
    @FXML private void abrirSeleccionado() {
        ArchivoReporte archivo=(esExcel()?listaExcel:listaPDF).getSelectionModel().getSelectedItem();
        if(archivo==null)return;
        if(!Files.isRegularFile(archivo.ruta())) {
            lblInfo.setText("El reporte ya no está disponible. Actualice el historial.");
            return;
        }
        EncargosReporteVentana.mostrar(btnAbrir,archivo.ruta());
    }
}
