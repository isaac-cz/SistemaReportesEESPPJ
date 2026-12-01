package org.eesppj.sistemareportesapp.ui;

import javafx.geometry.Side;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;

import java.util.List;
import java.util.Locale;

/** Catálogo de sugerencias definido en código. Nunca asigna stock ni persiste datos. */
public final class SugerenciasInventario {
    public record Sugerencia(String descripcion, String unidad, String marca, Double precio) { }
    // Sin precios ni marcas inventados: los valores opcionales permanecen editables.
    public static final List<Sugerencia> CATALOGO = List.of(
            new Sugerencia("PAPEL BOND A4 75GR", "MILLAR", "", null),
            new Sugerencia("PAPEL BOND A4 80GR", "MILLAR", "", null),
            new Sugerencia("LAPICERO AZUL", "UND", "", null),
            new Sugerencia("LAPICERO NEGRO", "UND", "", null),
            new Sugerencia("FOLDER MANILA A4", "UND", "", null),
            new Sugerencia("ARCHIVADOR DE PALANCA A4", "UND", "", null),
            new Sugerencia("PLUMÓN PARA PIZARRA", "UND", "", null),
            new Sugerencia("CINTA ADHESIVA", "UND", "", null));
    private SugerenciasInventario() { }
    public static ContextMenu instalar(TextField descripcion, TextField unidad, TextField marca, TextField precio) {
        ContextMenu opciones = new ContextMenu();
        boolean[] seleccionando = {false};
        descripcion.textProperty().addListener((o, antes, ahora) -> {
            if (seleccionando[0]) return;
            opciones.getItems().clear();
            if (ahora == null || ahora.isBlank()) { opciones.hide(); return; }
            String filtro = ahora.toLowerCase(Locale.ROOT);
            for (Sugerencia sugerencia : CATALOGO) {
                if (!sugerencia.descripcion().toLowerCase(Locale.ROOT).contains(filtro)) continue;
                MenuItem item = new MenuItem(sugerencia.descripcion() + " · " + sugerencia.unidad());
                item.setOnAction(e -> {
                    seleccionando[0] = true;
                    descripcion.setText(sugerencia.descripcion()); unidad.setText(sugerencia.unidad());
                    marca.setText(sugerencia.marca());
                    precio.setText(sugerencia.precio() == null ? "" : sugerencia.precio().toString());
                    seleccionando[0] = false; opciones.hide(); unidad.requestFocus();
                });
                opciones.getItems().add(item);
            }
            if (!opciones.getItems().isEmpty() && descripcion.isFocused())
                opciones.show(descripcion, Side.BOTTOM, 0, 0);
            else opciones.hide();
        });
        descripcion.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) opciones.hide();
            if (e.getCode() == KeyCode.DOWN && !opciones.getItems().isEmpty()) {
                if (!opciones.isShowing()) opciones.show(descripcion, Side.BOTTOM, 0, 0);
                opciones.getSkin().getNode().requestFocus(); e.consume();
            }
        });
        return opciones;
    }
}
