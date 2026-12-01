package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.eesppj.sistemareportesapp.dao.EncargosDAO;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.EncargoImportes;
import org.eesppj.sistemareportesapp.service.EncargoAvisos;
import org.eesppj.sistemareportesapp.ui.EditorLateral;
import java.sql.SQLException;
import java.time.LocalDate;

public class EncargoGastoController {
    @FXML private ComboBox<EncargoGasto.Tipo> cbRegistro;
    @FXML private ComboBox<String> cbComprobante,cbNaturaleza;
    @FXML private ComboBox<EncargosDAO.ProveedorEncargo> cbProveedor;
    @FXML private VBox boxComprobante,boxObservaciones;
    @FXML private Label lblDescripcion,lblError,lblDisponible,lblMonto;
    @FXML private TextField txtNumero,txtProveedor,txtProveedorDocumento,txtGravada,txtIgv,txtMonto,txtSituacion,txtTipoGasto;
    @FXML private TextArea txtDescripcion,txtObservaciones;
    @FXML private DatePicker dpFecha,dpRegistro;
    @FXML private Button btnGuardar;
    private EncargosDAO dao;private EncargoRendicion rendicion;private EncargoGasto editando;private Runnable terminado;
    @FXML public void initialize() {
        cbRegistro.getItems().setAll(EncargoGasto.Tipo.values());cbComprobante.getItems().setAll(EncargosDAO.COMPROBANTES);cbNaturaleza.getItems().setAll("FÍSICO","ELECTRÓNICO");cbNaturaleza.setValue("ELECTRÓNICO");cbComprobante.setValue("Boleta de Venta");
        dpFecha.setValue(LocalDate.now());dpRegistro.setValue(LocalDate.now());txtGravada.setText("0.00");txtIgv.setText("0.00");txtSituacion.setText("RENDIDO");
        cbRegistro.valueProperty().addListener((o,a,b)->alternar());cbRegistro.setValue(EncargoGasto.Tipo.COMPROBANTE);
        txtGravada.textProperty().addListener((o,a,b)->calcular());txtIgv.textProperty().addListener((o,a,b)->calcular());
        cbProveedor.valueProperty().addListener((o,a,p)->{if(p!=null){txtProveedor.setText(p.nombre());txtProveedorDocumento.setText(p.documento());}});
    }
    private void alternar() {
        boolean dj=cbRegistro.getValue()==EncargoGasto.Tipo.DJ;boxComprobante.setVisible(!dj);boxComprobante.setManaged(!dj);boxObservaciones.setVisible(dj);boxObservaciones.setManaged(dj);txtObservaciones.setDisable(!dj);lblDescripcion.setText(dj?"Concepto *":"Descripción *");lblMonto.setText(dj?"Monto de la declaración jurada *":"Importe total (operación gravada + IGV)");txtMonto.setEditable(dj);
        if(!dj)calcular();else txtMonto.setText("0.00");disponible();
    }
    private void calcular(){if(cbRegistro.getValue()==EncargoGasto.Tipo.COMPROBANTE)try{txtMonto.setText(EncargoImportes.numero(EncargoImportes.leer(txtGravada.getText())+EncargoImportes.leer(txtIgv.getText())));}catch(IllegalArgumentException e){txtMonto.clear();}}
    private void disponible(){if(rendicion!=null){long anterior=editando==null?0:editando.importe();long djAnterior=editando!=null&&editando.tipo()==EncargoGasto.Tipo.DJ?editando.importe():0;lblDisponible.setText("Saldo para este gasto: "+EncargoImportes.soles(rendicion.saldo()+anterior)+"\nReferencia DJ (10 %): "+EncargoImportes.soles(rendicion.limiteDJ())+" · Acumulado sin este gasto: "+EncargoImportes.soles(rendicion.totalDJ()-djAnterior)+"\nSuperar el 10 % muestra una advertencia, pero permite guardar.");}}
    public void configurar(EncargosDAO dao,EncargoRendicion r,EncargoGasto g,Runnable terminado) throws SQLException {
        this.dao=dao;this.rendicion=r;this.editando=g;this.terminado=terminado;cbProveedor.getItems().setAll(dao.proveedores());
        if(g!=null){cbRegistro.setValue(g.tipo());cbComprobante.setValue(g.comprobante());cbNaturaleza.setValue(g.naturaleza());txtNumero.setText(g.numero());txtProveedor.setText(g.proveedor());txtProveedorDocumento.setText(g.proveedorDocumento());dpFecha.setValue(g.fecha());dpRegistro.setValue(g.fechaRegistro());txtDescripcion.setText(g.descripcion());txtObservaciones.setText(g.observaciones());txtGravada.setText(EncargoImportes.numero(g.gravada()));txtIgv.setText(EncargoImportes.numero(g.igv()));txtMonto.setText(EncargoImportes.numero(g.importe()));txtSituacion.setText(g.situacion());btnGuardar.setText("Guardar cambios");}
        if(g!=null){txtTipoGasto.setText(g.tipoGasto());}
        disponible();
    }
    @FXML private void guardar() {
        try {
            boolean dj=cbRegistro.getValue()==EncargoGasto.Tipo.DJ;
            EncargoGasto g=new EncargoGasto(editando==null?0:editando.id(),rendicion.encargo().id(),cbRegistro.getValue(),dj?"":cbComprobante.getValue(),dj?"":cbNaturaleza.getValue(),dj?"":txtNumero.getText(),dpFecha.getValue(),dpRegistro.getValue(),dj?"":txtProveedorDocumento.getText(),dj?"":txtProveedor.getText(),txtDescripcion.getText(),dj?0:EncargoImportes.leer(txtGravada.getText()),dj?0:EncargoImportes.leer(txtIgv.getText()),EncargoImportes.leer(txtMonto.getText()),dj?txtObservaciones.getText():"",txtSituacion.getText(),txtTipoGasto.getText());
            dao.guardarGasto(g);
            EncargoRendicion actualizado=dao.rendicion(g.encargoId());
            terminado.run();
            if(dj)EncargoAvisos.informar(btnGuardar,actualizado);
        }catch(Exception e){lblError.setText(e.getMessage());}
    }
    @FXML private void cancelar(){EditorLateral.cerrar(btnGuardar);}
}
