package org.eesppj.sistemareportesapp.ui;

import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

public final class Tablas {
    private Tablas() { }
    /** Adaptador exclusivo para los módulos añadidos; el paginador original se conserva. */
    public static <T> void paginar(TableView<T> tabla, VBox contenedor) {
        preparar(tabla);
        Paginador<T> paginador = Paginador.instalar(tabla);
        if (paginador.getParent() == null) contenedor.getChildren().add(paginador);
    }
    public static void preparar(TableView<?> tabla) {
        Label titulo = new Label("No hay registros para mostrar");
        Label ayuda = new Label("Revise la búsqueda o registre un nuevo elemento.");
        ayuda.getStyleClass().add("page-subtitle");
        VBox estado = new VBox(10, new FontIcon("fth-inbox"), titulo, ayuda);
        estado.getStyleClass().add("empty-state"); tabla.setPlaceholder(estado);
        tabla.setFixedCellSize(tabla.isEditable() ? 44 : 52);
    }
    public static <T> void stock(TableColumn<T, Double> columna) {
        columna.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(Double valor, boolean vacio) {
                super.updateItem(valor, vacio); setText(null);
                if (vacio || valor == null) { setGraphic(null); return; }
                Label etiqueta = new Label(String.format("%.2f", valor));
                etiqueta.getStyleClass().addAll("badge", valor <= 0 ? "stock-danger" : valor <= 5 ? "stock-warning" : "stock-success");
                setGraphic(etiqueta);
            }
        });
    }
    public static <T> void estado(TableColumn<T, String> columna) {
        columna.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String valor, boolean vacio) {
                super.updateItem(valor, vacio); setText(null);
                if (vacio || valor == null) { setGraphic(null); return; }
                Label etiqueta = new Label(valor.trim());
                etiqueta.getStyleClass().addAll("badge", valor.contains("AGOTADO") ? "stock-danger" : "stock-warning");
                setGraphic(etiqueta);
            }
        });
    }
}
