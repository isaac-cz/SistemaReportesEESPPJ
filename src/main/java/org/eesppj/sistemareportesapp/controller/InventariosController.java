package org.eesppj.sistemareportesapp.controller;
import javafx.fxml.FXML;
import javafx.scene.control.TabPane;
import org.eesppj.sistemareportesapp.ui.*;
/** Tres inventarios independientes; Artículos es siempre la entrada desde el menú. */
public final class InventariosController implements Refrescable,VistaModulo {
    @FXML private TabPane inventarios;
    @FXML private InventarioController articulosController;
    @FXML private InventarioBandaController bandaController;
    @FXML private PatrimonioController patrimonioController;
    @FXML private void initialize() {
        inventarios.getSelectionModel().selectedIndexProperty().addListener((o,anterior,actual)->{
            salir(anterior.intValue());Navegacion.cerrarFormulario();
            if(actual.intValue()==1)bandaController.refrescar();
            if(actual.intValue()==2)patrimonioController.refrescar();
        });
    }
    private void salir(int indice) {
        switch(indice){case 0->articulosController.alSalir();case 1->bandaController.alSalir();case 2->patrimonioController.alSalir();default->{}}
    }
    @Override public void refrescar() { inventarios.getSelectionModel().selectFirst(); }
    @Override public void alSalir() {articulosController.alSalir();bandaController.alSalir();patrimonioController.alSalir();Navegacion.cerrarFormulario();}
}
