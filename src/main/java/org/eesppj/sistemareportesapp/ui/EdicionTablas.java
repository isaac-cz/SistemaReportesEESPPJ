package org.eesppj.sistemareportesapp.ui;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.geometry.Side;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Edición de interfaz con commit único, identidad de fila y cancelación explícita. */
public final class EdicionTablas {
    private static final String EDITOR = "eesppj.editorActivo";
    private EdicionTablas() { }

    public static void confirmar(TableView<?>... tablas) {
        for (TableView<?> tabla : tablas) {
            Object accion = tabla.getProperties().get(EDITOR);
            if (accion instanceof Runnable confirmar) confirmar.run();
        }
    }

    public abstract static class Celda<S, V> extends TableCell<S, V> {
        protected TextField editor;
        protected S filaEditada;
        protected boolean activa;
        private final Runnable confirmar = this::confirmarTexto;
        protected abstract String texto(V valor);
        protected abstract void confirmarTexto();

        @Override public void startEdit() {
            if (isEmpty() || getTableRow() == null || getTableRow().getItem() == null) return;
            super.startEdit();
            if (!isEditing()) return;
            filaEditada = getTableRow().getItem();
            if (editor == null) {
                editor = new TextField();
                editor.setOnAction(e -> confirmarTexto());
                editor.focusedProperty().addListener((o, antes, foco) -> {
                    if (!foco && activa) alPerderFoco();
                });
                editor.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                    if (e.getCode() == KeyCode.ESCAPE) {
                        activa = false; desregistrar(); cerrarSugerencias(); cancelEdit(); e.consume();
                    } else if (e.getCode() == KeyCode.TAB) {
                        int fila = getTableView().getItems().indexOf(filaEditada);
                        TableColumn<S, V> columna = getTableColumn();
                        confirmarTexto(); siguiente(fila, columna, e.isShiftDown()); e.consume();
                    }
                });
                prepararEditor();
            }
            activa = true;
            editor.setText(texto(getItem()));
            getTableView().getProperties().put(EDITOR, confirmar);
            setGraphic(editor); setText(null);
            Platform.runLater(() -> {
                if (activa && getTableRow().getItem() == filaEditada) { editor.requestFocus(); editor.selectAll(); }
            });
        }

        protected void prepararEditor() { }
        protected void alPerderFoco() { confirmarTexto(); }
        protected void cerrarSugerencias() { }

        protected void guardar(V valor) {
            if (!activa) return;
            activa = false; cerrarSugerencias(); desregistrar();
            int indice = getTableView().getItems().indexOf(filaEditada);
            if (indice < 0) { cancelEdit(); return; }
            // JavaFX puede cancelar la celda antes del listener de pérdida de foco.
            // Emitir por la fila capturada evita perder el cambio o escribir en otra fila.
            TablePosition<S, V> posicion = new TablePosition<>(getTableView(), indice, getTableColumn());
            TableColumn.CellEditEvent<S, V> evento = new TableColumn.CellEditEvent<>(
                    getTableView(), posicion, TableColumn.editCommitEvent(), valor);
            super.cancelEdit();
            Event.fireEvent(getTableColumn(), evento);
            setText(texto(valor)); setGraphic(null);
        }

        protected void revertir() {
            activa = false; cerrarSugerencias(); desregistrar(); cancelEdit();
        }
        private void desregistrar() { getTableView().getProperties().remove(EDITOR, confirmar); }
        @Override public void cancelEdit() {
            super.cancelEdit(); setText(texto(getItem())); setGraphic(null);
        }
        @Override protected void updateItem(V valor, boolean vacia) {
            super.updateItem(valor, vacia);
            if (vacia) { setText(null); setGraphic(null); }
            else if (activa && getTableRow() != null && getTableRow().getItem() == filaEditada) {
                setText(null); setGraphic(editor);
            } else { setText(texto(valor)); setGraphic(null); }
        }
        private void siguiente(int fila, TableColumn<S, V> columna, boolean atras) {
            TableView<S> tabla = getTableView();
            var columnas = tabla.getVisibleLeafColumns().filtered(TableColumn::isEditable);
            int indice = columnas.indexOf(columna) + (atras ? -1 : 1);
            if (indice < 0) { fila--; indice = columnas.size() - 1; }
            if (indice >= columnas.size()) { fila++; indice = 0; }
            if (fila >= 0 && fila < tabla.getItems().size() && !columnas.isEmpty()) {
                int destino = fila; TableColumn<S, ?> siguiente = columnas.get(indice);
                Platform.runLater(() -> {
                    tabla.getSelectionModel().select(destino, siguiente);
                    tabla.getFocusModel().focus(destino, siguiente); tabla.edit(destino, siguiente);
                });
            }
        }
    }

    public static class Texto<S> extends Celda<S, String> {
        private final boolean mayusculas;
        public Texto() { this(false); }
        public Texto(boolean mayusculas) { this.mayusculas = mayusculas; }
        @Override protected String texto(String valor) { return valor == null ? "" : valor; }
        @Override protected void prepararEditor() {
            if (mayusculas) editor.setTextFormatter(new TextFormatter<String>(c -> {
                c.setText(c.getText().toUpperCase()); return c;
            }));
        }
        @Override protected void confirmarTexto() { if (activa) guardar(editor.getText()); }
    }

    public static class Numero<S> extends Celda<S, Double> {
        @Override protected String texto(Double valor) { return valor == null ? "" : String.format("%.2f", valor); }
        @Override protected void confirmarTexto() {
            if (!activa) return;
            try { guardar(Double.parseDouble(editor.getText().replace(",", "."))); }
            catch (NumberFormatException error) {
                // Mismo criterio anterior: el texto no numérico conserva el valor previo.
                guardar(getItem());
            }
        }
    }

    public static class Sugerencias<S, V> extends Celda<S, V> {
        private final ObservableList<V> opciones;
        private final Function<S, String> descripcionLibre;
        private final BiConsumer<S, String> guardarLibre;
        private final ContextMenu lista = new ContextMenu();
        private boolean inicializando;

        public Sugerencias(ObservableList<V> opciones) { this(opciones, null, null); }
        public Sugerencias(ObservableList<V> opciones, Function<S, String> descripcionLibre,
                           BiConsumer<S, String> guardarLibre) {
            this.opciones = opciones; this.descripcionLibre = descripcionLibre; this.guardarLibre = guardarLibre;
        }
        @Override protected String texto(V valor) {
            if (valor != null) return valor.toString();
            S fila = getTableRow() == null ? null : getTableRow().getItem();
            return fila != null && descripcionLibre != null ? descripcionLibre.apply(fila) : "";
        }
        @Override public void startEdit() {
            inicializando = true; super.startEdit(); inicializando = false;
        }
        @Override protected void prepararEditor() {
            editor.textProperty().addListener((o, antes, texto) -> sugerir(texto));
            editor.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.DOWN && !lista.getItems().isEmpty()) {
                    if (!lista.isShowing()) lista.show(editor, Side.BOTTOM, 0, 0);
                    lista.getSkin().getNode().requestFocus(); e.consume();
                }
            });
            lista.setOnHidden(e -> {
                if (activa && !editor.isFocused()) confirmarTexto();
            });
        }
        private void sugerir(String texto) {
            if (!activa || inicializando) return;
            lista.getItems().clear();
            String filtro = texto.toLowerCase(Locale.ROOT);
            for (V opcion : opciones) {
                if (opcion.toString().toLowerCase(Locale.ROOT).contains(filtro)) {
                    MenuItem item = new MenuItem(opcion.toString());
                    item.setOnAction(e -> { if (activa) guardar(opcion); });
                    lista.getItems().add(item);
                }
            }
            if (!lista.getItems().isEmpty() && editor.isFocused()) lista.show(editor, Side.BOTTOM, 0, 0);
            else lista.hide();
        }
        @Override protected void alPerderFoco() {
            if (!lista.isShowing()) confirmarTexto();
        }
        @Override protected void cerrarSugerencias() { lista.hide(); }
        @Override protected void confirmarTexto() {
            if (!activa) return;
            String escrito = editor.getText();
            if (escrito == null || escrito.trim().isEmpty()) {
                if (guardarLibre != null) guardarLibre.accept(filaEditada, "");
                guardar(null); return;
            }
            V coincidencia = opciones.stream().filter(o -> o.toString().equalsIgnoreCase(escrito)).findFirst().orElse(null);
            if (coincidencia != null) guardar(coincidencia);
            else if (guardarLibre != null) { guardarLibre.accept(filaEditada, escrito); guardar(null); }
            else revertir(); // PECOSA y presupuesto solo aceptan elementos de su catálogo.
        }
    }
}
