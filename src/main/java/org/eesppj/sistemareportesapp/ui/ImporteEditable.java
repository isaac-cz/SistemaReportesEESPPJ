package org.eesppj.sistemareportesapp.ui;

import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Editor monetario que conserva el indicador existente y permite volver al cálculo automático. */
public final class ImporteEditable {
    private final Label indicador;
    private final TextField campo = new TextField("0.00");
    private final String nombre;
    private final Runnable alCambiar;
    private boolean actualizando;
    private boolean manual;
    private double valorManual;

    public ImporteEditable(Label indicador, String nombre, Runnable alCambiar) {
        this.indicador = indicador;
        this.nombre = nombre;
        this.alCambiar = alCambiar;
        campo.setId(indicador.getId() + "Editable");
        campo.setAlignment(Pos.CENTER_RIGHT);
        campo.setPrefWidth(140);
        campo.setMinWidth(110);
        campo.getStyleClass().add("form-field");
        campo.setTooltip(new Tooltip(
                "Importe editable. Use punto o coma decimal y hasta 2 decimales. "
                        + "Al cambiar la tabla se recupera el cálculo automático. "
                        + "Borre el importe y pulse Enter para recuperarlo también aquí."));
        indicador.setGraphic(campo);
        indicador.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        indicador.setAlignment(Pos.CENTER_RIGHT);

        campo.textProperty().addListener((obs, anterior, nuevo) -> {
            if (actualizando) return;
            manual = true;
            try {
                valorManual = leer(nuevo);
            } catch (IllegalArgumentException e) {
                // Permite terminar de escribir. Guardar valida y explica el dato incorrecto.
                return;
            }
            alCambiar.run();
        });
        campo.setOnAction(e -> {
            try { confirmar(); }
            catch (IllegalArgumentException error) {
                Errores.mostrar("Revise el importe", error);
                campo.requestFocus();
            }
        });
        campo.focusedProperty().addListener((obs, anterior, enfocado) -> {
            if (!enfocado) {
                try { confirmar(); }
                catch (IllegalArgumentException ignored) { /* Se informa al guardar o pulsar Enter. */ }
            }
        });
    }

    public double resolver(double automatico) {
        double valor = redondear(manual ? valorManual : automatico);
        indicador.setText(formato(valor));
        if (!manual) escribir(valor);
        return valor;
    }

    public void cargarGuardado(double valor) {
        manual = true;
        valorManual = redondear(valor);
        indicador.setText(formato(valorManual));
        escribir(valorManual);
    }

    public void restablecer() {
        manual = false;
    }

    public static double porcentaje(double base, int porcentaje) {
        return BigDecimal.valueOf(base).multiply(BigDecimal.valueOf(porcentaje))
                .movePointLeft(2).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public void confirmar() {
        if (campo.getText() == null || campo.getText().isBlank()) {
            manual = false;
        } else {
            double valor = leer(campo.getText());
            if (manual) valorManual = valor;
            escribir(valor);
        }
        alCambiar.run();
    }

    private double leer(String texto) {
        String valor = texto == null ? "" : texto.strip().replace(',', '.');
        if (!valor.matches("(?:[0-9]+(?:\\.[0-9]{0,2})?|\\.[0-9]{1,2})")) {
            throw new IllegalArgumentException(
                    "Ingrese un importe numérico no negativo, con hasta 2 decimales, en " + nombre + ".");
        }
        double numero;
        try { numero = new BigDecimal(valor).doubleValue(); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Revise el importe de " + nombre + "."); }
        if (!Double.isFinite(numero)) throw new IllegalArgumentException("El importe de " + nombre + " es demasiado grande.");
        return redondear(numero);
    }

    private void escribir(double valor) {
        actualizando = true;
        try { campo.setText(formato(valor)); }
        finally { actualizando = false; }
    }

    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static String formato(double valor) {
        return String.format(Locale.ROOT, "%.2f", valor);
    }
}
