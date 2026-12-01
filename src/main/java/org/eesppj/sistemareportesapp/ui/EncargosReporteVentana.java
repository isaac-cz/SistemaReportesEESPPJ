package org.eesppj.sistemareportesapp.ui;

import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

/** Acciones sobre un reporte de Encargos Internos que ya se guardó. */
public final class EncargosReporteVentana {
    private EncargosReporteVentana() {}

    public static void mostrar(Node origen, Path archivo) {
        Path ruta = archivo.toAbsolutePath().normalize();
        Alert ventana = Dialogos.alerta(Alert.AlertType.INFORMATION);
        ventana.setTitle("Reporte generado");
        ventana.setHeaderText("El reporte se guardó correctamente");
        if (origen != null && origen.getScene() != null
                && origen.getScene().getWindow() != null) {
            ventana.initOwner(origen.getScene().getWindow());
        }

        Label documento = new Label(ruta.getFileName().toString());
        documento.setWrapText(true);
        Label estado = new Label("Elija Ver o Imprimir. Volver regresa al módulo.");
        estado.setWrapText(true);
        VBox contenido = new VBox(10, new Label("Reporte disponible:"), documento, estado);
        contenido.setPadding(new Insets(6));
        ventana.getDialogPane().setContent(contenido);
        ventana.getDialogPane().setPrefWidth(650);
        ventana.setResizable(true);

        ButtonType ver = new ButtonType("Ver");
        ButtonType imprimir = new ButtonType("Imprimir");
        ButtonType volver = new ButtonType("Volver", ButtonBar.ButtonData.CANCEL_CLOSE);
        ventana.getButtonTypes().setAll(ver, imprimir, volver);
        for (ButtonType opcion : new ButtonType[]{ver, imprimir}) {
            ventana.getDialogPane().lookupButton(opcion).addEventFilter(ActionEvent.ACTION, evento -> {
                evento.consume(); // Mantiene abierta la ventana hasta pulsar Volver.
                estado.setText("Procesando solicitud...");
                for (ButtonType accion : new ButtonType[]{ver, imprimir}) {
                    ventana.getDialogPane().lookupButton(accion).setDisable(true);
                }
                Task<String> tarea = new Task<>() {
                    @Override protected String call() throws Exception {
                        if (!Files.isRegularFile(ruta)) {
                            throw new IllegalStateException("El archivo ya no existe.");
                        }
                        if (!Desktop.isDesktopSupported()) {
                            throw new IllegalStateException("El sistema no permite abrir aplicaciones externas.");
                        }
                        Desktop escritorio = Desktop.getDesktop();
                        if (opcion == imprimir && escritorio.isSupported(Desktop.Action.PRINT)) {
                            escritorio.print(ruta.toFile());
                            return "Solicitud de impresión enviada a la aplicación asociada.";
                        }
                        if (!escritorio.isSupported(Desktop.Action.OPEN)) {
                            throw new IllegalStateException("No está disponible la apertura de archivos.");
                        }
                        escritorio.open(ruta.toFile());
                        if (opcion == imprimir) {
                            return "Se abrió el archivo para imprimir. En su visor PDF o Excel, use Ctrl+P.";
                        }
                        return "Se solicitó abrir el reporte con la aplicación asociada.";
                    }
                };
                tarea.setOnSucceeded(e -> {
                    estado.setText(tarea.getValue());
                    habilitar(ventana, ver, imprimir);
                });
                tarea.setOnFailed(e -> {
                    estado.setText("No se pudo abrir o imprimir el reporte. Compruebe que dispone de un visor PDF o Excel."
                            + " Para imprimir desde el visor, use Ctrl+P.");
                    tarea.getException().printStackTrace();
                    habilitar(ventana, ver, imprimir);
                });
                Thread hilo = new Thread(tarea, "encargos-abrir-reporte");
                hilo.setDaemon(true);
                hilo.start();
            });
        }
        ventana.showAndWait();
    }

    private static void habilitar(Alert ventana, ButtonType... botones) {
        for (ButtonType boton : botones) {
            ventana.getDialogPane().lookupButton(boton).setDisable(false);
        }
    }
}
