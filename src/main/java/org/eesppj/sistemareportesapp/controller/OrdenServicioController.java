package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Apariencia;
import org.eesppj.sistemareportesapp.ui.ImporteEditable;
import org.eesppj.sistemareportesapp.ui.Dialogos;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.eesppj.sistemareportesapp.dao.CreditoPresupuestarioDAO;
import org.eesppj.sistemareportesapp.dao.OrdenServicioDAO;
import org.eesppj.sistemareportesapp.model.CreditoPresupuestario;
import org.eesppj.sistemareportesapp.model.FilaOrdenServicio;
import org.eesppj.sistemareportesapp.model.FilaPresupuesto;
import org.eesppj.sistemareportesapp.model.OrdenServicioData;
import org.eesppj.sistemareportesapp.model.Proveedor;

import java.awt.Desktop;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

public class OrdenServicioController implements Initializable, VistaModulo {
    @FXML private ComboBox<org.eesppj.sistemareportesapp.model.Periodo> cmbPeriodo;


    @FXML private VBox rootPane;
    @FXML private TextField txtNroOrdenSiguiente;
    @FXML private DatePicker dpFecha;
    @FXML private DatePicker dpFechaEmision;
    @FXML private TextField txtRuc, txtSenores, txtDireccion, txtTelefono, txtReferencia, txtCiudad;

    @FXML private TableView<FilaOrdenServicio> tablaServicios;
    @FXML private TableColumn<FilaOrdenServicio, String> colCodigo, colUniMed, colDesc;
    @FXML private TableColumn<FilaOrdenServicio, Double> colTotal;

    @FXML private TableView<FilaPresupuesto> tablaPresupuesto;
    @FXML private TableColumn<FilaPresupuesto, String> colMnemonico, colCadena, colFfRb;
    @FXML private TableColumn<FilaPresupuesto, CreditoPresupuestario> colClasif;
    @FXML private TableColumn<FilaPresupuesto, Double> colMonto;

    @FXML private ComboBox<String> cmbTipoComprobante, cmbRetencion, cmbTipoEmision;
    @FXML private ComboBox<String> cmbPpd;
    @FXML private TextField txtNumeroComprobante;
    @FXML private HBox boxRetencion;
    @FXML private Label lblSubTotal, lblValorVenta, lblImpuestoNombre, lblImpuestoValor, lblTotalGeneral;

    private ImporteEditable valorVentaEditable, impuestoEditable, totalEditable;

    private final CreditoPresupuestarioDAO presupuestoDAO = new CreditoPresupuestarioDAO();
    private final OrdenServicioDAO ordenServicioDAO = new OrdenServicioDAO();

    private ObservableList<FilaOrdenServicio> listaServicios = FXCollections.observableArrayList(
            f -> new javafx.beans.Observable[] { f.codigoProperty(), f.unidadMedidaProperty(), f.descripcionProperty(), f.totalProperty() });
    private ObservableList<FilaPresupuesto> listaPresupuesto = FXCollections.observableArrayList();
    private ObservableList<CreditoPresupuestario> listaCreditos = FXCollections.observableArrayList();
    private Proveedor proveedorActual = new Proveedor();

    /** Si es null, estamos generando una orden NUEVA. Si tiene valor, estamos EDITANDO esa orden (mismo número). */
    private Integer ordenEnEdicionId = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        dpFecha.setValue(LocalDate.now());
        dpFecha.setEditable(false);

        forzarMayusculas(txtRuc, txtSenores, txtDireccion, txtTelefono, txtReferencia);

        // Búsqueda directa con Enter en RUC
        txtRuc.setOnAction(e -> buscarProveedor(null));

        // Configuración Comprobantes y Retención
        cmbTipoComprobante.setItems(FXCollections.observableArrayList("FACTURA", "BOLETA", "TICKET", "RECIBO_POR_HONORARIOS"));
        cmbTipoComprobante.setValue("FACTURA");
        cmbTipoComprobante.setTooltip(new Tooltip("FACTURA: valores sin IGV; se añade 18%. BOLETA/TICKET: ingrese el importe final del comprobante, sin IGV adicional. Honorarios: SI aplica retención del 8%; NO no aplica retención."));

        cmbPpd.setItems(FXCollections.observableArrayList("SI", "NO"));
        cmbPpd.setValue("NO");

        cmbRetencion.setItems(FXCollections.observableArrayList("SI", "NO"));
        cmbRetencion.setValue("SI");
        boxRetencion.setVisible(false);
        boxRetencion.managedProperty().bind(boxRetencion.visibleProperty());

        // Configuración Tipo de Emisión
        cmbTipoEmision.setItems(FXCollections.observableArrayList("ELECTRÓNICO", "FÍSICO"));
        cmbTipoEmision.setValue("ELECTRÓNICO");

        cmbTipoComprobante.valueProperty().addListener((obs, oldVal, newVal) -> {
            boxRetencion.setVisible("RECIBO_POR_HONORARIOS".equals(newVal));
            restablecerImportesManuales();
            recalcularTotalesGenerales();
        });

        cmbRetencion.valueProperty().addListener((obs, oldVal, newVal) -> { restablecerImportesManuales(); recalcularTotalesGenerales(); });

        listaCreditos.setAll(presupuestoDAO.obtenerTodos());

        configurarTablaServicios();
        configurarTablaPresupuesto();

        tablaServicios.setItems(listaServicios);
        Tablas.preparar(tablaServicios);
        Tablas.preparar(tablaPresupuesto);
        tablaPresupuesto.setItems(listaPresupuesto);

        valorVentaEditable = new ImporteEditable(lblValorVenta, "Valor de venta", this::recalcularTotalesGenerales);
        impuestoEditable = new ImporteEditable(lblImpuestoValor, "IGV o retención", this::recalcularTotalesGenerales);
        totalEditable = new ImporteEditable(lblTotalGeneral, "TOTAL", this::recalcularTotalesGenerales);
        TextField campoTotal = (TextField) lblTotalGeneral.getGraphic();
        campoTotal.setPrefWidth(260);
        campoTotal.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        listaServicios.addListener((javafx.collections.ListChangeListener<FilaOrdenServicio>) cambio -> {
            restablecerImportesManuales();
            recalcularTotalesGenerales();
        });

        org.eesppj.sistemareportesapp.ui.SelectorPeriodo.preparar(cmbPeriodo, ordenServicioDAO::seleccionarPeriodo, this::limpiarFormularioCompleto);
        limpiarFormularioCompleto();
    }

    private void actualizarNumeroOrdenSiguiente() {
        if (txtNroOrdenSiguiente != null) {
            int nroSig = ordenServicioDAO.obtenerSiguienteNumeroOrden();
            txtNroOrdenSiguiente.setText(String.format("%04d", nroSig));
        }
    }

    // ================== MODO EDICIÓN: BUSCAR Y CARGAR ORDEN EXISTENTE ==================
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
            controller.setTitulo("Buscar Orden de Servicio a Editar");
            controller.cargarDatos(ordenServicioDAO.obtenerResumenes());

            Stage modalStage = new Stage();
            modalStage.setTitle("Editar Orden de Servicio");
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.setScene(new Scene(root));
            Apariencia.aplicar(modalStage.getScene());
            modalStage.showAndWait();

            Integer idSeleccionado = controller.getIdSeleccionado();
            if (idSeleccionado != null) {
                cargarOrdenParaEditar(idSeleccionado);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir el buscador de órdenes: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /** Precarga el formulario con los datos de una orden ya guardada y entra en modo edición. */
    private void cargarOrdenParaEditar(int ordenId) {
        OrdenServicioData data = ordenServicioDAO.obtenerPorId(ordenId);
        if (data == null) {
            mostrarAlerta("Error", "No se pudo encontrar la Orden de Servicio N° " + String.format("%04d", ordenId) + ".", Alert.AlertType.ERROR);
            return;
        }

        this.ordenEnEdicionId = ordenId;

        proveedorActual = data.proveedor != null ? data.proveedor : new Proveedor();
        txtRuc.setText(proveedorActual.getRuc() != null ? proveedorActual.getRuc() : "");
        txtSenores.setText(proveedorActual.getSenores() != null ? proveedorActual.getSenores() : "");
        txtDireccion.setText(proveedorActual.getDireccion() != null ? proveedorActual.getDireccion() : "");
        if (txtCiudad != null) txtCiudad.setText(proveedorActual.getCiudad() != null ? proveedorActual.getCiudad() : "");
        txtTelefono.setText(proveedorActual.getTelefono() != null ? proveedorActual.getTelefono() : "");

        txtReferencia.setText(data.referencia != null ? data.referencia : "");
        if (data.fecha != null) {
            try { dpFecha.setValue(LocalDate.parse(data.fecha)); } catch (Exception ignored) {}
        }
        if (data.tipoComprobante != null) cmbTipoComprobante.setValue(data.tipoComprobante);
        boxRetencion.setVisible("RECIBO_POR_HONORARIOS".equals(data.tipoComprobante));
        cmbRetencion.setValue(data.aplicaRetencion == 1 ? "SI" : "NO");
        if (txtNumeroComprobante != null) txtNumeroComprobante.setText(data.numeroComprobante != null ? data.numeroComprobante : "");
        if (cmbTipoEmision != null && data.tipoEmision != null) cmbTipoEmision.setValue(data.tipoEmision);
        if (dpFechaEmision != null && data.fechaEmision != null && !data.fechaEmision.isEmpty()) {
            try { dpFechaEmision.setValue(LocalDate.parse(data.fechaEmision)); } catch (Exception ignored) {}
        }
        if (cmbPpd != null && data.ppd != null) cmbPpd.setValue(data.ppd);

        listaServicios.setAll(data.detalles != null ? data.detalles : new ArrayList<>());
        if (listaServicios.isEmpty()) agregarFilaServicio(null);

        if (txtNroOrdenSiguiente != null) {
            txtNroOrdenSiguiente.setText(String.format("%04d", ordenId));
            txtNroOrdenSiguiente.setDisable(true);
        }

        inicializarFilasPresupuesto();
        data.clasificadoresGasto.forEach((fila, guardado) -> {
            if (fila >= 0 && fila < listaPresupuesto.size()) {
                CreditoPresupuestario seleccionado = listaCreditos.stream()
                        .filter(c -> c.getClasificador().equals(guardado.getClasificador()))
                        .findFirst().orElse(guardado);
                listaPresupuesto.get(fila).setClasificador(seleccionado);
            }
        });
        valorVentaEditable.cargarGuardado(data.subTotal);
        impuestoEditable.cargarGuardado(data.impuesto);
        totalEditable.cargarGuardado(data.total);
        recalcularTotalesGenerales();

        mostrarAlerta("Modo Edición",
                "Editando Orden de Servicio N° " + String.format("%04d", ordenId) + ".\n\n" +
                        (data.clasificadoresGasto.isEmpty()
                                ? "Esta orden no tiene un clasificador guardado. Selecciónelo en la afectación presupuestal antes de guardar."
                                : "Se recuperaron los clasificadores de gasto guardados."),
                Alert.AlertType.INFORMATION);
    }

    @FXML
    void buscarProveedor(ActionEvent event) {
        try {
            URL fxmlLocation = getClass().getResource("/org/eesppj/sistemareportesapp/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getResource("/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getClassLoader().getResource("org/eesppj/sistemareportesapp/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getClassLoader().getResource("buscador_proveedor.fxml");

            if (fxmlLocation == null) {
                mostrarAlerta("Error", "No se encontró el archivo buscador_proveedor.fxml en resources.", Alert.AlertType.ERROR);
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent root = loader.load();
            BuscadorProveedorController controller = loader.getController();
            controller.setTextoInicialBusqueda(txtRuc.getText());

            Stage modalStage = new Stage();
            modalStage.setTitle("Buscador y Registro de Proveedor");
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.setScene(new Scene(root));
            Apariencia.aplicar(modalStage.getScene());
            modalStage.showAndWait();

            Proveedor seleccionado = controller.getProveedorSeleccionado();
            if (seleccionado != null) {
                proveedorActual = seleccionado;
                txtRuc.setText(seleccionado.getRuc());
                txtSenores.setText(seleccionado.getSenores());
                txtDireccion.setText(seleccionado.getDireccion() != null ? seleccionado.getDireccion() : "");
                txtTelefono.setText(seleccionado.getTelefono() != null ? seleccionado.getTelefono() : "");
                if (txtCiudad != null) {
                    txtCiudad.setText(seleccionado.getCiudad() != null && !seleccionado.getCiudad().trim().isEmpty()
                            ? seleccionado.getCiudad()
                            : "Puno / San Román / Juliaca");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir el buscador de proveedores: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void configurarTablaServicios() {
        colCodigo.setCellValueFactory(cellData -> cellData.getValue().codigoProperty());
        colCodigo.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colCodigo.setOnEditCommit(e -> e.getRowValue().setCodigo(e.getNewValue()));

        colUniMed.setCellValueFactory(cellData -> cellData.getValue().unidadMedidaProperty());
        // Opcional: Si también quieres forzar mayúsculas visualmente al teclear la unidad de medida, pon "true" aquí adentro
        colUniMed.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colUniMed.setOnEditCommit(e -> e.getRowValue().setUnidadMedida(e.getNewValue().toUpperCase()));

        colDesc.setCellValueFactory(cellData -> cellData.getValue().descripcionProperty());
        // --- CAMBIO AQUÍ: Pasamos 'true' para forzar mayúsculas en la descripción ---
        colDesc.setCellFactory(tc -> new CeldaTextoAutoCommit<>(true));
        colDesc.setOnEditCommit(e -> e.getRowValue().setDescripcion(e.getNewValue().toUpperCase()));

        colTotal.setCellValueFactory(cellData -> cellData.getValue().totalProperty());
        colTotal.setCellFactory(tc -> new CeldaNumeroAutoCommit<>());
        colTotal.setOnEditCommit(e -> {
            e.getRowValue().setTotal(e.getNewValue());
            recalcularTotalesGenerales();
        });
    }

    @FXML void agregarFilaServicio(ActionEvent event) {
        EdicionTablas.confirmar(tablaServicios, tablaPresupuesto);
        listaServicios.add(new FilaOrdenServicio());
    }

    @FXML void eliminarFilaServicio(ActionEvent event) {
        EdicionTablas.confirmar(tablaServicios, tablaPresupuesto);
        FilaOrdenServicio seleccionada = tablaServicios.getSelectionModel().getSelectedItem();
        if (seleccionada != null) {
            listaServicios.remove(seleccionada);
            recalcularTotalesGenerales();
        }
    }

    private void configurarTablaPresupuesto() {
        colMnemonico.setCellValueFactory(cellData -> cellData.getValue().mnemonicoProperty());
        colCadena.setCellValueFactory(cellData -> cellData.getValue().cadenaFuncionalProperty());
        colFfRb.setCellValueFactory(cellData -> cellData.getValue().ffRbProperty());

        // --- CÓDIGO ACTUALIZADO: Llama al buscador blindado ---
        colClasif.setCellValueFactory(cellData -> cellData.getValue().clasificadorProperty());
        colClasif.setCellFactory(tc -> crearBuscadorPresupuesto(listaCreditos));

        // Lógica de Autorellenado para la Fila 1
        colClasif.setOnEditCommit(e -> {
            FilaPresupuesto fila = e.getRowValue();
            fila.setClasificador(e.getNewValue());
            if (e.getNewValue() != null && (fila.getFfRb() == null || fila.getFfRb().isEmpty())) {
                fila.setMnemonico("-");
                fila.setCadenaFuncional("-");
                fila.setFfRb("2/09.");
            }
        });

        colMonto.setCellValueFactory(cellData -> cellData.getValue().montoProperty());
        colMonto.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || getIndex() > 0) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });
    }

    private void inicializarFilasPresupuesto() {
        listaPresupuesto.clear();
        for (int i = 0; i < 3; i++) {
            listaPresupuesto.add(new FilaPresupuesto());
        }
    }

    private void restablecerImportesManuales() {
        if (valorVentaEditable != null) valorVentaEditable.restablecer();
        if (impuestoEditable != null) impuestoEditable.restablecer();
        if (totalEditable != null) totalEditable.restablecer();
    }

    private void recalcularTotalesGenerales() {
        double sumaFilas = 0.0;
        for (FilaOrdenServicio fila : listaServicios) {
            if (fila.getTotal() != null) sumaFilas += fila.getTotal();
        }

        double impuesto = 0.0;
        String tipo = cmbTipoComprobante.getValue();

        if ("FACTURA".equals(tipo)) {
            lblImpuestoNombre.setText("I.G.V. 18% :");
            impuesto = ImporteEditable.porcentaje(sumaFilas, 18);
        } else if ("BOLETA".equals(tipo) || "TICKET".equals(tipo)) {
            lblImpuestoNombre.setText("IGV no adicional:");
            impuesto = 0.0;
        } else if ("RECIBO_POR_HONORARIOS".equals(tipo)) {
            lblImpuestoNombre.setText("4TA. CAT. 8% :");
            if ("SI".equals(cmbRetencion.getValue())) {
                impuesto = ImporteEditable.porcentaje(sumaFilas, 8);
            } else {
                impuesto = 0.0;
            }
        }

        // Honorarios conserva la presentación neto + retención = importe del recibo.
        double baseAutomatica = "RECIBO_POR_HONORARIOS".equals(tipo) ? sumaFilas - impuesto : sumaFilas;
        double subTotal = valorVentaEditable == null ? baseAutomatica : valorVentaEditable.resolver(baseAutomatica);
        if ("FACTURA".equals(tipo)) impuesto = ImporteEditable.porcentaje(subTotal, 18);
        impuesto = impuestoEditable == null ? impuesto : impuestoEditable.resolver(impuesto);
        double totalGeneral = subTotal + impuesto;
        // El TOTAL manual se conserva aunque no coincida con Valor de venta + IGV.
        if (totalEditable != null) totalGeneral = totalEditable.resolver(totalGeneral);

        lblSubTotal.setText(String.format("%.2f", subTotal));
        lblValorVenta.setText(String.format("%.2f", subTotal));
        lblImpuestoValor.setText(String.format("%.2f", impuesto));
        lblTotalGeneral.setText(String.format("%.2f", totalGeneral));

        if (!listaPresupuesto.isEmpty()) {
            FilaPresupuesto primera = listaPresupuesto.get(0);
            primera.setMonto(totalGeneral > 0 ? totalGeneral : null);
            if (totalGeneral > 0 && (primera.getFfRb() == null || primera.getFfRb().isEmpty())) {
                primera.setMnemonico("-");
                primera.setCadenaFuncional("-");
                primera.setFfRb("2/09.");
            } else if (totalGeneral == 0) {
                primera.setMnemonico("");
                primera.setCadenaFuncional("");
                primera.setFfRb("");
                primera.setClasificador(null);
            }
        }
    }

    @FXML
    void generarYGuardarOrden(ActionEvent event) {
        try { generarYGuardarOrdenValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("Revise los datos del documento", e); }
    }

    private void generarYGuardarOrdenValidado(ActionEvent event) {
        org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(txtRuc.getText());
        if (dpFecha.getValue() == null) throw new IllegalArgumentException("Seleccione la fecha de la orden.");
        EdicionTablas.confirmar(tablaServicios, tablaPresupuesto);
        valorVentaEditable.confirmar();
        impuestoEditable.confirmar();
        totalEditable.confirmar();

        int nroOrdenManual;
        try {
            nroOrdenManual = Integer.parseInt(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNroOrdenSiguiente.getText()));
        } catch (NumberFormatException e) {
            mostrarAlerta("Error", "El número de orden debe ser un valor numérico (Ej: 0015).", Alert.AlertType.WARNING);
            return;
        }

        boolean esEdicion = (ordenEnEdicionId != null);

        // Validar duplicados si es una orden nueva
        if (!esEdicion) {
            // Usa ordenCompraDAO u ordenServicioDAO según corresponda
            if (ordenServicioDAO.obtenerPorId(nroOrdenManual) != null) {
                mostrarAlerta("Número Duplicado", "La Orden N° " + String.format("%04d", nroOrdenManual) + " ya existe. Elija otro número.", Alert.AlertType.WARNING);
                return;
            }
        }
        if (org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtRuc.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtSenores.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDireccion.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()).isEmpty()) {
            mostrarAlerta("Atención", "Los datos del proveedor son obligatorios, está omitiendo alguno de los siguientes campos: \nRUC, SEÑOR. DIRECCIÓN. CIUDAD", Alert.AlertType.WARNING);
            return;
        }

        String referencia = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtReferencia.getText()).toUpperCase();
        if (referencia.isEmpty()) {
            mostrarAlerta("Atención", "El campo Referencia es obligatorio.", Alert.AlertType.WARNING);
            return;
        }


        if (listaServicios.isEmpty()) { // <-- AQUÍ USAMOS listaServicios
            mostrarAlerta("Atención", "Debe agregar al menos un servicio en la tabla.", Alert.AlertType.WARNING);
            return;
        }

        for (FilaOrdenServicio fila : listaServicios) { // <-- AQUÍ USAMOS listaServicios
            String desc = fila.getDescripcion();
            Double total = fila.getTotal();

            // Verificar que la Descripción no esté vacía
            if (desc == null || desc.trim().isEmpty()) {
                mostrarAlerta("Atención", "Se encontró una fila sin descripción.\n\nTODOS LOS SERVICIOS DEBEN TENER DESCRIPCIÓN.", Alert.AlertType.WARNING);
                return;
            }

            // Verificar que no falte Código ni Unidad de Medida
            if (fila.getCodigo() == null || fila.getCodigo().trim().isEmpty() ||
                    fila.getUnidadMedida() == null || fila.getUnidadMedida().trim().isEmpty()) {
                mostrarAlerta("Atención", "Debe llenar el Código y Uni. Med. para el servicio:\n" + desc, Alert.AlertType.WARNING);
                return;
            }

            // Verificar Valor Total
            if (total == null || total <= 0) {
                mostrarAlerta("Atención", "Falta ingresar el Valor Total S/ para el servicio:\n" + desc + "\n\nTODOS LOS SERVICIOS DEBEN TENER VALOR TOTAL.", Alert.AlertType.WARNING);
                return;
            }
        }

        // Como ya revisamos todo listaServicios y está perfecto, ahora sí creamos filasValidas
        // para que la base de datos y el PDF que están más abajo la puedan usar sin marcar error.
        List<FilaOrdenServicio> filasValidas = new ArrayList<>(listaServicios);

        FilaPresupuesto primeraFila = listaPresupuesto.get(0);
        if (primeraFila.getMonto() != null && primeraFila.getMonto() > 0 && primeraFila.getClasificador() == null) {
            mostrarAlerta("Atención", "Debe seleccionar un 'Clasif. Gasto' en la afectación presupuestal.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirmacion = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle(esEdicion ? "Confirmar Edición" : "Confirmar Generación");
        confirmacion.setHeaderText(esEdicion
                ? "¿Está seguro de guardar los cambios de la Orden de Servicio N° " + txtNroOrdenSiguiente.getText() + "?\nEsto reemplazará el PDF existente."
                : "¿Está seguro de generar la Orden de Servicio N° " + txtNroOrdenSiguiente.getText() + "?");
        confirmacion.setContentText("Monto Total: S/ " + lblTotalGeneral.getText());

        Optional<ButtonType> resultadoConf = confirmacion.showAndWait();
        if (resultadoConf.isEmpty() || resultadoConf.get() != ButtonType.OK) {
            return;
        }

        proveedorActual.setRuc(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtRuc.getText()));
        proveedorActual.setSenores(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtSenores.getText()).toUpperCase());
        proveedorActual.setDireccion(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDireccion.getText()).toUpperCase());
        proveedorActual.setCiudad(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()));
        proveedorActual.setTelefono(org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtTelefono.getText()));

        String fecha = dpFecha.getValue().toString();
        String tipoComprobante = cmbTipoComprobante.getValue();
        int aplicaRetencion = "SI".equals(cmbRetencion.getValue()) ? 1 : 0;
        String numeroComprobante = txtNumeroComprobante.getText() != null ? org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNumeroComprobante.getText()) : "";
        String tipoEmision = cmbTipoEmision.getValue();
        String fechaEmision = (dpFechaEmision.getValue() != null) ? dpFechaEmision.getValue().toString() : "";

        String ppd = cmbPpd.getValue() != null ? cmbPpd.getValue() : "NO";

        double subTot = Double.parseDouble(lblSubTotal.getText().replace(",", "."));
        double impuestoVal = Double.parseDouble(lblImpuestoValor.getText().replace(",", "."));
        double totalGen = Double.parseDouble(lblTotalGeneral.getText().replace(",", "."));
        String impuestoNombre = lblImpuestoNombre.getText();

        int nroOrden;
        if (esEdicion) {
            boolean exito = ordenServicioDAO.actualizarOrdenServicio(
                    ordenEnEdicionId, proveedorActual, referencia, fecha, tipoComprobante, aplicaRetencion, numeroComprobante, tipoEmision, fechaEmision, ppd, subTot, impuestoVal, totalGen, filasValidas, listaPresupuesto);
            nroOrden = exito ? ordenEnEdicionId : -1;
        } else {
            nroOrden = ordenServicioDAO.guardarOrdenServicio(
                    nroOrdenManual, proveedorActual, referencia, fecha, tipoComprobante, aplicaRetencion, numeroComprobante, tipoEmision, fechaEmision, ppd, subTot, impuestoVal, totalGen, filasValidas, listaPresupuesto);
        }

        if (nroOrden > 0) {
            try {
                InputStream reporteStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/orden_servicio.jrxml");
                if (reporteStream == null) reporteStream = getClass().getResourceAsStream("/orden_servicio.jrxml");
                if (reporteStream == null) throw new RuntimeException("No se encontró orden_servicio.jrxml");

                JasperReport jasperReport = JasperCompileManager.compileReport(reporteStream);
                Map<String, Object> parametros = new HashMap<>();

                try {
                    BufferedImage bufferedImage = null;
                    InputStream imgStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/images/logo_eesppj.png");
                    if (imgStream == null) imgStream = getClass().getResourceAsStream("/images/logo_eesppj.png");
                    if (imgStream == null) imgStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/logo_eesppj.png");
                    if (imgStream == null) imgStream = getClass().getResourceAsStream("/logo_eesppj.png");

                    if (imgStream != null) {
                        bufferedImage = ImageIO.read(imgStream);
                    } else {
                        File f1 = new File("src/main/resources/org/eesppj/sistemareportesapp/images/logo_eesppj.png");
                        File f2 = new File("src/main/resources/images/logo_eesppj.png");
                        File f3 = new File("src/main/resources/org/eesppj/sistemareportesapp/logo_eesppj.png");
                        File f4 = new File("src/main/resources/logo_eesppj.png");
                        File f5 = new File("logo_eesppj.png");

                        if (f1.exists()) bufferedImage = ImageIO.read(f1);
                        else if (f2.exists()) bufferedImage = ImageIO.read(f2);
                        else if (f3.exists()) bufferedImage = ImageIO.read(f3);
                        else if (f4.exists()) bufferedImage = ImageIO.read(f4);
                        else if (f5.exists()) bufferedImage = ImageIO.read(f5);
                    }

                    if (bufferedImage != null) {
                        parametros.put("LOGO_PATH", bufferedImage);
                    }
                } catch (Exception ignored) {}

                String tituloPdf = String.format("%04d", nroOrden);
                if ("SI".equals(ppd)) {
                    tituloPdf += " - PPD";
                }

                parametros.put("NRO_ORDEN", tituloPdf);
                String[] partesFecha = fecha.split("-");
                parametros.put("ANIO", partesFecha[0]);
                parametros.put("MES", partesFecha[1]);
                parametros.put("DIA", partesFecha[2]);

                parametros.put("SENORES", proveedorActual.getSenores());
                parametros.put("DIRECCION", proveedorActual.getDireccion());
                parametros.put("CIUDAD", org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()));
                parametros.put("RUC", proveedorActual.getRuc());
                parametros.put("TELEFONO", proveedorActual.getTelefono() != null ? proveedorActual.getTelefono() : "");
                parametros.put("REFERENCIA", referencia);

                parametros.put("SUB_TOTAL", subTot);
                parametros.put("IMPUESTO_VALOR", impuestoVal);
                parametros.put("TOTAL", totalGen);
                parametros.put("IMPUESTO_NOMBRE", impuestoNombre);

                for (int i = 0; i < 3; i++) {
                    FilaPresupuesto fp = listaPresupuesto.get(i);
                    parametros.put("P_MNE_" + (i+1), fp.getMnemonico());
                    parametros.put("P_CAD_" + (i+1), fp.getCadenaFuncional());
                    parametros.put("P_FF_" + (i+1), fp.getFfRb());
                    parametros.put("P_CLA_" + (i+1), fp.getClasificador() != null ? fp.getClasificador().getClasificador() : "");
                    parametros.put("P_MON_" + (i+1), fp.getMonto() != null ? fp.getMonto() : null);
                }

                JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(filasValidas);
                JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametros, dataSource);

                // =========================================================================
                // CREACIÓN AUTOMÁTICA DE CARPETAS
                // =========================================================================
                File directorio = org.eesppj.sistemareportesapp.service.RutasPeriodo.pdf(ordenServicioDAO.periodoId()).resolve("Orden_Servicio").toFile();
                if (!directorio.exists()) {
                    directorio.mkdirs();
                }

                String nombreArchivo = directorio.toPath().resolve("Orden_Servicio_N" + nroOrden + ".pdf").toString();
                File archivoPDFAnterior = new File(nombreArchivo);
                if (esEdicion && archivoPDFAnterior.exists()) {
                    archivoPDFAnterior.delete();
                }
                JasperExportManager.exportReportToPdfFile(jasperPrint, nombreArchivo);
                File archivoPDF = new File(nombreArchivo);

                mostrarVentanaOpcionesExito(nroOrden, archivoPDF, esEdicion);

            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta("Error PDF", "La orden se guardó en BD, pero falló el PDF: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        } else {
            mostrarAlerta("Error", "Error al guardar en la base de datos.", Alert.AlertType.ERROR);
        }
    }

    private void mostrarVentanaOpcionesExito(int nroOrden, File archivoPDF, boolean esEdicion) {
        Alert alert = Dialogos.alerta(Alert.AlertType.INFORMATION);
        alert.setTitle(esEdicion ? "Orden de Servicio Actualizada" : "Orden de Servicio Generada");
        alert.setHeaderText("¡Orden N° " + String.format("%04d", nroOrden) + (esEdicion ? " actualizada exitosamente!" : " generada exitosamente!"));
        alert.setContentText("¿Qué desea hacer a continuación?");

        ButtonType btnVerPdf = new ButtonType("Ver / Imprimir PDF");
        ButtonType btnNuevo = new ButtonType("Generar Nuevo");
        ButtonType btnPrincipal = new ButtonType("Menú Principal");

        alert.getButtonTypes().setAll(btnVerPdf, btnNuevo, btnPrincipal);

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent()) {
            if (res.get() == btnVerPdf) {
                try {
                    if (archivoPDF.exists() && Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(archivoPDF);
                    }
                } catch (Exception ex) {
                    mostrarAlerta("Error", "No se pudo abrir el PDF: " + ex.getMessage(), Alert.AlertType.ERROR);
                }
                limpiarFormularioCompleto();
            } else if (res.get() == btnPrincipal) {
                regresarAlMenuPrincipal(null);
            } else {
                limpiarFormularioCompleto();
            }
        } else {
            limpiarFormularioCompleto();
        }
    }

    private void limpiarFormularioCompleto() {
        restablecerImportesManuales();
        ordenEnEdicionId = null;
        proveedorActual = new Proveedor();
        txtRuc.clear();
        txtSenores.clear();
        txtDireccion.clear();
        txtTelefono.clear();
        txtReferencia.clear();
        if (txtCiudad != null) txtCiudad.setText("Puno / San Román / Juliaca");

        if (txtNumeroComprobante != null) txtNumeroComprobante.clear();
        if (cmbTipoEmision != null) cmbTipoEmision.setValue("ELECTRÓNICO");
        if (dpFechaEmision != null) dpFechaEmision.setValue(null);
        if (cmbPpd != null) cmbPpd.setValue("NO");

        if (txtNroOrdenSiguiente != null) {
            txtNroOrdenSiguiente.setDisable(false);
        }

        listaServicios.clear();
        agregarFilaServicio(null);

        inicializarFilasPresupuesto();
        recalcularTotalesGenerales();
        actualizarNumeroOrdenSiguiente();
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

    // ================== BUSCADOR DE PRESUPUESTO A PRUEBA DE REBOTES ==================
    private TableCell<FilaPresupuesto, CreditoPresupuestario> crearBuscadorPresupuesto(ObservableList<CreditoPresupuestario> creditos) {
        return new EdicionTablas.Sugerencias<>(creditos);
    }

    // ================= CLASES AUTO-COMMIT ON FOCUS LOSS =================
    public static class CeldaTextoAutoCommit<T> extends EdicionTablas.Texto<T> {
        public CeldaTextoAutoCommit() { super(); }
        public CeldaTextoAutoCommit(boolean mayusculas) { super(mayusculas); }
    }

    public static class CeldaNumeroAutoCommit<T> extends EdicionTablas.Numero<T> { }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    @Override public void alSalir() { limpiarFormularioCompleto(); }

    private void forzarMayusculas(TextField... campos) {
        for (TextField campo : campos) {
            if (campo != null) {
                campo.setTextFormatter(new TextFormatter<>(change -> {
                    change.setText(change.getText().toUpperCase());
                    return change;
                }));
            }
        }
    }
}
