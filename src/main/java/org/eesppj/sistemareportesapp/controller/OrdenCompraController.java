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
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.eesppj.sistemareportesapp.dao.ArticuloDAO;
import org.eesppj.sistemareportesapp.dao.CreditoPresupuestarioDAO;
import org.eesppj.sistemareportesapp.dao.OrdenCompraDAO;
import org.eesppj.sistemareportesapp.dao.ProveedorDAO;
import org.eesppj.sistemareportesapp.model.Articulo;
import org.eesppj.sistemareportesapp.model.CreditoPresupuestario;
import org.eesppj.sistemareportesapp.model.FilaOrdenCompra;
import org.eesppj.sistemareportesapp.model.FilaPresupuesto;
import org.eesppj.sistemareportesapp.model.OrdenCompraData;
import org.eesppj.sistemareportesapp.model.OrdenResumen;
import org.eesppj.sistemareportesapp.model.Proveedor;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javafx.stage.FileChooser;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.FileInputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

public class OrdenCompraController implements Initializable, VistaModulo {
    @FXML private ComboBox<org.eesppj.sistemareportesapp.model.Periodo> cmbPeriodo;


    @FXML private VBox rootPane;
    @FXML private TextField txtNroOrdenSiguiente;
    @FXML private DatePicker dpFecha;
    @FXML private DatePicker dpFechaEmision;
    @FXML private TextField txtRuc, txtSenores, txtDireccion, txtCiudad, txtTelefono, txtConcepto;

    // --- TABLA DE ARTÍCULOS ---
    @FXML private TableView<FilaOrdenCompra> tablaArticulos;
    @FXML private TableColumn<FilaOrdenCompra, String> colCodArt, colCantArt, colUniMedArt, colMarcaArt;
    @FXML private TableColumn<FilaOrdenCompra, Articulo> colDescArt;
    @FXML private TableColumn<FilaOrdenCompra, Double> colUnitArt, colTotalArt;

    // --- TABLA DE PRESUPUESTO ---
    @FXML private TableView<FilaPresupuesto> tablaPresupuesto;
    @FXML private TableColumn<FilaPresupuesto, String> colMnemonico, colCadena, colFfRb;
    @FXML private TableColumn<FilaPresupuesto, CreditoPresupuestario> colClasif;
    @FXML private TableColumn<FilaPresupuesto, Double> colMonto;

    // --- TOTALES Y COMPROBANTE ---
    @FXML private ComboBox<String> cmbTipoComprobante;
    @FXML private TextField txtNumeroComprobante;
    @FXML private ComboBox<String> cmbTipoEmision;
    @FXML private Label lblSubTotal, lblValorVenta, lblIgv, lblTotalGeneral;

    private ImporteEditable valorVentaEditable, impuestoEditable, totalEditable;
    private boolean normalizandoArticulos;

    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private final ArticuloDAO articuloDAO = new ArticuloDAO();
    private final CreditoPresupuestarioDAO presupuestoDAO = new CreditoPresupuestarioDAO();
    private final OrdenCompraDAO ordenCompraDAO = new OrdenCompraDAO();

    private ObservableList<FilaOrdenCompra> listaArticulos = FXCollections.observableArrayList(
            f -> new javafx.beans.Observable[] { f.codigoProperty(), f.cantidadProperty(), f.unidadMedidaProperty(), f.articuloProperty(),
                    f.descripcionLibreProperty(), f.marcaProperty(), f.precioUnitarioProperty(), f.totalProperty() });
    private ObservableList<FilaPresupuesto> listaPresupuesto = FXCollections.observableArrayList();
    private ObservableList<CreditoPresupuestario> listaCreditos = FXCollections.observableArrayList();
    private ObservableList<Articulo> listaInventario = FXCollections.observableArrayList();
    private Proveedor proveedorActual = new Proveedor();

    /** Si es null, estamos generando una orden NUEVA. Si tiene valor, estamos EDITANDO esa orden (mismo número). */
    private Integer ordenEnEdicionId = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        dpFecha.setValue(LocalDate.now());
        dpFecha.setEditable(false);

        forzarMayusculas(txtRuc, txtSenores, txtDireccion, txtTelefono, txtConcepto);

        // Configuración Tipo de Comprobante (reemplaza al antiguo ¿Aplicar IGV?)
        cmbTipoComprobante.setItems(FXCollections.observableArrayList("BOLETA", "FACTURA", "TICKET"));
        cmbTipoComprobante.setValue("FACTURA");
        cmbTipoComprobante.setTooltip(new Tooltip("FACTURA: valores sin IGV; se añade 18%. BOLETA/TICKET: ingrese el importe final del comprobante, sin IGV adicional."));
        cmbTipoComprobante.valueProperty().addListener((obs, oldVal, newVal) -> { restablecerImportesManuales(); recalcularTotalesGenerales(); });

        // Configuración Tipo de Emisión
        cmbTipoEmision.setItems(FXCollections.observableArrayList("ELECTRÓNICO", "FÍSICO"));
        cmbTipoEmision.setValue("ELECTRÓNICO");

        // Búsqueda directa con Enter en RUC
        txtRuc.setOnAction(e -> buscarProveedor(null));

        listaCreditos.setAll(presupuestoDAO.obtenerTodos());
        listaInventario.setAll(articuloDAO.obtenerTodos());

        configurarTablaArticulos();
        configurarTablaPresupuesto();

        tablaArticulos.setItems(listaArticulos);
        Tablas.preparar(tablaArticulos);
        Tablas.preparar(tablaPresupuesto);
        tablaPresupuesto.setItems(listaPresupuesto);

        valorVentaEditable = new ImporteEditable(lblValorVenta, "Valor de venta", this::recalcularTotalesGenerales);
        impuestoEditable = new ImporteEditable(lblIgv, "IGV o retención", this::recalcularTotalesGenerales);
        totalEditable = new ImporteEditable(lblTotalGeneral, "TOTAL", this::recalcularTotalesGenerales);
        TextField campoTotal = (TextField) lblTotalGeneral.getGraphic();
        campoTotal.setPrefWidth(260);
        campoTotal.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        listaArticulos.addListener((javafx.collections.ListChangeListener<FilaOrdenCompra>) cambio -> {
            if (!normalizandoArticulos) restablecerImportesManuales();
            recalcularTotalesGenerales();
        });

        org.eesppj.sistemareportesapp.ui.SelectorPeriodo.preparar(cmbPeriodo, ordenCompraDAO::seleccionarPeriodo, this::limpiarFormularioCompleto);
        limpiarFormularioCompleto();
    }

    private void actualizarNumeroOrdenSiguiente() {
        if (txtNroOrdenSiguiente != null) {
            int nroSig = ordenCompraDAO.obtenerSiguienteNumeroOrden();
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
            controller.setTitulo("Buscar Orden de Compra a Editar");
            controller.cargarDatos(ordenCompraDAO.obtenerResumenes());

            Stage modalStage = new Stage();
            modalStage.setTitle("Editar Orden de Compra");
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
        OrdenCompraData data = ordenCompraDAO.obtenerPorId(ordenId);
        if (data == null) {
            mostrarAlerta("Error", "No se pudo encontrar la Orden de Compra N° " + String.format("%04d", ordenId) + ".", Alert.AlertType.ERROR);
            return;
        }

        this.ordenEnEdicionId = ordenId;

        proveedorActual = data.proveedor != null ? data.proveedor : new Proveedor();
        txtRuc.setText(proveedorActual.getRuc() != null ? proveedorActual.getRuc() : "");
        txtSenores.setText(proveedorActual.getSenores() != null ? proveedorActual.getSenores() : "");
        txtDireccion.setText(proveedorActual.getDireccion() != null ? proveedorActual.getDireccion() : "");
        if (txtCiudad != null) txtCiudad.setText(proveedorActual.getCiudad() != null ? proveedorActual.getCiudad() : "");
        txtTelefono.setText(proveedorActual.getTelefono() != null ? proveedorActual.getTelefono() : "");

        txtConcepto.setText(data.concepto != null ? data.concepto : "");
        if (data.fecha != null) {
            try { dpFecha.setValue(LocalDate.parse(data.fecha)); } catch (Exception ignored) {}
        }
        if (cmbTipoComprobante != null && data.tipoComprobante != null) cmbTipoComprobante.setValue(data.tipoComprobante);
        if (txtNumeroComprobante != null) txtNumeroComprobante.setText(data.numeroComprobante != null ? data.numeroComprobante : "");
        if (cmbTipoEmision != null && data.tipoEmision != null) cmbTipoEmision.setValue(data.tipoEmision);
        if (dpFechaEmision != null && data.fechaEmision != null && !data.fechaEmision.isEmpty()) {
            try { dpFechaEmision.setValue(LocalDate.parse(data.fechaEmision)); } catch (Exception ignored) {}
        }
        if (txtNroOrdenSiguiente != null) {
            txtNroOrdenSiguiente.setText(String.format("%04d", ordenId));
            txtNroOrdenSiguiente.setDisable(true);
        }

        listaArticulos.setAll(data.detalles != null ? data.detalles : new ArrayList<>());
        if (listaArticulos.isEmpty()) agregarFilaArticulo(null);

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
        impuestoEditable.cargarGuardado(data.igv);
        totalEditable.cargarGuardado(data.total);
        recalcularTotalesGenerales();

        mostrarAlerta("Modo Edición",
                "Editando Orden de Compra N° " + String.format("%04d", ordenId) + ".\n\n" +
                        (data.clasificadoresGasto.isEmpty()
                                ? "Esta orden no tiene un clasificador guardado. Selecciónelo en la afectación presupuestal antes de guardar."
                                : "Se recuperaron los clasificadores de gasto guardados."),
                Alert.AlertType.INFORMATION);
    }

    // ================== LOGICA DEL PROVEEDOR (MODAL IDÉNTICO A ORDEN DE SERVICIO) ==================
    @FXML
    void buscarProveedor(ActionEvent event) {
        try {
            URL fxmlLocation = getClass().getResource("/org/eesppj/sistemareportesapp/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getResource("/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getClassLoader().getResource("org/eesppj/sistemareportesapp/buscador_proveedor.fxml");
            if (fxmlLocation == null) fxmlLocation = getClass().getClassLoader().getResource("buscador_proveedor.fxml");

            if (fxmlLocation == null) {
                mostrarAlerta("Error", "No se encontró el archivo buscador_proveedor.fxml.", Alert.AlertType.ERROR);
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

    // ================== TABLA DE ARTÍCULOS ==================
    private void configurarTablaArticulos() {
        colCodArt.setCellValueFactory(cellData -> cellData.getValue().codigoProperty());
        colCodArt.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colCodArt.setOnEditCommit(e -> e.getRowValue().setCodigo(e.getNewValue()));

        colCantArt.setCellValueFactory(cellData -> cellData.getValue().cantidadProperty());
        colCantArt.setCellFactory(tc -> new CeldaTextoAutoCommit<>());
        colCantArt.setOnEditCommit(e -> {
            e.getRowValue().setCantidad(e.getNewValue());
            recalcularTotalFilaArticulo(e.getRowValue());
        });

        colUniMedArt.setCellValueFactory(cellData -> cellData.getValue().unidadMedidaProperty());
        // --- CAMBIO AQUÍ: Pasamos 'true' para forzar mayúsculas ---
        colUniMedArt.setCellFactory(tc -> new CeldaTextoAutoCommit<>(true));
        colUniMedArt.setOnEditCommit(e -> e.getRowValue().setUnidadMedida(e.getNewValue().toUpperCase()));

        // Buscador desplegable inteligente para Artículos (Jala ID de BD si existe)
        colDescArt.setCellValueFactory(cellData -> cellData.getValue().articuloProperty());
        colDescArt.setCellFactory(tc -> crearBuscadorArticulo(listaInventario));
        colDescArt.setOnEditCommit(e -> {
            FilaOrdenCompra fila = e.getRowValue();
            Articulo seleccionado = e.getNewValue();
            Articulo anterior = fila.getArticulo();
            if (seleccionado == null && anterior != null
                    && String.valueOf(anterior.getId()).equals(fila.getCodigo())) {
                fila.setCodigo(""); // Retirar únicamente el código autocompletado del artículo anterior.
            }
            fila.setArticulo(seleccionado);
            if (seleccionado != null) {
                fila.setArticulo(seleccionado); // ya jala la marca del artículo internamente
                fila.setCodigo(String.valueOf(seleccionado.getId())); // Jala ID de la BD
                fila.setUnidadMedida(seleccionado.getUnidadMedida());
                fila.setPrecioUnitario(seleccionado.getPrecioUnitario());
                fila.setDescripcionLibre("");
            }
            recalcularTotalFilaArticulo(fila);
            // Las propiedades observables actualizan las otras celdas sin cancelar la edición.
        });

        // Columna Marca: editable manualmente; opcional (vacío -> guion)
        colMarcaArt.setCellValueFactory(cellData -> cellData.getValue().marcaProperty());
        // --- CAMBIO AQUÍ: Pasamos 'true' para forzar mayúsculas ---
        colMarcaArt.setCellFactory(tc -> new CeldaTextoAutoCommit<>(true));
        colMarcaArt.setOnEditCommit(e -> e.getRowValue().setMarca(e.getNewValue()));

        colUnitArt.setCellValueFactory(cellData -> cellData.getValue().precioUnitarioProperty());
        colUnitArt.setCellFactory(tc -> new CeldaNumeroAutoCommit<>());
        colUnitArt.setOnEditCommit(e -> {
            e.getRowValue().setPrecioUnitario(e.getNewValue());
            recalcularTotalFilaArticulo(e.getRowValue());
        });

        colTotalArt.setCellValueFactory(cellData -> cellData.getValue().totalProperty());
        colTotalArt.setCellFactory(tc -> new TableCell<>() {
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
    void agregarFilaArticulo(ActionEvent event) {
        EdicionTablas.confirmar(tablaArticulos, tablaPresupuesto);
        listaArticulos.add(new FilaOrdenCompra());
    }

    @FXML
    void eliminarFilaArticulo(ActionEvent event) {
        EdicionTablas.confirmar(tablaArticulos, tablaPresupuesto);
        FilaOrdenCompra seleccionada = tablaArticulos.getSelectionModel().getSelectedItem();
        if (seleccionada != null) {
            listaArticulos.remove(seleccionada);
            recalcularTotalesGenerales();
        }
    }

    @FXML
    void importarDesdeExcel(ActionEvent event) {
        EdicionTablas.confirmar(tablaArticulos, tablaPresupuesto);
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleccionar archivo Excel de Artículos");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos Excel", "*.xlsx"));

        File file = fileChooser.showOpenDialog(rootPane.getScene().getWindow());
        if (file == null) {
            return; // El usuario canceló
        }

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0); // Leer la primera hoja
            int filasImportadas = 0;

            // Si la tabla solo tiene la fila vacía por defecto, la borramos para que no estorbe
            if (listaArticulos.size() == 1 &&
                    (listaArticulos.get(0).getDescripcionLibre() == null || listaArticulos.get(0).getDescripcionLibre().isEmpty()) &&
                    listaArticulos.get(0).getArticulo() == null) {
                listaArticulos.clear();
            }

            // Empezamos desde la fila 1 (saltando la fila 0 que son los encabezados)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String cantidadStr = obtenerValorCelda(row.getCell(0));
                String uniMedida = obtenerValorCelda(row.getCell(1));
                String descripcion = obtenerValorCelda(row.getCell(2));
                String marca = obtenerValorCelda(row.getCell(3));
                String precioStr = obtenerValorCelda(row.getCell(4));

                // Si la descripción está vacía, ignoramos la fila (puede ser una fila en blanco)
                if (descripcion.isEmpty()) continue;

                // Crear nueva fila
                FilaOrdenCompra nuevaFila = new FilaOrdenCompra();
                nuevaFila.setCantidad(cantidadStr.isEmpty() ? "1" : cantidadStr.replace(",", "."));
                nuevaFila.setUnidadMedida(uniMedida.isEmpty() ? "UND" : uniMedida.toUpperCase());
                nuevaFila.setDescripcionLibre(descripcion.toUpperCase());
                nuevaFila.setMarca(marca.isEmpty() ? "-" : marca.toUpperCase());

                // Manejo del precio
                double precioUnitario = 0.0;
                try {
                    if (!precioStr.isEmpty()) {
                        precioUnitario = Double.parseDouble(precioStr.replace(",", "."));
                    }
                } catch (NumberFormatException ignored) {}

                nuevaFila.setPrecioUnitario(precioUnitario);

                // Calcular total temporal
                double cantDouble = 1.0;
                try { cantDouble = Double.parseDouble(nuevaFila.getCantidad()); } catch (Exception ignored) {}
                nuevaFila.setTotal(cantDouble * precioUnitario);

                listaArticulos.add(nuevaFila);
                filasImportadas++;
            }

            tablaArticulos.refresh();
            recalcularTotalesGenerales();

            mostrarAlerta("Importación Exitosa", "Se importaron " + filasImportadas + " artículos desde el Excel.", Alert.AlertType.INFORMATION);

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error de Importación", "No se pudo leer el archivo Excel. Asegúrese de que tenga el formato correcto y esté cerrado en otros programas.\n\nDetalle: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /** Helper para evitar errores si la celda es texto, número o está vacía */
    private String obtenerValorCelda(org.apache.poi.ss.usermodel.Cell cell) { // <-- CAMBIO AQUÍ (Ruta completa)
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                // Si es un número entero (ej: 10), quitarle el ".0" que pone Java por defecto
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val)) {
                    return String.valueOf((long) val);
                }
                return String.valueOf(val);
            default:
                return "";
        }
    }

    // ================== TABLA DE PRESUPUESTO (SOLO FILA 1 ACTIVA) ==================
    private void configurarTablaPresupuesto() {
        colMnemonico.setCellValueFactory(cellData -> cellData.getValue().mnemonicoProperty());
        colCadena.setCellValueFactory(cellData -> cellData.getValue().cadenaFuncionalProperty());
        colFfRb.setCellValueFactory(cellData -> cellData.getValue().ffRbProperty());

        // AQUÍ LLAMAMOS A LA FUNCIÓN EXTERNA BLINDADA
        colClasif.setCellValueFactory(cellData -> cellData.getValue().clasificadorProperty());
        colClasif.setCellFactory(tc -> crearBuscadorPresupuesto(listaCreditos));

        // Lógica de Autorellenado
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
        for (int i = 0; i < 6; i++) {
            listaPresupuesto.add(new FilaPresupuesto());
        }
    }

    // ================== MATEMÁTICAS Y CÁLCULOS ==================
    private void recalcularTotalFilaArticulo(FilaOrdenCompra fila) {
        double cantidad = 0.0;
        try {
            cantidad = Double.parseDouble(fila.getCantidad().replace(",", "."));
        } catch (Exception ignored) {}

        Double precio = fila.getPrecioUnitario();
        if (precio != null && cantidad > 0) {
            fila.setTotal(cantidad * precio);
        } else {
            fila.setTotal(null);
        }
        recalcularTotalesGenerales();
    }

    private void restablecerImportesManuales() {
        if (valorVentaEditable != null) valorVentaEditable.restablecer();
        if (impuestoEditable != null) impuestoEditable.restablecer();
        if (totalEditable != null) totalEditable.restablecer();
    }

    private void recalcularTotalesGenerales() {
        double subTotal = 0.0;
        for (FilaOrdenCompra fila : listaArticulos) {
            if (fila.getTotal() != null) subTotal += fila.getTotal();
        }

        subTotal = valorVentaEditable == null ? subTotal : valorVentaEditable.resolver(subTotal);
        double igvAutomatico = "FACTURA".equals(cmbTipoComprobante.getValue()) ? ImporteEditable.porcentaje(subTotal, 18) : 0.0;
        double igv = impuestoEditable == null ? igvAutomatico : impuestoEditable.resolver(igvAutomatico);
        double totalGeneral = subTotal + igv;
        // El TOTAL manual se conserva aunque no coincida con Valor de venta + IGV.
        if (totalEditable != null) totalGeneral = totalEditable.resolver(totalGeneral);

        lblSubTotal.setText(String.format("%.2f", subTotal));
        lblValorVenta.setText(String.format("%.2f", subTotal));
        lblIgv.setText(String.format("%.2f", igv));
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

    // ================== GUARDAR Y GENERAR ==================
    @FXML
    void generarYGuardarOrden(ActionEvent event) {
        try { generarYGuardarOrdenValidado(event); }
        catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("Revise los datos del documento", e); }
    }

    private void generarYGuardarOrdenValidado(ActionEvent event) {
        org.eesppj.sistemareportesapp.util.ValidacionDatos.documentoProveedor(txtRuc.getText());
        if (dpFecha.getValue() == null) throw new IllegalArgumentException("Seleccione la fecha de la orden.");
        EdicionTablas.confirmar(tablaArticulos, tablaPresupuesto);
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
            if (ordenCompraDAO.obtenerPorId(nroOrdenManual) != null) {
                mostrarAlerta("Número Duplicado", "La Orden N° " + String.format("%04d", nroOrdenManual) + " ya existe. Elija otro número.", Alert.AlertType.WARNING);
                return;
            }
        }

        if (org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtRuc.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtSenores.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtDireccion.getText()).isEmpty() || org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()).isEmpty()) {
            mostrarAlerta("Atención", "Los datos del proveedor son obligatorios, está omitiendo alguno de los siguientes campos: \nRUC, SEÑOR. DIRECCIÓN. CIUDAD", Alert.AlertType.WARNING);
            return;
        }

        String concepto = org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtConcepto.getText()).toUpperCase();
        if (concepto.isEmpty()) {
            mostrarAlerta("Atención", "El campo Concepto es obligatorio.", Alert.AlertType.WARNING);
            return;
        }

        List<FilaOrdenCompra> filasValidas = listaArticulos.stream()
                .filter(f -> f.getArticulo() != null || (f.getDescripcionLibre() != null && !f.getDescripcionLibre().trim().isEmpty()))
                .collect(Collectors.toList());

        if (filasValidas.isEmpty()) {
            mostrarAlerta("Atención", "Debe agregar al menos un artículo en la tabla.", Alert.AlertType.WARNING);
            return;
        }

        // --- NUEVA VALIDACIÓN ESTRICTA ---
        List<String> erroresArticulos = new ArrayList<>();

        for (FilaOrdenCompra fila : filasValidas) {
            String nombreArticulo = fila.getArticulo() != null ? fila.getArticulo().toString() : fila.getDescripcionLibre();
            String marca = fila.getMarca();
            String detalleArticulo = nombreArticulo + (marca != null && !marca.trim().isEmpty() && !marca.trim().equals("-") ? " - " + marca.trim() : "");

            String cant = fila.getCantidad();
            Double precio = fila.getPrecioUnitario();
            String uniMedida = fila.getUnidadMedida();

            List<String> fallosFila = new ArrayList<>();

            // Verificar Cantidad
            if (cant == null || cant.trim().isEmpty()) {
                fallosFila.add("Falta cantidad");
            } else {
                try {
                    double valorCant = Double.parseDouble(cant.replace(",", "."));
                    if (valorCant <= 0) {
                        fallosFila.add("Cantidad debe ser mayor a 0");
                    }
                } catch (NumberFormatException e) {
                    fallosFila.add("Cantidad inválida");
                }
            }

            // Verificar Unidad de Medida
            if (uniMedida == null || uniMedida.trim().isEmpty()) {
                fallosFila.add("Falta Uni. Med.");
            }

            // Verificar Precio Unitario
            if (precio == null || precio <= 0) {
                fallosFila.add("Falta precio unitario");
            }

            // Si esta fila tuvo algún error, lo anotamos en la lista principal
            if (!fallosFila.isEmpty()) {
                erroresArticulos.add("• " + detalleArticulo + " -> (" + String.join(", ", fallosFila) + ")");
            }
        }

        // Si hay errores acumulados, mostramos todos de una vez y bloqueamos el guardado
        if (!erroresArticulos.isEmpty()) {
            String mensaje = "Debe corregir los siguientes artículos antes de guardar la orden:\n\n"
                    + String.join("\n", erroresArticulos)
                    + "\n\nTODOS LOS ARTÍCULOS DEBEN TENER CANTIDAD, UNI. MEDIDA Y PRECIO VÁLIDOS.";
            mostrarAlerta("Atención", mensaje, Alert.AlertType.WARNING);
            return;
        }

        // Si se escribió un artículo libre sin ID, se asigna código temporal o se registra
        // Completar códigos internos al guardar no debe descartar los importes manuales.
        normalizandoArticulos = true;
        try {
            for (FilaOrdenCompra f : filasValidas) {
                if (f.getCodigo() == null || f.getCodigo().trim().isEmpty()) {
                    f.setCodigo("ART-" + System.currentTimeMillis() % 10000);
                }
                if (f.getUnidadMedida() == null || f.getUnidadMedida().trim().isEmpty()) {
                    f.setUnidadMedida("UND");
                }
            }
        } finally {
            normalizandoArticulos = false;
        }

        FilaPresupuesto primeraFila = listaPresupuesto.get(0);
        if (primeraFila.getMonto() != null && primeraFila.getMonto() > 0 && primeraFila.getClasificador() == null) {
            mostrarAlerta("Atención", "Debe seleccionar un 'Clasif. Gasto' en la afectación presupuestal.", Alert.AlertType.WARNING);
            return;
        }

        // Diálogo de confirmación previa
        Alert confirmacion = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle(esEdicion ? "Confirmar Edición" : "Confirmar Generación");
        confirmacion.setHeaderText(esEdicion
                ? "¿Está seguro de guardar los cambios de la Orden de Compra N° " + txtNroOrdenSiguiente.getText() + "?\nEsto reemplazará el PDF existente y ajustará el stock."
                : "¿Está seguro de generar la Orden de Compra N° " + txtNroOrdenSiguiente.getText() + "?");
        confirmacion.setContentText("Total a registrar: S/ " + lblTotalGeneral.getText());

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
        String numeroComprobante = txtNumeroComprobante.getText() != null ? org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtNumeroComprobante.getText()) : "";
        String tipoEmision = cmbTipoEmision.getValue();
        String fechaEmision = (dpFechaEmision.getValue() != null) ? dpFechaEmision.getValue().toString() : "";

        double subTot = Double.parseDouble(lblSubTotal.getText().replace(",", "."));
        double igvVal = Double.parseDouble(lblIgv.getText().replace(",", "."));
        double totalGen = Double.parseDouble(lblTotalGeneral.getText().replace(",", "."));

        int nroOrden;
        if (esEdicion) {
            boolean exito = ordenCompraDAO.actualizarOrdenYAjustarStock(
                    ordenEnEdicionId, proveedorActual, concepto, fecha, tipoComprobante, numeroComprobante, tipoEmision, fechaEmision, subTot, igvVal, totalGen, filasValidas, listaPresupuesto);
            nroOrden = exito ? ordenEnEdicionId : -1;
        } else {
            nroOrden = ordenCompraDAO.guardarOrdenYActualizarStock(
                    nroOrdenManual, proveedorActual, concepto, fecha, tipoComprobante, numeroComprobante, tipoEmision, fechaEmision, subTot, igvVal, totalGen, filasValidas, listaPresupuesto);
        }

        if (nroOrden > 0) {
            try {
                InputStream reporteStream = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/orden_compra.jrxml");
                if (reporteStream == null) reporteStream = getClass().getResourceAsStream("/orden_compra.jrxml");
                if (reporteStream == null) throw new RuntimeException("No se encontró orden_compra.jrxml");

                JasperReport jasperReport = JasperCompileManager.compileReport(reporteStream);
                Map<String, Object> parametros = new HashMap<>();

                // Carga de Logo Institucional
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

                parametros.put("NRO_ORDEN", String.format("%04d", nroOrden));
                String[] partesFecha = fecha.split("-");
                parametros.put("ANIO", partesFecha[0]);
                parametros.put("MES", partesFecha[1]);
                parametros.put("DIA", partesFecha[2]);

                parametros.put("SENORES", proveedorActual.getSenores());
                parametros.put("DIRECCION", proveedorActual.getDireccion());
                parametros.put("CIUDAD", org.eesppj.sistemareportesapp.util.ValidacionDatos.texto(txtCiudad.getText()));
                parametros.put("RUC", proveedorActual.getRuc());
                parametros.put("TELEFONO", proveedorActual.getTelefono() != null ? proveedorActual.getTelefono() : "");
                parametros.put("CONCEPTO", concepto);

                parametros.put("SUB_TOTAL", subTot);
                parametros.put("IGV", igvVal);
                parametros.put("TOTAL", totalGen);

                for (int i = 0; i < 6; i++) {
                    FilaPresupuesto fp = listaPresupuesto.get(i);
                    parametros.put("P_MNE_" + (i+1), fp.getMnemonico());
                    parametros.put("P_CAD_" + (i+1), fp.getCadenaFuncional());
                    parametros.put("P_FF_" + (i+1), fp.getFfRb());
                    parametros.put("P_CLA_" + (i+1), fp.getClasificador() != null ? fp.getClasificador().getClasificador() : "");
                    parametros.put("P_MON_" + (i+1), fp.getMonto() != null ? fp.getMonto() : null);
                }

                // =========================================================================
                // RELLENO DINÁMICO A MÚLTIPLOS EXACTOS DE 15 PARA LA PAGINACIÓN PERFECTA
                // =========================================================================

                JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(filasValidas);
                JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametros, dataSource);

                // =========================================================================
                // CREACIÓN AUTOMÁTICA DE CARPETAS
                // =========================================================================
                File directorio = org.eesppj.sistemareportesapp.service.RutasPeriodo.pdf(ordenCompraDAO.periodoId()).resolve("Orden_Compra").toFile();
                if (!directorio.exists()) {
                    directorio.mkdirs();
                }

                String nombreArchivo = directorio.toPath().resolve("Orden_Compra_N" + nroOrden + ".pdf").toString();
                File archivoPDFAnterior = new File(nombreArchivo);
                if (esEdicion && archivoPDFAnterior.exists()) {
                    archivoPDFAnterior.delete(); // Se borra el PDF defectuoso antes de regenerar con el mismo número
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
        alert.setTitle(esEdicion ? "Orden de Compra Actualizada" : "Orden de Compra Generada");
        alert.setHeaderText((esEdicion ? "¡Orden N° " : "¡Orden N° ") + String.format("%04d", nroOrden) +
                (esEdicion ? " actualizada exitosamente!" : " generada exitosamente!"));
        alert.setContentText("¿Qué desea hacer a continuación?");

        ButtonType btnVerPdf = new ButtonType("Ver / Imprimir PDF");
        ButtonType btnNuevo = new ButtonType("Generar Nuevo");
        ButtonType btnPrincipal = new ButtonType("Menú Principal");

        alert.getButtonTypes().setAll(btnVerPdf, btnNuevo, btnPrincipal);

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent()) {
            if (res.get() == btnVerPdf) {
                try {
                    if (archivoPDF.exists() && java.awt.Desktop.isDesktopSupported()) {
                        java.awt.Desktop.getDesktop().open(archivoPDF);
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

        if (txtCiudad != null) txtCiudad.setText("Puno / San Román / Juliaca");

        txtTelefono.clear();
        txtConcepto.clear();

        if (txtNumeroComprobante != null) txtNumeroComprobante.clear();
        if (cmbTipoComprobante != null) cmbTipoComprobante.setValue("FACTURA");
        if (cmbTipoEmision != null) cmbTipoEmision.setValue("ELECTRÓNICO");
        if (dpFechaEmision != null) dpFechaEmision.setValue(null);

        if (txtNroOrdenSiguiente != null) {
            txtNroOrdenSiguiente.setDisable(false);
        }

        listaArticulos.clear();
        agregarFilaArticulo(null);

        inicializarFilasPresupuesto();
        recalcularTotalesGenerales();
        actualizarNumeroOrdenSiguiente();
    }

    // ================== NAVEGACIÓN MENÚ PRINCIPAL ==================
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

    // ================== BUSCADOR DE ARTÍCULOS CON AUTO-COMMIT CORREGIDO ==================
    private TableCell<FilaOrdenCompra, Articulo> crearBuscadorArticulo(ObservableList<Articulo> inventario) {
        return new EdicionTablas.Sugerencias<>(inventario,
                FilaOrdenCompra::getDescripcionLibre, FilaOrdenCompra::setDescripcionLibre);
    }

    private TableCell<FilaPresupuesto, CreditoPresupuestario> crearBuscadorPresupuesto(ObservableList<CreditoPresupuestario> creditos) {
        return new EdicionTablas.Sugerencias<>(creditos);
    }

    // ================== CLASES AUTO-COMMIT ON FOCUS LOSS ==================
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

        alert.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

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
