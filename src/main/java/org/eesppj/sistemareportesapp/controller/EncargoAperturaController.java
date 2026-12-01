package org.eesppj.sistemareportesapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.eesppj.sistemareportesapp.dao.EncargosDAO;
import org.eesppj.sistemareportesapp.model.*;
import org.eesppj.sistemareportesapp.service.EncargoImportes;
import org.eesppj.sistemareportesapp.service.EncargoAvisos;
import org.eesppj.sistemareportesapp.ui.EditorLateral;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.function.LongConsumer;

public class EncargoAperturaController {
    @FXML private ComboBox<Personal> cbResponsable;
    @FXML private TextField txtDni,txtCargo,txtOficina,txtActividad,txtMonto,txtDocumento;
    @FXML private DatePicker dpActividad,dpRendicion;
    @FXML private Label lblError;
    @FXML private Button btnGuardar;
    private EncargosDAO dao;private EncargoInterno editando;private LongConsumer terminado;
    @FXML public void initialize() {
        dpActividad.setValue(LocalDate.now());dpRendicion.setValue(LocalDate.now());
        cbResponsable.valueProperty().addListener((o,a,p)->{txtDni.setText(p==null?"":p.getDni());txtCargo.setText(p==null?"":p.getCentroCostoOficina());txtOficina.setText(p==null?"":p.getOficina());});
    }
    public void configurar(EncargosDAO dao,EncargoInterno e,LongConsumer terminado) throws SQLException {
        this.dao=dao;this.editando=e;this.terminado=terminado;cbResponsable.getItems().setAll(dao.personal());
        if(e!=null) {
            cbResponsable.getItems().removeIf(p->p.getId()==e.personalId());Personal historico=new Personal(e.personalId(),e.dni(),e.responsable(),e.cargo(),e.oficina());cbResponsable.getItems().add(0,historico);cbResponsable.setValue(historico);
            txtActividad.setText(e.actividad());txtMonto.setText(EncargoImportes.numero(e.recibido()));txtDocumento.setText(e.documento());dpActividad.setValue(e.fechaActividad());dpRendicion.setValue(e.fechaRendicion());btnGuardar.setText("Guardar cambios");
        }
        if(cbResponsable.getItems().isEmpty())lblError.setText("Registre primero al responsable, su DNI y cargo en el módulo Personal.");
    }
    @FXML private void guardar() {
        try {
            Personal p=cbResponsable.getValue();if(p==null)throw new IllegalArgumentException("Seleccione el responsable desde Personal.");
            long id=dao.guardarEncargo(editando==null?0:editando.id(),p.getId(),txtActividad.getText(),dpActividad.getValue(),EncargoImportes.leer(txtMonto.getText()),dpRendicion.getValue(),txtDocumento.getText());
            EncargoRendicion actualizado=dao.rendicion(id);
            terminado.accept(id);
            EncargoAvisos.informar(btnGuardar,actualizado);
        }catch(Exception e){lblError.setText(e.getMessage());}
    }
    @FXML private void cancelar(){EditorLateral.cerrar(btnGuardar);}
    @FXML private void completarOficina() {
        Personal p=cbResponsable.getValue();
        if(p==null){lblError.setText("Seleccione primero al responsable.");return;}
        TextInputDialog dialogo=new TextInputDialog(p.getOficina());
        dialogo.setTitle("Oficina del responsable");
        dialogo.setHeaderText(p.getNombresApellidos());
        dialogo.setContentText("Oficina (opcional):");
        dialogo.initOwner(btnGuardar.getScene().getWindow());
        dialogo.showAndWait().ifPresent(oficina -> {
            try { dao.actualizarOficina(p.getId(),oficina);p.setOficina(oficina.trim());txtOficina.setText(p.getOficina());lblError.setText(""); }
            catch(Exception e){lblError.setText(e.getMessage());}
        });
    }
}
