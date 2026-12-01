package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Apariencia;
import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.ArchivosGenerados;
import org.eesppj.sistemareportesapp.ui.ResultadoPecosas;
import org.eesppj.sistemareportesapp.ui.EdicionTablas;
import org.eesppj.sistemareportesapp.ui.Navegacion;
import org.eesppj.sistemareportesapp.ui.Tablas;
import org.eesppj.sistemareportesapp.ui.VistaModulo;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import javafx.scene.control.TextFormatter;
import org.eesppj.sistemareportesapp.dao.ArticuloDAO;
import org.eesppj.sistemareportesapp.dao.PersonalDAO;
import org.eesppj.sistemareportesapp.dao.ReporteDAO;
import org.eesppj.sistemareportesapp.model.Articulo;
import org.eesppj.sistemareportesapp.model.FilaReporte;
import org.eesppj.sistemareportesapp.model.Personal;
import org.eesppj.sistemareportesapp.model.ReporteData;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

import javax.imageio.ImageIO;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import javafx.scene.control.cell.CheckBoxListCell;
import javafx.beans.property.SimpleBooleanProperty;

public class ReporteController implements Initializable, VistaModulo {
    @FXML private ComboBox<org.eesppj.sistemareportesapp.model.Periodo> cmbPeriodo;


    @FXML private VBox rootPane;

    // 1. CAMBIADO: De Label a TextField
    @FXML private TextField txtNroReporteSiguiente;

    @FXML private TextField txtDni, txtEntregarA, txtCentroCosto, txtJustificacion;
    @FXML private ComboBox<String> cmbDestino;
    @FXML private DatePicker dpFecha;

    @FXML private TableView<FilaReporte> tablaDetalles;
    @FXML private TableColumn<FilaReporte, Number> colNumero;
    @FXML private TableColumn<FilaReporte, String> colCantSolicitada;
    @FXML private TableColumn<FilaReporte, String> colUndMedida;
    @FXML private TableColumn<FilaReporte, Articulo> colDescripcion;
    @FXML private TableColumn<FilaReporte, String> colMarca;
    @FXML private TableColumn<FilaReporte, String> colCantDespachada;
    @FXML private TableColumn<FilaReporte, Double> colPrecioUnit;
    @FXML private TableColumn<FilaReporte, Double> colTotal;
    @FXML private TableColumn<FilaReporte, String> colDocFuente;

    private final PersonalDAO personalDAO = new PersonalDAO();
    private final ArticuloDAO articuloDAO = new ArticuloDAO();
    private final ReporteDAO reporteDAO = new ReporteDAO();

    private ObservableList<FilaReporte> listaFilas = FXCollections.observableArrayList();
    private ObservableList<Articulo> inventario = FXCollections.observableArrayList();
    private Personal personalActual = null;

    private Integer reporteEnEdicionId = null;

    private List<Personal> personalSeleccionadoMultiple = new ArrayList<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        dpFecha.setValue(LocalDate.now());
        dpFecha.setEditable(false);

        if (txtJustificacion != null) {
            txtJustificacion.setTextFormatter(new TextFormatter<>(change -> {
                change.setText(change.getText().toUpperCase());
                return change;
            }));
        }

        inventario.setAll(articuloDAO.obtenerTodos());
        txtDni.setOnAction(e -> buscarPersonalPorDocumento(txtDni.getText()));

        txtJustificacion.textProperty().addListener((obs, oldVal, newVal) -> {
            String texto = newVal != null ? newVal.toUpperCase() : "";
            for (FilaReporte fila : listaFilas) {
                fila.documentoFuenteProperty().set(texto);
            }
            // Actualización por propiedades; no recrear celdas mientras se confirma.
        });

        configurarColumnasTabla();
        tablaDetalles.setItems(listaFilas);
        Tablas.preparar(tablaDetalles);
        org.eesppj.sistemareportesapp.ui.SelectorPeriodo.preparar(cmbPeriodo, reporteDAO::seleccionarPeriodo, this::limpiarFormularioCompleto);
        limpiarFormularioCompleto();
    }

    private void actualizarNumeroReporteSiguiente() {
        if (txtNroReporteSiguiente != null) {
            int nroSig = reporteDAO.obtenerSiguienteNumeroReporte();
            txtNroReporteSiguiente.setText(String.format("%04d", nroSig));
        }
    }

    @FXML
    void abrirBuscadorEditar(ActionEvent event) {
        try {
            URL fxmlLocation = getClass().getResource("/org/eesppj/sistemareportesapp/buscador_ordenes.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getResource("/buscador_ordenes.fxml");
            if (fxmlLocation == null) {
                mostrarAlerta("Error", "No se encontró el archivo buscador_ordenes.fxml.", Alert.AlertType.ERROR);
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent root = loader.load();
            BuscadorOrdenesController controller = loader.getController();
            controller.setTitulo("Buscar Pedido de Salida (PECOSA) a Editar");
            controller.configurarParaPecosa();
            controller.cargarDatos(reporteDAO.obtenerResumenes());

            Stage modalStage = new Stage();
            modalStage.setTitle("Editar Pedido de Salida");
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.setScene(new Scene(root));
            Apariencia.aplicar(modalStage.getScene());
            modalStage.showAndWait();

            Integer idSeleccionado = controller.getIdSeleccionado();
            if (idSeleccionado != null) {
                cargarReporteParaEditar(idSeleccionado);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir el buscador de pedidos de salida: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void cargarReporteParaEditar(int reporteId) {
        ReporteData data = reporteDAO.obtenerPorId(reporteId);
        if (data == null) {
            mostrarAlerta("Error", "No se pudo encontrar el Pedido de Salida N° " + String.format("%04d", reporteId) + ".", Alert.AlertType.ERROR);
            return;
        }

        this.reporteEnEdicionId = reporteId;
        this.personalActual = null;
        if (txtDni != null) txtDni.clear();

        if (data.entregarA != null && !data.entregarA.trim().isEmpty()) {
            Personal encontrado = personalDAO.obtenerTodos().stream()
                    .filter(p -> p.getNombresApellidos() != null && p.getNombresApellidos().equalsIgnoreCase(data.entregarA.trim()))
                    .findFirst().orElse(null);

            if (encontrado != null) {
                this.personalActual = encontrado;
                if (txtDni != null) txtDni.setText(encontrado.getDni() != null ? encontrado.getDni() : "");
            }
        }

        txtEntregarA.setText(data.entregarA != null ? data.entregarA : "");
        txtCentroCosto.setText(data.centroCosto != null ? data.centroCosto : "");
        txtJustificacion.setText(data.justificacion != null ? data.justificacion : "");

        cmbDestino.getItems().clear();
        if (data.destino != null && !data.destino.trim().isEmpty()) cmbDestino.getItems().add(data.destino);
        if (data.centroCosto != null && !data.centroCosto.equals(data.destino)) cmbDestino.getItems().add(data.centroCosto);
        cmbDestino.getSelectionModel().selectFirst();

        if (data.fecha != null) {
            try { dpFecha.setValue(LocalDate.parse(data.fecha)); } catch (Exception ignored) {}
        }

        listaFilas.setAll(data.detalles != null ? data.detalles : new ArrayList<>());
        if (listaFilas.isEmpty()) agregarFila(null);

        recalcularNumeracion();

        // 2. BLOQUEO: Desactivar la caja de texto al editar para evitar conflictos
        if (txtNroReporteSiguiente != null) {
            txtNroReporteSiguiente.setText(String.format("%04d", reporteId));
            txtNroReporteSiguiente.setDisable(true);
        }

        mostrarAlerta("Modo Edición",
                "Editando Pedido de Salida (PECOSA) N° " + String.format("%04d", reporteId) + ".",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    void buscarPersonal(ActionEvent event) {
        try {
            URL fxmlLocation = getClass().getResource("/org/eesppj/sistemareportesapp/buscador_personal.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getResource("/buscador_personal.fxml");

            if (fxmlLocation == null) {
                mostrarAlerta("Error", "No se encontró el archivo buscador_personal.fxml.", Alert.AlertType.ERROR);
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent root = loader.load();
            BuscadorPersonalController controller = loader.getController();
            controller.setTextoInicial(txtDni.getText());

            Stage modalStage = new Stage();
            modalStage.setTitle("Búsqueda y Selección de Personal");
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.setScene(new Scene(root));
            Apariencia.aplicar(modalStage.getScene());
            modalStage.showAndWait();

            Personal seleccionado = controller.getPersonalSeleccionado();
            if (seleccionado != null) {
                asignarPersonal(seleccionado);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir el buscador de personal: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    @FXML
    void abrirBuscadorMultiplePersonal(ActionEvent event) {
        Dialog<ButtonType> dialog = Dialogos.dialogo();
        dialog.setTitle("Selección Múltiple");
        dialog.setHeaderText("Seleccione al personal adicional que recibirá esta PECOSA");

        ListView<Personal> listView = new ListView<>();
        ObservableList<Personal> todoPersonal = FXCollections.observableArrayList(personalDAO.obtenerTodos());
        listView.setItems(todoPersonal);

        listView.setCellFactory(CheckBoxListCell.forListView(personal -> {
            SimpleBooleanProperty observable = new SimpleBooleanProperty();
            observable.set(personalSeleccionadoMultiple.stream().anyMatch(p -> p.getId() == personal.getId()));

            observable.addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected) {
                    if (personalSeleccionadoMultiple.stream().noneMatch(p -> p.getId() == personal.getId())) {
                        personalSeleccionadoMultiple.add(personal);
                    }
                } else {
                    personalSeleccionadoMultiple.removeIf(p -> p.getId() == personal.getId());
                }
            });
            return observable;
        }));

        dialog.getDialogPane().setContent(listView);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait();

        if (!personalSeleccionadoMultiple.isEmpty()) {
            mostrarAlerta("Destinatarios Añadidos", "Se han programado " + personalSeleccionadoMultiple.size() + " destinatarios adicionales.", Alert.AlertType.INFORMATION);
        }
    }

    private void buscarPersonalPorDocumento(String doc) {
        if (doc == null || doc.trim().isEmpty()) return;
        try { org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(doc); }
        catch (IllegalArgumentException e) { mostrarAlerta("Revise el DNI", e.getMessage(), Alert.AlertType.WARNING); return; }
        List<Personal> todos = personalDAO.obtenerTodos();
        Personal encontrado = todos.stream()
                .filter(p -> p.getDni() != null && p.getDni().trim().equalsIgnoreCase(doc.trim()))
                .findFirst().orElse(null);

        if (encontrado != null) {
            asignarPersonal(encontrado);
        } else {
            buscarPersonal(null);
        }
    }

    private void asignarPersonal(Personal p) {
        this.personalActual = p;
        txtDni.setText(p.getDni() != null ? p.getDni() : "");
        txtEntregarA.setText(p.getNombresApellidos());
        txtCentroCosto.setText(p.getCentroCostoOficina() != null ? p.getCentroCostoOficina() : "");

        cmbDestino.getItems().clear();
        if (p.getCentroCostoOficina() != null) cmbDestino.getItems().add(p.getCentroCostoOficina());
        cmbDestino.getItems().add(p.getNombresApellidos());
        cmbDestino.getSelectionModel().selectFirst();
    }

    private void configurarColumnasTabla() {
        colNumero.setCellValueFactory(cellData -> cellData.getValue().numeroProperty());
        colUndMedida.setCellValueFactory(cellData -> cellData.getValue().unidadMedidaProperty());

        colDescripcion.setCellValueFactory(cellData -> cellData.getValue().articuloProperty());
        colDescripcion.setCellFactory(tc -> new EdicionTablas.Sugerencias<>(inventario));

        colDescripcion.setOnEditCommit(event -> {
            FilaReporte fila = event.getRowValue();
            Articulo seleccionado = event.getNewValue();
            fila.setArticulo(seleccionado);

            if (seleccionado != null) {
                fila.setUnidadMedida(seleccionado.getUnidadMedida());
                fila.setMarca(seleccionado.getMarca() != null ? seleccionado.getMarca() : "");
                fila.setPrecioUnitario(seleccionado.getPrecioUnitario());
                recalcularTotal(fila);
            } else {
                fila.setUnidadMedida("");
                fila.setMarca("");
                fila.setPrecioUnitario(null);
                fila.setTotal(null);
            }
        });

        colCantSolicitada.setCellValueFactory(cellData -> cellData.getValue().cantidadSolicitadaProperty());
        colCantSolicitada.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colCantSolicitada.setOnEditCommit(event -> {
            FilaReporte fila = event.getRowValue();
            String nuevaCantidad = event.getNewValue();

            fila.cantidadSolicitadaProperty().set(nuevaCantidad);
            fila.cantidadDespachadaProperty().set(nuevaCantidad);

            recalcularTotal(fila);
            // Actualización por propiedades; no recrear celdas mientras se confirma.
        });

        colCantDespachada.setCellValueFactory(cellData -> cellData.getValue().cantidadDespachadaProperty());
        colCantDespachada.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colCantDespachada.setOnEditCommit(event -> {
            event.getRowValue().cantidadDespachadaProperty().set(event.getNewValue());
            recalcularTotal(event.getRowValue());
            // Actualización por propiedades; no recrear celdas mientras se confirma.
        });

        colMarca.setCellValueFactory(cellData -> cellData.getValue().marcaProperty());
        colMarca.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colMarca.setOnEditCommit(event -> event.getRowValue().setMarca(event.getNewValue()));

        colDocFuente.setCellValueFactory(cellData -> cellData.getValue().documentoFuenteProperty());
        colDocFuente.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colDocFuente.setOnEditCommit(event -> event.getRowValue().documentoFuenteProperty().set(event.getNewValue()));

        colPrecioUnit.setCellValueFactory(cellData -> cellData.getValue().precioUnitarioProperty());
        colPrecioUnit.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        colTotal.setCellValueFactory(cellData -> cellData.getValue().totalProperty());
        colTotal.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });
    }

    @FXML
    void agregarFila(ActionEvent event) {
        EdicionTablas.confirmar(tablaDetalles);
        FilaReporte nuevaFila = new FilaReporte(listaFilas.size() + 1);
        String justificacionActual = txtJustificacion.getText() != null ? txtJustificacion.getText().toUpperCase() : "";
        nuevaFila.documentoFuenteProperty().set(justificacionActual);
        listaFilas.add(nuevaFila);
    }

    @FXML
    void eliminarFila(ActionEvent event) {
        EdicionTablas.confirmar(tablaDetalles);
        FilaReporte seleccionada = tablaDetalles.getSelectionModel().getSelectedItem();
        if (seleccionada != null) {
            listaFilas.remove(seleccionada);
            recalcularNumeracion();
        }
    }

    private void recalcularNumeracion() {
        int index = 1;
        for (FilaReporte fila : listaFilas) {
            fila.numeroProperty().set(index++);
        }
    }

    private void recalcularTotal(FilaReporte fila) {
        String cantStr = (fila.getCantidadDespachada() != null && !fila.getCantidadDespachada().isEmpty()) ?
                fila.getCantidadDespachada() :
                fila.cantidadSolicitadaProperty().get();

        double cantidadNumerica = evaluarFraccion(cantStr);
        Double precio = fila.precioUnitarioProperty().get();

        if (precio != null && cantidadNumerica > 0) {
            fila.setTotal(cantidadNumerica * precio);
        } else {
            fila.setTotal(null);
        }
    }

    private double evaluarFraccion(String valor) {
        if (valor == null || valor.trim().isEmpty()) return 0.0;
        try {
            if (valor.contains("/")) {
                String[] partes = valor.split("/");
                return Double.parseDouble(partes[0].trim()) / Double.parseDouble(partes[1].trim());
            }
            return Double.parseDouble(valor.trim().replace(",", "."));
        } catch (Exception e) {
            return 0.0;
        }
    }

    @FXML
    void generarYGuardar(ActionEvent event) {
        try { generarYGuardarValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("Revise los datos del documento", e); }
    }

    private void generarYGuardarValidado(ActionEvent event) {
        if (!org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDni.getText()).isEmpty())
            org.eesppj.sistemareportesapp.util.ValidacionDatos.dni(txtDni.getText());
        EdicionTablas.confirmar(tablaDetalles);
        int nroReporteManual;
        try {
            nroReporteManual = Integer.parseInt(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNroReporteSiguiente.getText()));
        } catch (NumberFormatException e) {
            mostrarAlerta("Error", "El número de PECOSA debe ser numérico.", Alert.AlertType.WARNING);
            return;
        }

        if (org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtEntregarA.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtJustificacion.getText()).isEmpty()) {
            mostrarAlerta("Validación", "Por favor ingrese a quién se entrega y escriba una justificación.", Alert.AlertType.WARNING);
            return;
        }

        var filasCompletas = listaFilas.stream().filter(f -> f.getArticulo() != null).collect(Collectors.toList());
        if (filasCompletas.isEmpty()) {
            mostrarAlerta("Validación", "Debe agregar al menos un artículo válido en la tabla.", Alert.AlertType.WARNING);
            return;
        }

        // --- VALIDACIÓN DE CANTIDAD SOLICITADA ---
        List<String> articulosSinCantidad = new ArrayList<>();

        for (FilaReporte fila : filasCompletas) {
            String cant = fila.cantidadSolicitadaProperty().get();
            String nombreArticulo = fila.getArticulo().getDescripcion();

            // Extraemos la marca
            String marca = fila.marcaProperty().get();
            String detalleArticulo = nombreArticulo + (marca != null && !marca.trim().isEmpty() ? " - " + marca.trim() : "");

            // Verificamos si está vacío o si es menor o igual a cero
            if (cant == null || cant.trim().isEmpty()) {
                articulosSinCantidad.add("• " + detalleArticulo);
            } else {
                double valorCant = evaluarFraccion(cant);
                if (valorCant <= 0) {
                    articulosSinCantidad.add("• " + detalleArticulo + " (Debe ser mayor a 0)");
                }
            }
        }

        // Si la lista de errores no está vacía, mostramos todos los artículos juntos y detenemos la generación
        if (!articulosSinCantidad.isEmpty()) {
            String mensaje = "Falta ingresar una cantidad válida para los siguientes artículos:\n\n"
                    + String.join("\n", articulosSinCantidad);
            mostrarAlerta("Validación", mensaje, Alert.AlertType.WARNING);
            return;
        }
        // ---------------------------------------------------------

        boolean esEdicion = reporteEnEdicionId != null;

        // 1. CONSOLIDAR DESTINATARIOS (Principal + Múltiples) sin duplicados
        List<Personal> destinatariosFinales = new ArrayList<>();
        Personal principal = new Personal();
        principal.setNombresApellidos(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtEntregarA.getText()));
        principal.setCentroCostoOficina(txtCentroCosto.getText() != null ? org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCentroCosto.getText()) : "");
        destinatariosFinales.add(principal);

        if (!esEdicion) {
            for (Personal pMulti : personalSeleccionadoMultiple) {
                if (destinatariosFinales.stream().noneMatch(p -> p.getNombresApellidos().equalsIgnoreCase(pMulti.getNombresApellidos()))) {
                    destinatariosFinales.add(pMulti);
                }
            }
        }
        int cantidadPecosas = destinatariosFinales.size();

        // 2. VALIDACIÓN DE STOCK GLOBAL
        List<String> erroresStock = new ArrayList<>();
        Map<Integer, Double> cantidadesYaDescontadas = new HashMap<>();

        if (esEdicion) {
            ReporteData dataAnterior = reporteDAO.obtenerPorId(reporteEnEdicionId);
            if (dataAnterior != null && dataAnterior.detalles != null) {
                for (FilaReporte filaVieja : dataAnterior.detalles) {
                    if (filaVieja.getArticulo() == null) continue;
                    String cantStr = (filaVieja.getCantidadDespachada() != null && !filaVieja.getCantidadDespachada().isEmpty())
                            ? filaVieja.getCantidadDespachada() : filaVieja.cantidadSolicitadaProperty().get();
                    cantidadesYaDescontadas.put(filaVieja.getArticulo().getId(), cantidadesYaDescontadas.getOrDefault(filaVieja.getArticulo().getId(), 0.0) + evaluarFraccion(cantStr));
                }
            }
        }

        for (FilaReporte fila : filasCompletas) {
            double cantRequerida = evaluarFraccion(fila.cantidadSolicitadaProperty().get());
            double cantTotalRequerida = cantRequerida * cantidadPecosas;

            Articulo artReal = articuloDAO.obtenerPorId(fila.getArticulo().getId());
            if (artReal != null) {
                double stockDisp = artReal.getStock() + cantidadesYaDescontadas.getOrDefault(artReal.getId(), 0.0);
                if (stockDisp < cantTotalRequerida) {
                    erroresStock.add("• " + artReal.getDescripcion() + "\n  (Req: " + cantTotalRequerida + " | Disp: " + stockDisp + ")");
                }
            }
        }

        if (!erroresStock.isEmpty()) {
            mostrarAlerta("Stock Insuficiente", "No hay stock para generar " + cantidadPecosas + " PECOSAS idénticas. Faltan:\n\n" + String.join("\n", erroresStock), Alert.AlertType.ERROR);
            return;
        }

        // 3. CONFIRMACIÓN Y BUCLE DE GENERACIÓN
        Alert confirmacion = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle(esEdicion ? "Confirmar Edición" : "Confirmar Generación Lote");
        confirmacion.setHeaderText(esEdicion ? "Actualizar PECOSA N° " + String.format("%04d", nroReporteManual) : "Se generarán " + cantidadPecosas + " PECOSAS a partir de la N° " + String.format("%04d", nroReporteManual));
        if (confirmacion.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        String fecha = dpFecha.getValue().toString();
        String just = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtJustificacion.getText());
        String destinoUI = cmbDestino.getValue() != null ? cmbDestino.getValue().trim() : "";

        int nroActual = nroReporteManual;
        int exitos = 0;
        File ultimoPdf = null;
        List<ResultadoPecosas.Pecosa> generadas = new ArrayList<>();

        // CAMBIO AQUÍ: Usamos un for clásico para saber quién es el primero (i == 0)
        for (int i = 0; i < destinatariosFinales.size(); i++) {
            Personal p = destinatariosFinales.get(i);

            // LÓGICA CORREGIDA PARA EL DESTINO
            String destPersona;
            if (i == 0 && !destinoUI.isEmpty()) {
                // El primer destinatario (el de la pantalla) respeta lo que se seleccionó en el ComboBox
                destPersona = destinoUI;
            } else {
                // Los destinatarios adicionales usan su propio Centro de Costo (o su nombre si no tienen)
                destPersona = (p.getCentroCostoOficina() != null && !p.getCentroCostoOficina().trim().isEmpty())
                        ? p.getCentroCostoOficina()
                        : p.getNombresApellidos();
            }

            int nroGenerado = esEdicion ? reporteDAO.actualizarReporteYAjustarStock(reporteEnEdicionId, p.getNombresApellidos(), p.getCentroCostoOficina(), destPersona, just, fecha, filasCompletas)
                    : reporteDAO.guardarReporteYDescontarStock(nroActual, p.getNombresApellidos(), p.getCentroCostoOficina(), destPersona, just, fecha, filasCompletas);

            if (esEdicion && nroGenerado > 0) nroGenerado = reporteEnEdicionId;

            if (nroGenerado > 0) {
                ultimoPdf = generarPdf(nroGenerado, p.getNombresApellidos(), p.getCentroCostoOficina(), destPersona, just, fecha, filasCompletas, esEdicion);
                generadas.add(new ResultadoPecosas.Pecosa(nroGenerado, p.getNombresApellidos(), ultimoPdf));
                exitos++;
                nroActual++;
            }
        }

        if (exitos > 0) {
            if (esEdicion || cantidadPecosas == 1) {
                mostrarVentanaOpcionesExito(esEdicion ? reporteEnEdicionId : nroReporteManual, ultimoPdf, esEdicion);
            } else {
                ResultadoPecosas.crear(generadas, ArchivosGenerados::abrir).showAndWait();
                limpiarFormularioCompleto();
            }
        } else {
            mostrarAlerta("Error", "No se pudo generar la operación.", Alert.AlertType.ERROR);
        }
    }

    private void completarFilasVaciasPecosa(
            JasperPrint impresion, JasperReport plantilla) {

        JRBand detalle = plantilla.getDetailSection().getBands()[0];
        int altoFila = detalle.getHeight();

        int inicioTabla = plantilla.getTopMargin()
                + plantilla.getPageHeader().getHeight()
                + plantilla.getColumnHeader().getHeight();

        // Conserva el espacio original: 15 filas de 18 puntos.
        int limiteTabla = Math.min(
                inicioTabla + 15 * altoFila,
                plantilla.getPageHeight() - plantilla.getBottomMargin()
                        - plantilla.getPageFooter().getHeight()
        );

        for (JRPrintPage pagina : impresion.getPages()) {
            int siguienteFila = inicioTabla;

            // Obtiene dónde termina realmente el contenido de esta página.
            for (JRPrintElement elemento : pagina.getElements()) {
                if (elemento.getOrigin() != null
                        && elemento.getOrigin().getBandTypeValue()
                        == net.sf.jasperreports.engine.type.BandTypeEnum.DETAIL) {

                    siguienteFila = Math.max(
                            siguienteFila,
                            elemento.getY() + elemento.getHeight()
                    );
                }
            }

            // Completa únicamente el espacio libre con filas enteras.
            while (siguienteFila + altoFila <= limiteTabla) {
                for (JRElement columna : detalle.getElements()) {
                    if (!(columna instanceof JRTextField)) {
                        continue;
                    }

                    var celda =
                            new net.sf.jasperreports.engine.base.JRBasePrintRectangle(
                                    impresion.getDefaultStyleProvider()
                            );

                    celda.setX(plantilla.getLeftMargin() + columna.getX());
                    celda.setY(siguienteFila);
                    celda.setWidth(columna.getWidth());
                    celda.setHeight(altoFila);
                    celda.setMode(
                            net.sf.jasperreports.engine.type.ModeEnum.TRANSPARENT
                    );
                    celda.getLinePen().setLineWidth(0.5f);
                    celda.getLinePen().setLineColor(java.awt.Color.BLACK);

                    pagina.addElement(celda);
                }

                siguienteFila += altoFila;
            }
        }
    }

    private File generarPdf(int nroPecosa, String entregarA, String centro, String destino, String just, String fecha, List<FilaReporte> filas, boolean esEdicion) {
        try {
            // 1. Restauramos todas las rutas de búsqueda que tenías originalmente
            InputStream reporteStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/pecosa_horizontal.jrxml");
            if (reporteStream == null) reporteStream = getClass().getResourceAsStream("/pecosa_horizontal.jrxml");
            if (reporteStream == null) reporteStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/pedido_salida.jrxml");
            if (reporteStream == null) reporteStream = getClass().getResourceAsStream("/pedido_salida.jrxml");

            // 2. Seguro de vida para evitar el error "spec is null"
            if (reporteStream == null) {
                System.err.println("CRÍTICO: No se encontró el diseño del PDF (pedido_salida.jrxml) en la carpeta resources.");
                return null;
            }

            JasperReport jasperReport = JasperCompileManager.compileReport(reporteStream);
            Map<String, Object> parametros = new HashMap<>();

            // Búsqueda del logo
            try {
                InputStream imgStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/images/logo_eesppj.png");
                if (imgStream == null) imgStream = getClass().getResourceAsStream("/images/logo_eesppj.png");
                if (imgStream == null) imgStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/logo_eesppj.png");
                if (imgStream == null) imgStream = getClass().getResourceAsStream("/logo_eesppj.png");

                if (imgStream != null) parametros.put("LOGO_PATH", javax.imageio.ImageIO.read(imgStream));
            } catch (Exception ignored) {}

            parametros.put("entregarA", entregarA);
            parametros.put("centroCosto", centro);
            parametros.put("destino", destino);
            parametros.put("justificacion", just);
            String[] pf = fecha.split("-");
            parametros.put("fecha", pf[2] + "-" + pf[1] + "-" + pf[0]); // Formato DD-MM-YYYY
            parametros.put("lugar", "EESPPJ");
            parametros.put("numeroPecosa", String.format("%04d", nroPecosa));

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport,
                    parametros,
                    new JRBeanCollectionDataSource(filas)
            );

            completarFilasVaciasPecosa(jasperPrint, jasperReport);

            File directorio = org.eesppj.sistemareportesapp.service.RutasPeriodo.pdf(reporteDAO.periodoId()).resolve("PECOSA").toFile();
            if (!directorio.exists()) directorio.mkdirs();

            String nombreArchivo = directorio.toPath().resolve("Pedido_Salida_N" + nroPecosa + ".pdf").toString();
            File archivoPDF = new File(nombreArchivo);

            if (esEdicion && archivoPDF.exists()) {
                archivoPDF.delete();
            }

            JasperExportManager.exportReportToPdfFile(jasperPrint, nombreArchivo);

            return archivoPDF;
        } catch (Exception e) {
            System.err.println("Error al generar PDF para PECOSA " + nroPecosa + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private void mostrarAlertaStockInsuficiente(Articulo art, double stockDisp, double cantPedida) {
        Alert alert = Dialogos.alerta(Alert.AlertType.ERROR);
        alert.setTitle("Stock Insuficiente en Almacén");
        alert.setHeaderText("No hay existencias suficientes para realizar la salida");
        alert.setContentText(
                "• Artículo: " + art.getDescripcion() + "\n" +
                        "• Stock Disponible: " + String.format("%.2f", stockDisp) + " " + art.getUnidadMedida() + "\n" +
                        "• Cantidad Solicitada: " + String.format("%.2f", cantPedida) + "\n\n" +
                        "¿Qué desea hacer a continuación?"
        );

        ButtonType btnOrdenCompra = new ButtonType("🛒 Generar Orden de Compra");
        ButtonType btnIntentar = new ButtonType("🔄 Intentar de Nuevo");
        ButtonType btnMenu = new ButtonType("🏠 Menú Principal");

        alert.getButtonTypes().setAll(btnOrdenCompra, btnIntentar, btnMenu);

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent()) {
            if (res.get() == btnOrdenCompra) {
                irAOrdenDeCompra();
            } else if (res.get() == btnMenu) {
                regresarAlMenuPrincipal(null);
            }
        }
    }

    private void irAOrdenDeCompra() {
        if (Navegacion.abrir("generador-orden-compra.fxml", "Orden de compra")) return;
        try {
            Stage stage = (Stage) rootPane.getScene().getWindow();
            URL url = getClass().getResource("/org/eesppj/sistemareportesapp/generador-orden-compra.fxml");
            if (url == null) url = getClass().getResource("/generador-orden-compra.fxml");

            if (url != null) {
                Parent root = FXMLLoader.load(url);
                stage.setScene(new Scene(root));
                stage.setTitle("Sistema de Reportes - Generar Orden de Compra");
                stage.setMaximized(true);
                stage.show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir Orden de Compra: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void mostrarVentanaOpcionesExito(int nroPecosa, File archivoPDF, boolean esEdicion) {
        Alert alert = Dialogos.alerta(Alert.AlertType.INFORMATION);
        alert.setTitle(esEdicion ? "PECOSA Actualizada" : "PECOSA Generada");
        alert.setHeaderText("¡Comprobante N° " + String.format("%04d", nroPecosa) + (esEdicion ? " actualizado!" : " generado!"));
        alert.setContentText("¿Qué desea hacer a continuación?");

        ButtonType btnVerPdf = new ButtonType("Ver / Imprimir PDF");
        ButtonType btnNuevo = new ButtonType("Generar Nuevo");
        ButtonType btnCarpeta = new ButtonType("Mostrar en carpeta");

        alert.getButtonTypes().setAll(btnVerPdf, btnNuevo, btnCarpeta);
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent()) {
            if (res.get() == btnVerPdf) {
                try {
                    ArchivosGenerados.abrir(archivoPDF);
                } catch (Exception ex) {
                    mostrarAlerta("Error", "No se pudo abrir el PDF: " + ex.getMessage(), Alert.AlertType.ERROR);
                }
            } else if (res.get() == btnCarpeta) {
                try {
                    ArchivosGenerados.abrir(ArchivosGenerados.carpeta(archivoPDF));
                } catch (Exception ex) {
                    mostrarAlerta("Error", "No se pudo abrir la carpeta: " + ex.getMessage(), Alert.AlertType.ERROR);
                }
            }
        }
        limpiarFormularioCompleto();
    }

    private void limpiarFormularioCompleto() {
        reporteEnEdicionId = null;
        personalActual = null;
        personalSeleccionadoMultiple.clear();

        if (txtNroReporteSiguiente != null) txtNroReporteSiguiente.setDisable(false);
        if (txtDni != null) txtDni.clear();
        if (txtEntregarA != null) txtEntregarA.clear();
        if (txtCentroCosto != null) txtCentroCosto.clear();
        if (cmbDestino != null) cmbDestino.getItems().clear();
        if (txtJustificacion != null) txtJustificacion.clear();

        listaFilas.clear();
        agregarFila(null);

        inventario.setAll(articuloDAO.obtenerTodos());
        actualizarNumeroReporteSiguiente();
    }

    @FXML
    public void regresarAlMenuPrincipal(ActionEvent event) {
        try {
            limpiarFormularioCompleto();

            Stage stage = null;
            if (event != null && event.getSource() instanceof Node) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else if (rootPane != null && rootPane.getScene() != null) {
                stage = (Stage) rootPane.getScene().getWindow();
            }

            if (stage == null) return;

            if (Navegacion.dashboard()) return;

            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/hello-view.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/hello-view.fxml");

            if (menuUrl != null) {
                Parent rootMenu = FXMLLoader.load(menuUrl);
                Scene escenaActual = stage.getScene();
                if (escenaActual != null) {
                    escenaActual.setRoot(rootMenu);
                } else {
                    stage.setScene(new Scene(rootMenu));
                }
                stage.setTitle("Sistema de Reportes - Menú Principal");
                stage.setMaximized(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo volver al menú principal: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    @Override public void alSalir() { limpiarFormularioCompleto(); }

    public static class CeldaTextoAutoCommit<T> extends EdicionTablas.Texto<T> {
        public CeldaTextoAutoCommit() { super(); }
        public CeldaTextoAutoCommit(boolean mayusculas) { super(mayusculas); }
    }

    private void mostrarAlerta(String titulo, String contenido, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(contenido);
        alert.showAndWait();
    }
}
