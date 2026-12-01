package org.eesppj.sistemareportesapp.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.util.List;

/** Resultado del lote: lista desplazable y acciones siempre fuera del desplazamiento. */
public final class ResultadoPecosas {
    public record Pecosa(int numero, String destinatario, File pdf) { }
    @FunctionalInterface public interface Apertura { void abrir(File archivo) throws Exception; }
    private ResultadoPecosas() { }

    public static Dialog<Void> crear(List<Pecosa> generadas, Apertura apertura) {
        Dialog<Void> dialogo = Dialogos.dialogo();
        dialogo.setTitle("PECOSAS generadas exitosamente");
        dialogo.setHeaderText("Se generaron exitosamente " + generadas.size() + " PECOSAS.");
        dialogo.setGraphic(new FontIcon("fth-check-circle"));
        dialogo.setResizable(false);
        DialogPane panel = dialogo.getDialogPane();
        panel.getStyleClass().add("success");
        panel.setPrefWidth(660);
        VBox filas = new VBox(10);
        filas.setId("pecosas-generadas");
        ScrollPane lista = new ScrollPane(filas);
        lista.setFitToWidth(true);
        lista.setPrefViewportHeight(230);
        lista.setMinHeight(230);
        lista.setMaxHeight(230);
        lista.getStyleClass().add("page-scroll");
        panel.setContent(lista);
        boolean[] cierrePermitido = {false};
        dialogo.setOnCloseRequest(e -> { if (!cierrePermitido[0]) e.consume(); });
        panel.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ESCAPE) e.consume(); });

        for (Pecosa pecosa : List.copyOf(generadas)) {
            Label numero = new Label("PECOSA N° " + String.format("%04d", pecosa.numero()));
            numero.getStyleClass().add("field-label");
            Label persona = new Label(pecosa.destinatario());
            persona.setWrapText(true);
            persona.setMaxWidth(Double.MAX_VALUE);
            VBox datos = new VBox(4, numero, persona);
            datos.setMinWidth(0);
            HBox.setHgrow(datos, Priority.ALWAYS);
            Button abrir = new Button("Abrir PDF", new FontIcon("fth-external-link"));
            abrir.getStyleClass().add("secondary-button");
            abrir.setMinWidth(Region.USE_PREF_SIZE);
            HBox fila = new HBox(14, datos, abrir);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.getStyleClass().add("pecosa-result-row");
            abrir.setOnAction(e -> {
                try {
                    apertura.abrir(pecosa.pdf());
                    filas.getChildren().remove(fila);
                    if (filas.getChildren().isEmpty()) {
                        cierrePermitido[0] = true;
                        dialogo.close();
                    }
                } catch (Exception error) { error("No se pudo abrir el PDF", error); }
            });
            filas.getChildren().add(fila);
        }

        ButtonType nuevo = new ButtonType("Generar Nuevo", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType carpeta = new ButtonType("Mostrar en carpeta", ButtonBar.ButtonData.OTHER);
        panel.getButtonTypes().setAll(nuevo, carpeta);
        for (ButtonType tipo : panel.getButtonTypes()) {
            Button boton = (Button) panel.lookupButton(tipo);
            boton.setMinWidth(Region.USE_PREF_SIZE);
            ButtonBar.setButtonUniformSize(boton, false);
        }
        panel.lookupButton(nuevo).addEventFilter(ActionEvent.ACTION, e -> cierrePermitido[0] = true);
        panel.lookupButton(carpeta).addEventFilter(ActionEvent.ACTION, e -> {
            e.consume();
            try {
                File pdf = generadas.stream().map(Pecosa::pdf).filter(java.util.Objects::nonNull)
                        .findFirst().orElse(null);
                apertura.abrir(ArchivosGenerados.carpeta(pdf));
                cierrePermitido[0] = true;
                dialogo.close();
            } catch (Exception error) { error("No se pudo abrir la carpeta", error); }
        });
        return dialogo;
    }

    private static void error(String titulo, Exception error) {
        Alert alerta = Dialogos.alerta(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        alerta.setContentText(error.getMessage());
        alerta.showAndWait();
    }
}
