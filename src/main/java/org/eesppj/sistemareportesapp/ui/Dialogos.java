package org.eesppj.sistemareportesapp.ui;

import javafx.scene.control.*;
import javafx.beans.binding.Bindings;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import org.kordamp.ikonli.javafx.FontIcon;

/** Conserva el resultado y la espera modal de los diálogos originales. */
public final class Dialogos {
    /** Sobrecarga usada por los módulos añadidos; conserva la fábrica original. */
    public static javafx.scene.control.Alert alerta(javafx.scene.control.Alert.AlertType tipo,
            String contenido, javafx.scene.control.ButtonType... botones) {
        javafx.scene.control.Alert alerta = alerta(tipo);
        alerta.setContentText(contenido);
        alerta.getButtonTypes().setAll(botones);
        return alerta;
    }
    private Dialogos() { }

    public static Alert alerta(Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        preparar(alerta);
        // Un nodo propio evita la altura inicial de una sola línea del Alert estándar.
        Label mensaje = new Label();
        mensaje.textProperty().bind(alerta.contentTextProperty());
        mensaje.setWrapText(true);
        mensaje.setTextOverrun(OverrunStyle.CLIP);
        mensaje.setMinHeight(Region.USE_PREF_SIZE);
        mensaje.setMaxWidth(Double.MAX_VALUE);
        ScrollPane areaTexto = new ScrollPane(mensaje);
        areaTexto.setFitToWidth(true);
        areaTexto.setPrefViewportWidth(500);
        areaTexto.setMaxHeight(290);
        areaTexto.getStyleClass().add("page-scroll");
        areaTexto.prefViewportHeightProperty().bind(Bindings.createDoubleBinding(() -> {
            Text medida = new Text(mensaje.getText() == null ? "" : mensaje.getText());
            medida.setFont(mensaje.getFont());medida.setWrappingWidth(500);
            return Math.min(280, Math.max(26, Math.ceil(medida.getLayoutBounds().getHeight()) + 12));
        },mensaje.textProperty(),mensaje.fontProperty()));
        alerta.getDialogPane().setContent(areaTexto);
        String icono = switch (tipo) {
            case ERROR -> "fth-x-circle";
            case WARNING -> "fth-alert-triangle";
            case CONFIRMATION -> "fth-help-circle";
            default -> "fth-info";
        };
        alerta.setGraphic(new FontIcon(icono));
        alerta.getDialogPane().getStyleClass().add(tipo.name().toLowerCase());
        alerta.titleProperty().addListener((o, antes, titulo) -> {
            String texto = titulo == null ? "" : titulo.toLowerCase(java.util.Locale.ROOT);
            if (tipo == Alert.AlertType.INFORMATION
                    && (texto.contains("éxito") || texto.contains("exitosa") || texto.contains("copia de seguridad creada"))) {
                alerta.setGraphic(new FontIcon("fth-check-circle"));
                alerta.getDialogPane().getStyleClass().add("success");
            }
        });
        return alerta;
    }

    public static <T> Dialog<T> dialogo() {
        Dialog<T> dialogo = new Dialog<>();
        preparar(dialogo);
        return dialogo;
    }

    private static void preparar(Dialog<?> dialogo) {
        if (Navegacion.ventana() != null) dialogo.initOwner(Navegacion.ventana());
        DialogPane panel = dialogo.getDialogPane();
        panel.getStylesheets().add(Dialogos.class.getResource("/css/app.css").toExternalForm());
        panel.getStyleClass().add("dialog-content");
        dialogo.setResizable(true);
        dialogo.setOnShown(e -> {
            panel.lookupAll(".label").forEach(n -> {
                if (n instanceof Label label) {
                    label.setWrapText(true);label.setTextOverrun(OverrunStyle.CLIP);
                    label.setMinHeight(Region.USE_PREF_SIZE);
                }
            });
            for (ButtonType tipo : panel.getButtonTypes()) {
                if (panel.lookupButton(tipo) instanceof Button button) {
                    button.getStyleClass().add(tipo.getButtonData().isDefaultButton()
                            ? "primary-button" : "secondary-button");
                    button.setMinWidth(Region.USE_PREF_SIZE);
                    ButtonBar.setButtonUniformSize(button, false);
                }
            }
            panel.applyCss();panel.layout();
            // ButtonBar puede conservar el ancho calculado antes de aplicar la fuente/padding.
            // Medir el texto ya estilizado impide recortar incluso «Aceptar».
            for (ButtonType tipo : panel.getButtonTypes()) {
                if (panel.lookupButton(tipo) instanceof Button button) {
                    Text medida = new Text(button.getText());medida.setFont(button.getFont());
                    double grafico = button.getGraphic() == null ? 0
                            : button.getGraphic().getLayoutBounds().getWidth() + button.getGraphicTextGap();
                    button.setMinWidth(Math.ceil(medida.getLayoutBounds().getWidth()) + grafico
                            + button.getInsets().getLeft() + button.getInsets().getRight() + 4);
                }
            }
            panel.requestLayout();panel.layout();
            if (dialogo instanceof Alert && panel.getScene().getWindow() instanceof javafx.stage.Stage stage)
                stage.sizeToScene();
        });
    }
}
