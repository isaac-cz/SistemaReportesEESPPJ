package org.eesppj.sistemareportesapp.ui;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.*;
import org.eesppj.sistemareportesapp.model.BienPatrimonial;
import java.util.*;
/** Selección de todos los bienes de la oficina, independiente del filtro/página del inventario. */
public final class SeleccionPatrimonial extends VBox {
    private record Fila(BienPatrimonial bien,BooleanProperty marcada) { }
    private final List<Fila> filas;
    public SeleccionPatrimonial(List<BienPatrimonial> bienes,boolean todos) {
        super(8);filas=bienes.stream().map(b->new Fila(b,new SimpleBooleanProperty(todos))).toList();
        Label resumen=new Label();Runnable contar=()->resumen.setText(seleccionados().size()+" de "+filas.size()+" bienes seleccionados");
        filas.forEach(f->f.marcada().addListener((o,a,b)->contar.run()));contar.run();
        Button marcar=new Button("Marcar todos"),desmarcar=new Button("Desmarcar todos");
        marcar.setOnAction(e->marcarTodos());desmarcar.setOnAction(e->filas.forEach(f->f.marcada().set(false)));
        TableView<Fila> tabla=new TableView<>(FXCollections.observableArrayList(filas));tabla.setEditable(true);tabla.setPrefHeight(255);tabla.setMinHeight(180);
        TableColumn<Fila,Boolean> check=new TableColumn<>("Incluir");check.setMinWidth(65);check.setPrefWidth(65);check.setMaxWidth(80);check.setCellValueFactory(v->v.getValue().marcada());check.setCellFactory(CheckBoxTableCell.forTableColumn(check));check.setSortable(false);
        TableColumn<Fila,String> codigo=new TableColumn<>("Código patrimonial");codigo.setMinWidth(165);codigo.setPrefWidth(165);codigo.setCellValueFactory(v->new SimpleStringProperty(v.getValue().bien().codigo()));codigo.setEditable(false);
        TableColumn<Fila,String> detalle=new TableColumn<>("Denominación");detalle.setMinWidth(220);detalle.setPrefWidth(450);detalle.setCellValueFactory(v->new SimpleStringProperty(v.getValue().bien().denominacion()));detalle.setEditable(false);
        tabla.getColumns().add(check);tabla.getColumns().add(codigo);tabla.getColumns().add(detalle);tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);Tablas.preparar(tabla);
        getChildren().addAll(new HBox(10,marcar,desmarcar,resumen),tabla);VBox.setVgrow(tabla,Priority.ALWAYS);
    }
    public List<BienPatrimonial> seleccionados(){return filas.stream().filter(f->f.marcada().get()).map(Fila::bien).toList();}
    public void marcarTodos(){filas.forEach(f->f.marcada().set(true));}
}
