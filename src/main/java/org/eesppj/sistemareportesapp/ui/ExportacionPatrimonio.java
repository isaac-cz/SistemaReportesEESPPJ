package org.eesppj.sistemareportesapp.ui;

import javafx.event.ActionEvent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.eesppj.sistemareportesapp.model.OficinaPatrimonial;
import org.eesppj.sistemareportesapp.service.PatrimonioExcelService;

import java.util.*;

/** Lista acotada de oficinas; las acciones están fuera del área desplazable. */
public final class ExportacionPatrimonio {
    private ExportacionPatrimonio() { }
    public static void abrir(List<OficinaPatrimonial> oficinas) { crear(oficinas).showAndWait(); }

    public static Dialog<Void> crear(List<OficinaPatrimonial> oficinas) {
        List<OficinaPatrimonial> disponibles = List.copyOf(oficinas);
        Set<Integer> marcadas = new HashSet<>();
        Dialog<Void> dialogo = Dialogos.dialogo();
        dialogo.setTitle("Exportar Inventario de Bienes Patrimoniales");
        dialogo.setHeaderText("Marque las oficinas que desea incluir. Cada oficina tendrá su propia hoja de Excel.");
        Label contador = new Label("0 oficinas seleccionadas");
        Runnable actualizar = () -> contador.setText(marcadas.size() + " oficinas seleccionadas");
        ListView<OficinaPatrimonial> lista = new ListView<>();
        lista.setId("oficinasExcel"); lista.getItems().setAll(disponibles);
        lista.setPrefHeight(320); lista.setMinHeight(160);
        lista.setPlaceholder(new Label("No hay oficinas registradas."));
        lista.setCellFactory(v -> new ListCell<>() {
            private final CheckBox check = new CheckBox();
            { check.setWrapText(true); check.setMaxWidth(Double.MAX_VALUE);
              check.setOnAction(e -> { if (getItem() != null) {
                  if (check.isSelected()) marcadas.add(getItem().id()); else marcadas.remove(getItem().id());
                  actualizar.run();
              }}); }
            @Override protected void updateItem(OficinaPatrimonial oficina, boolean vacia) {
                super.updateItem(oficina, vacia); setText(null);
                if (vacia || oficina == null) setGraphic(null);
                else { check.setText(oficina.nombre()); check.setSelected(marcadas.contains(oficina.id())); setGraphic(check); }
            }
        });
        Button todas = new Button("Marcar todas"), ninguna = new Button("Desmarcar todas");
        todas.setId("marcarOficinasExcel"); ninguna.setId("desmarcarOficinasExcel");
        for (Button b : List.of(todas, ninguna)) b.getStyleClass().add("secondary-button");
        todas.setOnAction(e -> { disponibles.forEach(o -> marcadas.add(o.id())); lista.refresh(); actualizar.run(); });
        ninguna.setOnAction(e -> { marcadas.clear(); lista.refresh(); actualizar.run(); });
        VBox contenido = new VBox(12, new FlowPane(10, 10, todas, ninguna), contador, lista);
        VBox.setVgrow(lista, Priority.ALWAYS);
        dialogo.getDialogPane().setContent(contenido); dialogo.getDialogPane().setPrefWidth(700);
        ButtonType generar = new ButtonType("Generar Archivo Excel", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().setAll(generar, ButtonType.CANCEL);
        dialogo.getDialogPane().lookupButton(generar).addEventFilter(ActionEvent.ACTION, evento -> {
            List<OficinaPatrimonial> elegidas = disponibles.stream().filter(o -> marcadas.contains(o.id())).toList();
            if (elegidas.isEmpty()) { evento.consume(); ExportacionExcel.seleccionRequerida("una oficina"); return; }
            if (!ExportacionExcel.generar("Inventario de Bienes Patrimoniales: " + elegidas.size() + " oficinas.",
                    "Reporte_Inventario_Bienes_Patrimoniales_EESPPJ", archivo -> PatrimonioExcelService.exportar(archivo, elegidas)))
                evento.consume();
        });
        return dialogo;
    }
}
