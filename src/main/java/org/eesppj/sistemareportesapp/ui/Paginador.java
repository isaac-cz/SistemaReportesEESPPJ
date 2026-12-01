package org.eesppj.sistemareportesapp.ui;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.kordamp.ikonli.javafx.FontIcon;

/** Páginas de una lista ya filtrada. No consulta ni altera la base de datos. */
public final class Paginador<T> extends HBox {
    private ObservableList<T> origen = FXCollections.observableArrayList();
    private final ObservableList<T> visibles = FXCollections.observableArrayList();
    private final ListChangeListener<T> cambios = c -> actualizar();
    private final Label resumen = new Label();
    private final HBox numeros = new HBox(4);
    private final ComboBox<Integer> tamano = new ComboBox<>(FXCollections.observableArrayList(5, 10, 15, 25, 50));
    private int pagina;
    private java.util.Comparator<? super T> comparador;
    private final Button primero = boton("fth-chevrons-left", "Primera página", () -> ir(0));
    private final Button anterior = boton("fth-chevron-left", "Página anterior", () -> ir(pagina - 1));
    private final Button siguiente = boton("fth-chevron-right", "Página siguiente", () -> ir(pagina + 1));
    private final Button ultimo = boton("fth-chevrons-right", "Última página", () -> ir(paginas() - 1));

    public Paginador() {
        setAlignment(Pos.CENTER_LEFT); setSpacing(8); getStyleClass().add("paginator");
        tamano.setValue(10);
        tamano.setOnAction(e -> { pagina = 0; actualizar(); });
        Region espacio = new Region(); HBox.setHgrow(espacio, Priority.ALWAYS);
        getChildren().addAll(resumen, espacio, new Label("Filas"), tamano, primero, anterior, numeros, siguiente, ultimo);
        origen.addListener(cambios); actualizar();
    }

    public ObservableList<T> visibles() { return visibles; }
    public int pagina() { return pagina; }
    public int total() { return origen.size(); }
    public void datos(ObservableList<T> datos) {
        origen.removeListener(cambios);
        origen = datos; origen.addListener(cambios);
        pagina = 0; actualizar();
    }
    public void ir(int destino) {
        pagina = Math.max(0, Math.min(destino, paginas() - 1)); actualizar();
    }
    public void ordenar(java.util.Comparator<? super T> orden) { comparador = orden; actualizar(); }
    private int paginas() { return Math.max(1, (origen.size() + tamano.getValue() - 1) / tamano.getValue()); }
    private void actualizar() {
        if (tamano.getValue() == null) return;
        pagina = Math.min(pagina, paginas() - 1);
        int desde = pagina * tamano.getValue(), hasta = Math.min(desde + tamano.getValue(), origen.size());
        java.util.List<T> ordenados = new java.util.ArrayList<>(origen);
        if (comparador != null) ordenados.sort(comparador);
        visibles.setAll(ordenados.subList(desde, hasta));
        resumen.setText(origen.isEmpty() ? "Sin registros" : "Mostrando " + (desde + 1) + "–" + hasta + " de " + origen.size());
        primero.setDisable(pagina == 0); anterior.setDisable(pagina == 0);
        siguiente.setDisable(pagina == paginas() - 1); ultimo.setDisable(pagina == paginas() - 1);
        numeros.getChildren().clear();
        int inicio = Math.max(0, Math.min(pagina - 2, paginas() - 5));
        if (inicio > 0) numeros.getChildren().add(new Label("…"));
        for (int i = inicio; i < Math.min(inicio + 5, paginas()); i++) {
            int destino = i; Button boton = new Button(Integer.toString(i + 1));
            boton.getStyleClass().add(i == pagina ? "page-current" : "page-number");
            boton.setOnAction(e -> ir(destino)); numeros.getChildren().add(boton);
        }
        if (inicio + 5 < paginas()) numeros.getChildren().add(new Label("…"));
    }
    private Button boton(String icono, String ayuda, Runnable accion) {
        Button boton = new Button(null, new FontIcon(icono));
        boton.setTooltip(new Tooltip(ayuda)); boton.setAccessibleText(ayuda);
        boton.getStyleClass().add("page-number"); boton.setOnAction(e -> accion.run()); return boton;
    }

    public static <T> Paginador<T> instalar(TableView<T> tabla) {
        Paginador<T> paginador = new Paginador<>();
        ObservableList<T> inicial = tabla.getItems();
        tabla.setItems(paginador.visibles()); paginador.datos(inicial);
        // La ordenación se aplica al conjunto completo, antes de obtener la página.
        tabla.setSortPolicy(vista -> { paginador.ordenar(vista.getComparator()); return true; });
        // Los controladores siguen aplicando exactamente sus filtros originales.
        tabla.itemsProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo != paginador.visibles()) {
                paginador.datos(nuevo); tabla.setItems(paginador.visibles());
            }
        });
        if (tabla.getParent() instanceof VBox padre) {
            padre.getChildren().add(padre.getChildren().indexOf(tabla) + 1, paginador);
        }
        return paginador;
    }
}
