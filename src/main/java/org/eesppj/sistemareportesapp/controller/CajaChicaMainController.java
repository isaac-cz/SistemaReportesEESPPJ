package org.eesppj.sistemareportesapp.controller;
import java.util.Locale;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;
import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.CajaChicaGasto;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class CajaChicaMainController implements Initializable {
    private CajaChicaGasto gastoAEditar = null;

    // Texto usado como cabecera de la columna cuando se muestran gastos normales (con proveedor de Caja Chica)
    private static final String TITULO_COL_PROVEEDOR = "Proveedor";
    // Texto usado como cabecera de la columna cuando la pestaña activa es Declaración Jurada (se muestra el trabajador)
    private static final String TITULO_COL_TRABAJADOR = "Trabajador";

    @FXML
    private VBox rootPane;
    @FXML private VBox gastosPanel;
    @FXML
    private Label lblPeriodo;
    @FXML
    private Label lblEstado;
    @FXML
    private Label lblSaldoActual;
    @FXML
    private Label lblFondoFijo;
    @FXML
    private Label lblTotalGastado;
    @FXML
    private Label lblResponsable;
    @FXML
    private Label lblDocEncargo;
    @FXML
    private Label lblFechaApertura;
    @FXML
    private Label lblCantidadGastos;
    @FXML
    private TabPane tabPaneIndicadores;
    @FXML
    private TableView<CajaChicaGasto> tablaGastos;

    @FXML
    private TableColumn<CajaChicaGasto, Integer> colItem;
    @FXML
    private TableColumn<CajaChicaGasto, String> colSituacion;
    @FXML
    private TableColumn<CajaChicaGasto, String> colProveedor;
    @FXML
    private TableColumn<CajaChicaGasto, String> colComprobanteNat;
    @FXML
    private TableColumn<CajaChicaGasto, String> colNroComprobante;
    @FXML
    private TableColumn<CajaChicaGasto, String> colFechaComprobante;
    @FXML
    private TableColumn<CajaChicaGasto, String> colFechaRegistro;
    @FXML
    private TableColumn<CajaChicaGasto, String> colDescripcion;
    @FXML
    private TableColumn<CajaChicaGasto, Double> colMonto;

    @FXML
    private void editarGastoSeleccionado() {
        CajaChicaGasto gastoSeleccionado = tablaGastos.getSelectionModel().getSelectedItem();

        if (gastoSeleccionado == null) {
            mostrarAlerta("Advertencia", "Por favor seleccione un gasto de la tabla para editar.", Alert.AlertType.WARNING);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-gasto.fxml"));
            Parent root = loader.load();

            CajaChicaGastoController controller = loader.getController();
            controller.setMainController(this);
            controller.setPeriodoId(periodoIdActual);

            // ESTA ES LA LÍNEA CLAVE QUE LLENA EL FORMULARIO
            controller.cargarDatosParaEdicion(gastoSeleccionado);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Editar Gasto de Caja Chica");
            stage.setScene(Vistas.escena(root));
            stage.showAndWait();

            cargarTablaSegunPestañaSeleccionada();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir el editor de gastos: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private int periodoIdActual = -1;

    @FXML
    private void eliminarGastoSeleccionado() {
        CajaChicaGasto gastoSeleccionado = tablaGastos.getSelectionModel().getSelectedItem();

        if (gastoSeleccionado == null) {
            mostrarAlerta("Advertencia", "Por favor seleccione un gasto de la tabla para eliminar.", Alert.AlertType.WARNING);
            return;
        }

        Alert alert = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmar Eliminación");
        alert.setHeaderText("¿Está seguro de eliminar este gasto?");
        alert.setContentText("Descripción: " + gastoSeleccionado.getDescripcion() + "\nMonto: S/ " + gastoSeleccionado.getImporteTotal());

        Optional<ButtonType> resultado = alert.showAndWait();
        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            try {
                boolean eliminado = CajaChicaDAO.eliminarGasto(gastoSeleccionado.getId());

                if (eliminado) {
                    // AQUÍ LLAMAMOS AL MÉTODO PARA QUE RECALCULE TODO AL ELIMINAR
                    recalcularYActualizarUI();
                    mostrarAlerta("Éxito", "El gasto ha sido eliminado correctamente.", Alert.AlertType.INFORMATION);
                } else {
                    mostrarAlerta("Error", "No se pudo eliminar el registro de la base de datos.", Alert.AlertType.ERROR);
                }
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta("Error de BD", "Ocurrió un error al eliminar: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }

    // Filtro de indicador actualmente seleccionado en las pestañas ("TODOS", "A".."F", "DJ").
    // Se usa dentro del cellValueFactory de colProveedor para decidir si esa columna
    // debe comportarse como "Proveedor" o como "Trabajador".
    private String filtroActual = "TODOS";

    // =================================================================================
    // ARREGLOS PARA CONVERSIÓN DE NÚMEROS A LETRAS
    // =================================================================================
    private static final String[] UNIDADES = {"", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE", "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISEIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE", "VEINTE", "VEINTIUNO", "VEINTIDOS", "VEINTITRES", "VEINTICUATRO", "VEINTICINCO", "VEINTISEIS", "VEINTISIETE", "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "DIEZ", "VEINTE", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        configurarColumnasTabla();
        cargarDatosPeriodoActivo();
        configurarEscuchadorPestañas();
        Tablas.paginar(tablaGastos, gastosPanel);
    }

    private void configurarColumnasTabla() {
        colSituacion.setCellValueFactory(new PropertyValueFactory<>("situacion"));

        // ============================================================
        // COLUMNA "PROVEEDOR / TRABAJADOR" DINÁMICA
        // - Para gastos normales (indicadores A-F): se jala el proveedor
        //   registrado en la tabla exclusiva "proveedores_caja_chica".
        // - Para Declaración Jurada: NO corresponde un proveedor, en su
        //   lugar se muestra el trabajador (dato de la tabla "personal").
        // ============================================================
        colProveedor.setCellValueFactory(cellData -> {
            CajaChicaGasto gasto = cellData.getValue();
            if (gasto == null) return new SimpleStringProperty("--");

            boolean esFilaDJ = "DJ".equals(gasto.getIndicador());

            if ("DJ".equals(filtroActual)) {
                // Estamos viendo la pestaña "Declaración Jurada": la columna es "Trabajador".
                String valor = (gasto.getDjNombres() != null && !gasto.getDjNombres().isEmpty())
                        ? gasto.getDjNombres()
                        : gasto.getProveedorNombre();
                return new SimpleStringProperty(valor != null ? valor : "--");
            }

            // Estamos viendo "TODOS" o un indicador A-F: la columna es "Proveedor".
            // Las filas de Declaración Jurada NO tienen proveedor (tienen trabajador,
            // que es un dato distinto), así que aquí se dejan vacías a propósito.
            if (esFilaDJ) {
                return new SimpleStringProperty("");
            }
            return new SimpleStringProperty(gasto.getProveedorNombre() != null ? gasto.getProveedorNombre() : "--");
        });

        colComprobanteNat.setCellValueFactory(new PropertyValueFactory<>("naturalezaComprobante"));
        colNroComprobante.setCellValueFactory(new PropertyValueFactory<>("numeroComprobante"));
        colFechaComprobante.setCellValueFactory(new PropertyValueFactory<>("fechaEmision"));
        colFechaRegistro.setCellValueFactory(new PropertyValueFactory<>("fechaRegistro"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colMonto.setCellValueFactory(new PropertyValueFactory<>("importeTotal"));

        // Insignias de color para la columna "Situación" (solo estilo visual, no cambia el dato real)
        colSituacion.setCellFactory(col -> new TableCell<CajaChicaGasto, String>() {
            @Override
            protected void updateItem(String situacion, boolean empty) {
                super.updateItem(situacion, empty);
                if (empty || situacion == null || situacion.isBlank()) {
                    setText(null);
                    setGraphic(null);
                    getStyleClass().removeAll("exito", "advertencia", "peligro", "estado-celda");
                    return;
                }
                setText(situacion);
                setAlignment(javafx.geometry.Pos.CENTER);
                String sit = situacion.toUpperCase(Locale.ROOT);
                getStyleClass().removeAll("exito", "advertencia", "peligro", "estado-celda");
                getStyleClass().addAll("estado-celda", sit.contains("PENDIENTE") ? "advertencia" :
                        (sit.contains("OBSERVAD") || sit.contains("RECHAZAD")) ? "peligro" : "exito");
            }
        });
    }
    // =================================================================================
    // NUEVO: MÉTODO PARA SINCRONIZAR Y RECALCULAR TOTALES DESPUÉS DE UN CAMBIO
    // =================================================================================
    public void recalcularYActualizarUI() {
        if (periodoIdActual != -1) {
            String sql = "UPDATE caja_chica_periodos SET " +
                    "total_gastado = (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?), " +
                    "saldo_actual = monto_apertura - (SELECT COALESCE(SUM(importe_total), 0) FROM caja_chica_gastos WHERE periodo_id = ?) " +
                    "WHERE id = ?";
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setInt(1, periodoIdActual);
                pst.setInt(2, periodoIdActual);
                pst.setInt(3, periodoIdActual);
                pst.executeUpdate();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        cargarDatosPeriodoActivo(); // Refresca toda la interfaz con los nuevos saldos
    }
    // =================================================================================
    public void cargarDatosPeriodoActivo() {
        cargarDatosPeriodo(null);
    }

    public void cargarDatosPeriodo(Integer idFijo) {
        Map<String, Object> datos = CajaChicaDAO.obtenerPeriodoPorId(idFijo);
        if (datos != null) {
            periodoIdActual = (Integer) datos.get("id");
            lblPeriodo.setText((String) datos.get("periodo"));
            String estado = (String) datos.get("estado");
            lblEstado.setText(estado);
            Tema.estado(lblEstado, estado.equals("ABIERTA") ? "exito" : "peligro");

            // 1. Extraer los montos
            double fondoFijo = (Double) datos.get("monto_apertura");
            double totalGastado = (Double) datos.get("total_gastado");
            double saldoActual = (Double) datos.get("saldo_actual");

            // 2. Asignar los textos
            lblFondoFijo.setText("S/ " + String.format(Locale.US, "%.2f", fondoFijo));
            lblTotalGastado.setText("S/ " + String.format(Locale.US, "%.2f", totalGastado));
            lblSaldoActual.setText("S/ " + String.format(Locale.US, "%.2f", saldoActual));

            // =========================================================
            // 3. LÓGICA DE COLORES DINÁMICOS Y ESTÁTICOS
            // =========================================================
            Tema.estado(lblFondoFijo, "acento"); // Fondo fijo: Siempre Azul
            Tema.estado(lblTotalGastado, "violeta"); // Gasto Periodo: Siempre Morado

            double porcentajeSaldo = (fondoFijo > 0) ? (saldoActual / fondoFijo) * 100 : 0;

            // El semáforo ahora aplica ÚNICAMENTE al Saldo Disponible
            if (porcentajeSaldo > 50) {
                Tema.estado(lblSaldoActual, "exito"); // Saldo > 50%: Verde
            } else if (porcentajeSaldo > 15) {
                Tema.estado(lblSaldoActual, "advertencia"); // Saldo 15%-50%: Naranja
            } else {
                Tema.estado(lblSaldoActual, "peligro"); // Saldo < 15%: Rojo
            }
            // =========================================================

            lblResponsable.setText((String) datos.get("responsable"));
            lblDocEncargo.setText((String) datos.get("documento_encargo"));

            if (lblFechaApertura != null) {
                String fechaEmision = (String) datos.get("fecha_emision");
                lblFechaApertura.setText(fechaEmision != null ? fechaEmision : "--");
            }

            cargarTablaSegunPestañaSeleccionada();

            // Alerta visual de caja en 0
            if (estado.equals("ABIERTA") && saldoActual <= 0) {
                Platform.runLater(() -> {
                    Alert alert = Dialogos.alerta(Alert.AlertType.WARNING);
                    alert.setTitle("Caja Chica Agotada");
                    alert.setHeaderText("El saldo de la Caja Chica ha llegado a S/ 0.00");
                    alert.setContentText("Ya no es posible registrar más gastos.\nPor favor, cierre este periodo mediante Arqueo y Aperture un nuevo periodo.");
                    alert.getButtonTypes().setAll(new ButtonType("Cerrar Caja Ahora", ButtonBar.ButtonData.OK_DONE), new ButtonType("En otro momento", ButtonBar.ButtonData.CANCEL_CLOSE));
                    Optional<ButtonType> result = alert.showAndWait();
                    if (result.isPresent() && result.get().getButtonData() == ButtonBar.ButtonData.OK_DONE)
                        abrirModalCierre();
                });
            }
        } else {
            // Si no hay periodo cargado
            periodoIdActual = -1;
            lblPeriodo.setText("SIN PERIODO");
            lblEstado.setText("CERRADA");
            Tema.estado(lblEstado, "peligro");

            lblFondoFijo.setText("S/ 0.00");
            Tema.estado(lblFondoFijo, "acento");
            lblTotalGastado.setText("S/ 0.00");
            Tema.estado(lblTotalGastado, "violeta");
            lblSaldoActual.setText("S/ 0.00");
            Tema.estado(lblSaldoActual, "neutro");

            lblResponsable.setText("--");
            lblDocEncargo.setText("--");
            if (lblFechaApertura != null) lblFechaApertura.setText("--");
            if (lblCantidadGastos != null) lblCantidadGastos.setText("0");
            tablaGastos.setItems(javafx.collections.FXCollections.observableArrayList());
        }
    }

    private void configurarEscuchadorPestañas() {
        tabPaneIndicadores.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab != null) cargarTablaSegunPestañaSeleccionada();
        });
    }

    private void cargarTablaSegunPestañaSeleccionada() {
        if (periodoIdActual == -1) return;
        String tabText = tabPaneIndicadores.getSelectionModel().getSelectedItem().getText().trim();
        String tabTextUpper = tabText.toUpperCase(Locale.ROOT);
        String indicadorFiltro = "TODOS";

        // ============================================================
        // FIX: antes se comparaba contra la frase completa de cada pestaña
        // (ej. "D. GASTOS NOTARIALES"). Al acortar los textos de las pestañas
        // en el FXML (ej. "D. NOTARIALES") esas comparaciones dejaban de
        // coincidir y el filtro caía siempre en "TODOS" para D y E.
        // Ahora se usa el PREFIJO fijo "A.".."F." que nunca cambia,
        // independiente de cómo se acorte o traduzca el resto del texto.
        // ============================================================
        if (tabTextUpper.startsWith("A.")) indicadorFiltro = "A";
        else if (tabTextUpper.startsWith("B.")) indicadorFiltro = "B";
        else if (tabTextUpper.startsWith("C.")) indicadorFiltro = "C";
        else if (tabTextUpper.startsWith("D.")) indicadorFiltro = "D";
        else if (tabTextUpper.startsWith("E.")) indicadorFiltro = "E";
        else if (tabTextUpper.startsWith("F.")) indicadorFiltro = "F";
        else if (tabTextUpper.contains("DECLARA")) indicadorFiltro = "DJ";

        // La columna cambia de rótulo según si estamos viendo Declaración Jurada (Trabajador) u otro indicador (Proveedor)
        colProveedor.setText("DJ".equals(indicadorFiltro) ? TITULO_COL_TRABAJADOR : TITULO_COL_PROVEEDOR);

        // Se guarda el filtro activo: la celda de la columna Proveedor/Trabajador
        // lo usa para decidir qué mostrar (ver configurarColumnasTabla).
        this.filtroActual = indicadorFiltro;

        List<CajaChicaGasto> gastos = CajaChicaDAO.obtenerGastosPorPeriodo(periodoIdActual, indicadorFiltro);
        tablaGastos.setItems(javafx.collections.FXCollections.observableArrayList(gastos));

        if (lblCantidadGastos != null) {
            lblCantidadGastos.setText(String.valueOf(gastos.size()));
        }
    }
    // =================================================================================
    // NUEVO: MÉTODO PARA ABRIR LA CARPETA DONDE SE GUARDAN LOS PDFS
    // =================================================================================
    // =================================================================================
    // MÉTODO PARA ABRIR LA VENTANA INTERNA DEL HISTORIAL DE PDF
    // =================================================================================
    @FXML
    private void abrirCarpetaPDF() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-historial-pdf.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Historial de PDFs Generados");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL); // Para que no puedan tocar lo de atrás hasta cerrarla
            stage.setResizable(false);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo cargar la ventana del historial: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    // =================================================================================
    // =================================================================================
    // =================================================================================
    @FXML
    private void generarReportePDF() {

        if (periodoIdActual == -1) {
            mostrarAlerta("Error al generar PDF", "Seleccione un periodo desde el historial.", Alert.AlertType.WARNING);
            return;
        }

        try {
            Map<String, Object> datosPeriodo = CajaChicaDAO.obtenerPeriodoPorId(periodoIdActual);
            if (datosPeriodo == null) return;

            // Extraemos el periodo temprano para usarlo en el autocompletado del informe
            String periodoTexto = datosPeriodo.get("periodo").toString();

            // =================================================================================
            // CREACIÓN DE VENTANA EMERGENTE (DIALOG) PARA EDITAR CABECERAS DEL PDF
            // =================================================================================
            Dialog<ButtonType> dialog = Dialogos.dialogo();
            dialog.setTitle("Configurar Cabecera del Documento");
            dialog.setHeaderText("Edite los datos del encabezado antes de generar el PDF:");

            ButtonType btnGenerar = new ButtonType("Generar PDF", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(btnGenerar, ButtonType.CANCEL);

            javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 10));

            // NUEVOS CAMPOS AÑADIDOS
            TextField txtNombreAnio = new TextField("\"Año de la Esperanza y el Fortalecimiento de la Democracia\"");
            txtNombreAnio.setPrefWidth(400);

            TextField txtNumInforme = new TextField("INFORME N.º " + periodoTexto + "- ME/GRP/GRDS-DREP/EESPPJ-ADMIN/TEC. ADMIN. II.");
            txtNumInforme.setPrefWidth(400);

            TextField txtAlNombre = new TextField("Dr. Macias Platon Mamani Vargas");
            TextField txtAlCargo = new TextField("DIRECTOR GENERAL DE LA EESPPJ");
            TextField txtAsunto = new TextField("RENDICIÓN DOCUMENTADA DE CAJA CHICA");

            // Usar el documento de encargo de la BD por defecto
            String docEncargoPredeterminado = datosPeriodo.get("documento_encargo") != null
                    ? datosPeriodo.get("documento_encargo").toString()
                    : "EXP-2026-UDAUBDWDUBEIFYBWIYFEW";
            TextField txtReferencia = new TextField(docEncargoPredeterminado);

            // Añadiendo al grid (ordenados verticalmente)
            grid.add(new Label("Nombre del Año:"), 0, 0);
            grid.add(txtNombreAnio, 1, 0);

            grid.add(new Label("Nº de Informe:"), 0, 1);
            grid.add(txtNumInforme, 1, 1);

            grid.add(new Label("Dirigido a (Nombre):"), 0, 2);
            grid.add(txtAlNombre, 1, 2);

            grid.add(new Label("Cargo del destinatario:"), 0, 3);
            grid.add(txtAlCargo, 1, 3);

            grid.add(new Label("Asunto:"), 0, 4);
            grid.add(txtAsunto, 1, 4);

            grid.add(new Label("Referencia / Exp:"), 0, 5);
            grid.add(txtReferencia, 1, 5);

            dialog.getDialogPane().setContent(grid);

            // Mostrar el diálogo y esperar respuesta
            Optional<ButtonType> result = dialog.showAndWait();

            if (result.isPresent() && result.get() == btnGenerar) {

                // =================================================================================
                // INICIO DEL PROCESO DE GENERACIÓN DE PDF
                // =================================================================================
                List<CajaChicaGasto> todosLosGastos = CajaChicaDAO.obtenerGastosPorPeriodo(periodoIdActual, "TODOS");

                List<FilaReporteCaja> listaNormales = new ArrayList<>();
                Map<TrabajadorDJ, List<CajaChicaGasto>> djPorTrabajador = new LinkedHashMap<>();

                double sumA = 0, sumB = 0, sumC = 0, sumD = 0, sumE = 0, sumF = 0, sumDJ = 0;
                Map<String, Integer> contadoresIndicador = new HashMap<>();

                for (CajaChicaGasto g : todosLosGastos) {
                    String ind = g.getIndicador();
                    double monto = g.getImporteTotal();
                    String fechaReg = (g.getFechaRegistro() != null && g.getFechaRegistro().length() >= 10) ? g.getFechaRegistro().substring(0, 10) : "";

                    if ("DJ".equals(ind)) {
                        sumDJ += monto;
                        String nombreTrabajador = (g.getDjNombres() != null && !g.getDjNombres().isEmpty())
                                ? g.getDjNombres()
                                : g.getProveedorNombre();

                        if (nombreTrabajador == null || nombreTrabajador.isEmpty()) nombreTrabajador = "SIN NOMBRE";
                        String dniHistorico = g.getDjDni();
                        if (dniHistorico == null || dniHistorico.isBlank()) dniHistorico = obtenerDniDesdePersonal(nombreTrabajador);
                        String areaHistorica = g.getDjOficina() + " / " + g.getDjCargo();
                        if (g.getDjCargo().isBlank() && g.getDjOficina().isBlank()) areaHistorica = obtenerCargoOficinaDesdePersonal(nombreTrabajador,dniHistorico);
                        TrabajadorDJ identidad = new TrabajadorDJ(g.getDjPersonalId(),nombreTrabajador,dniHistorico,areaHistorica);
                        djPorTrabajador.computeIfAbsent(identidad, k -> new ArrayList<>()).add(g);
                    } else {
                        String titulo = getTituloIndicador(ind);
                        if (titulo == null) continue;
                        contadoresIndicador.put(ind, contadoresIndicador.getOrDefault(ind, 0) + 1);

                        String comprobante = g.getTipoComprobante() != null ? g.getTipoComprobante().trim() : "";
                        String naturaleza = g.getNaturalezaComprobante() != null && !g.getNaturalezaComprobante().equals("-") ? g.getNaturalezaComprobante().trim() : "";
                        String numero = g.getNumeroComprobante() != null ? g.getNumeroComprobante().trim() : "";

                        String naturalezaNumero = "";
                        if (!naturaleza.isEmpty() && !numero.isEmpty()) {
                            naturalezaNumero = naturaleza + " N° " + numero;
                        } else if (!naturaleza.isEmpty()) {
                            naturalezaNumero = naturaleza;
                        } else if (!numero.isEmpty()) {
                            naturalezaNumero = "N° " + numero;
                        }

                        FilaReporteCaja filaN = new FilaReporteCaja();
                        filaN.setTituloIndicador(titulo);
                        filaN.setItemNro(contadoresIndicador.get(ind));
                        filaN.setDescripcion(g.getDescripcion());
                        filaN.setMonto(new BigDecimal(String.valueOf(monto)));
                        filaN.setComprobante(comprobante);
                        filaN.setNaturalezaNumero(naturalezaNumero);
                        filaN.setFecha(fechaReg);
                        listaNormales.add(filaN);

                        switch (ind) {
                            case "A": sumA += monto; break;
                            case "B": sumB += monto; break;
                            case "C": sumC += monto; break;
                            case "D": sumD += monto; break;
                            case "E": sumE += monto; break;
                            case "F": sumF += monto; break;
                        }
                    }
                }

                List<DeclaracionJuradaDTO> listaDJs = new ArrayList<>();
                for (Map.Entry<TrabajadorDJ, List<CajaChicaGasto>> entry : djPorTrabajador.entrySet()) {
                    String trabajador = entry.getKey().nombre();
                    List<CajaChicaGasto> gastosTrabajador = entry.getValue();

                    double totalTrabajador = 0;
                    List<Map<String, Object>> detalleDJ = new ArrayList<>();
                    for (CajaChicaGasto g : gastosTrabajador) {
                        totalTrabajador += g.getImporteTotal();
                        Map<String, Object> fila = new HashMap<>();
                        fila.put("fecha", (g.getFechaRegistro() != null && g.getFechaRegistro().length() >= 10) ? g.getFechaRegistro().substring(0, 10) : "");
                        fila.put("descripcion", g.getDescripcion());
                        fila.put("monto", new BigDecimal(String.valueOf(g.getImporteTotal())));
                        detalleDJ.add(fila);
                    }

                    DeclaracionJuradaDTO dto = new DeclaracionJuradaDTO();
                    String[] nomYAp = separarNombresYApellidos(trabajador);
                    dto.setApellidos(nomYAp[0].toUpperCase());
                    dto.setNombres(nomYAp[1].toUpperCase());

                    String dni = entry.getKey().dni();
                    dto.setDni((dni != null && !dni.isEmpty()) ? dni : "---");

                    dto.setArea(entry.getKey().area());
                    dto.setTotal(new BigDecimal(String.valueOf(totalTrabajador)));
                    dto.setTotalLetras(convertirMontoALetras(totalTrabajador));
                    dto.setDetalleGastos(new JRBeanCollectionDataSource(detalleDJ));

                    listaDJs.add(dto);
                }

                StringBuilder resumenTexto = new StringBuilder();
                resumenTexto.append("• Alimentos para reuniones y atenciones de carácter oficial 2.3.1 1.1 1: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumB)).append("</style>\n");
                resumenTexto.append("• Bienes corrientes no programables, urgentes y de rápida cancelación 2.3.1 5. 1 2: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumC)).append("</style>\n");
                resumenTexto.append("• Otros servicios de terceros no programables, urgentes y rápida cancelación 2.3.2 7.11 99: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumF)).append("</style>\n");
                resumenTexto.append("• Combustible 2.3.1.3.1.1: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumA)).append("</style>\n");
                resumenTexto.append("• Gastos Notariales 2.3.2.6.1.2: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumD)).append("</style>\n");
                resumenTexto.append("• Servicios de Mensajeria 2.3.2.2.3.1: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumE)).append("</style>\n");
                resumenTexto.append("• Declaración jurada: <style isBold='true' pdfFontName='Helvetica-Bold'>S/ ").append(String.format(Locale.US, "%.2f", sumDJ)).append("</style>");

                Map<String, Object> parametros = new HashMap<>();
                parametros.put("P_LOGO_1", getClass().getResourceAsStream("/images/logo_region.png"));
                parametros.put("P_LOGO_2", getClass().getResourceAsStream("/images/logo_minedu.png"));

                // =========================================================================
                // INYECCIÓN DE LOS PARÁMETROS OBTENIDOS DE LA VENTANA EDITABLE
                // =========================================================================
                parametros.put("P_ANIO_NOMBRE", txtNombreAnio.getText()); // Nombre del año
                parametros.put("P_NUMERO_INFORME", txtNumInforme.getText().toUpperCase()); // Nro de Informe
                parametros.put("P_AL_NOMBRE", txtAlNombre.getText().toUpperCase());
                parametros.put("P_AL_CARGO", txtAlCargo.getText().toUpperCase());
                parametros.put("P_ASUNTO", txtAsunto.getText().toUpperCase());
                parametros.put("P_REFERENCIA", txtReferencia.getText().toUpperCase());
                // =========================================================================

                parametros.put("P_DE_NOMBRE", datosPeriodo.get("responsable").toString().toUpperCase());
                parametros.put("P_DE_CARGO", "JEFE DEL ÁREA DE ADMINISTRACIÓN");

                DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd 'de' MMMM 'del' yyyy", Locale.forLanguageTag("es-PE"));
                String fechaEnTexto = LocalDate.now().format(formatoFecha).replace("septiembre", "setiembre");
                parametros.put("P_LUGAR_FECHA", "San Miguel, " + fechaEnTexto);

                parametros.put("P_PARRAFO_INTRO", "Me dirijo a usted para saludarlo y presentar la rendición documentada del fondo de caja chica, adjuntando los comprobantes de pago que sustentan los gastos, al respecto debo indicar que:");

                String textoReposicion = "No se ha registrado la información de reposición para este periodo.";
                String[] datosReposicion = CajaChicaDAO.obtenerReposicionPorPeriodo(periodoIdActual);

                if (datosReposicion != null) {
                    String chequeRend = (datosReposicion[0] != null && !datosReposicion[0].isEmpty()) ? datosReposicion[0] : "---";
                    String tipoPago = (datosReposicion[1] != null && !datosReposicion[1].isEmpty()) ? datosReposicion[1].toLowerCase() : "---";
                    String numOp = (datosReposicion[2] != null && !datosReposicion[2].isEmpty()) ? datosReposicion[2] : "---";
                    String numComp = (datosReposicion[3] != null && !datosReposicion[3].isEmpty()) ? datosReposicion[3] : "---";

                    String fechaRepText = "---";
                    if (datosReposicion[4] != null && !datosReposicion[4].isEmpty()) {
                        LocalDate fechaRep = LocalDate.parse(datosReposicion[4]);
                        DateTimeFormatter formatoFechaRep = DateTimeFormatter.ofPattern("dd 'de' MMMM 'del' yyyy", Locale.forLanguageTag("es-PE"));
                        fechaRepText = fechaRep.format(formatoFechaRep).replace("septiembre", "setiembre");
                    }

                    textoReposicion = "La reposición de los fondos de caja chica previa rendición del cheque No " +
                            chequeRend + ", se hizo con " + tipoPago + ", No " + numOp +
                            " y comprobante de pago No " + numComp + " de fecha " + fechaRepText + ".";
                }

                parametros.put("P_PARRAFO_PRIMERO", textoReposicion);
                parametros.put("P_PARRAFO_SEGUNDO", "Se hizo los gastos (sustentados con comprobantes de pago reconocidos por la sunat), según las necesidades de la institución, además los reembolsos autorizados por dirección general.");

                double totalRendido = sumA + sumB + sumC + sumD + sumE + sumF + sumDJ;
                parametros.put("P_TOTAL_RENDIDO", new BigDecimal(String.valueOf(totalRendido)));
                parametros.put("P_FIRMA_NOMBRE", datosPeriodo.get("responsable").toString().toUpperCase());
                parametros.put("P_FIRMA_CARGO", "JEFE DEL ÁREA DE ADMINISTRACIÓN");
                parametros.put("P_RESUMEN_TEXTO", resumenTexto.toString());

                listaNormales.sort(Comparator.comparingInt(f -> ordenIndicador(f.getTituloIndicador())));

                parametros.put("P_HAS_NORMALES", !listaNormales.isEmpty());
                parametros.put("P_NORMALES_DATASOURCE", new JRBeanCollectionDataSource(listaNormales));

                JRDataSource dataSourcePrincipal;
                if (!listaDJs.isEmpty()) {
                    dataSourcePrincipal = new JRBeanCollectionDataSource(listaDJs);
                } else if (!listaNormales.isEmpty()) {
                    dataSourcePrincipal = new JREmptyDataSource(1);
                } else {
                    dataSourcePrincipal = new JREmptyDataSource(0);
                }

                InputStream reporteStream = getClass().getResourceAsStream("/rendicion_caja_chica.jrxml");
                if (reporteStream == null) {
                    mostrarAlerta("Error", "No se encontró el archivo 'rendicion_caja_chica.jrxml'.", Alert.AlertType.ERROR);
                    return;
                }

                JasperReport reporte = JasperCompileManager.compileReport(reporteStream);
                JasperPrint print = JasperFillManager.fillReport(reporte, parametros, dataSourcePrincipal);

                File directorio = new File("Finanzas/Reportes_PDF/Caja_Chica");
                if (!directorio.exists()) {
                    directorio.mkdirs();
                }

                String periodoLimpio = periodoTexto.replace("/", "-").replace("\\", "-");
                String nombreArchivo = "Finanzas/Reportes_PDF/Caja_Chica/Rendicion_Caja_N" + periodoLimpio + ".pdf";

                File archivoPDFAnterior = new File(nombreArchivo);
                if (archivoPDFAnterior.exists()) {
                    archivoPDFAnterior.delete();
                }

                JasperExportManager.exportReportToPdfFile(print, nombreArchivo);

                File archivoPDF = new File(nombreArchivo);
                mostrarVentanaOpcionesExito(periodoLimpio, archivoPDF);
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error de JasperReports", "Fallo al generar el PDF:\n" + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    // =================================================================================
    // MÉTODOS PARA EL NUEVO DASHBOARD (ESTADÍSTICAS, GESTIÓN Y CONFIGURACIÓN)
    // =================================================================================
    @FXML
    private void abrirEstadisticas() { abrirPanelDashboard(0); }

    @FXML
    private void abrirGestionCaja() { abrirPanelDashboard(1); }

    @FXML
    private void abrirConfiguracion() { abrirPanelDashboard(2); }

    private void abrirPanelDashboard(int pestanaIndex) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-dashboard.fxml"));
            javafx.scene.Parent root = loader.load();

            CajaChicaDashboardController controller = loader.getController();
            // Le pasamos el rootPane principal para que la pestaña de Configuración pueda cambiarle el color
            controller.setMainRootPane(this.rootPane);
            controller.seleccionarPestana(pestanaIndex);

            Stage stage = new Stage();
            stage.setTitle("Panel de Control - Caja Chica");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo cargar el panel de control: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    /**
     * Define el orden fijo (A -> F) en el que deben aparecer las tablas de
     * indicadores en el PDF. Se usa para ordenar listaNormales antes de
     * crear el datasource y así evitar que JasperReports genere una tabla
     * duplicada cuando las filas de un mismo indicador no están contiguas.
     */
    private int ordenIndicador(String tituloIndicador) {
        if (tituloIndicador == null) return 99;
        if (tituloIndicador.startsWith("COMBUSTIBLE")) return 1;          // A
        if (tituloIndicador.startsWith("ALIMENTOS")) return 2;            // B
        if (tituloIndicador.startsWith("BIENES CORRIENTES")) return 3;    // C
        if (tituloIndicador.startsWith("GASTOS NOTARIALES")) return 4;    // D
        if (tituloIndicador.startsWith("SERVICIOS DE MENSAJERIA")) return 5; // E
        if (tituloIndicador.startsWith("OTROS SERVICIOS")) return 6;      // F
        return 99;
    }

    private String getTituloIndicador(String indicador) {
        switch (indicador) {
            case "A":
                return "COMBUSTIBLE PARA COMISIÓN DE SERVICIOS 2.3.1.3.1.1";
            case "B":
                return "ALIMENTOS PARA REUNIONES Y ATENCIONES DE CARÁCTER OFICIAL 2.3.1 1.1 1";
            case "C":
                return "BIENES CORRIENTES NO PROGRAMABLES URGENTES 2.3.1 5. 1 1 Y 2.3.1 5. 1 2";
            case "D":
                return "GASTOS NOTARIALES 2.3.2.6.1.2";
            case "E":
                return "SERVICIOS DE MENSAJERIA NACIONAL 2.3.2.2.3.1";
            case "F":
                return "OTROS SERVICIOS DE TERCEROS URGENTES 2.3.2.7.11.99";
            default:
                return null;
        }
    }

    private record TrabajadorDJ(int personalId, String nombre, String dni, String area) {}
    private String obtenerCargoOficinaDesdePersonal(String nombresApellidos, String dni) {
        String resultado = "NO ESPECIFICADO / NO ESPECIFICADO";
        String sql = "SELECT oficina, centro_costo_oficina FROM personal WHERE nombres_apellidos = ? AND dni = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, nombresApellidos);
            pst.setString(2, dni);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    String oficina = rs.getString("oficina");
                    String cargo = rs.getString("centro_costo_oficina");
                    resultado = (oficina != null ? oficina : "") + " / " + (cargo != null ? cargo : "");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return resultado.toUpperCase();
    }

    // =================================================================================
    // MÉTODOS PARA SEPARAR NOMBRES/APELLIDOS, OBTENER DNI Y CONVERSIÓN A LETRAS
    // =================================================================================
    private String[] separarNombresYApellidos(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) return new String[]{"", ""};
        String[] partes = nombreCompleto.trim().split("\\s+");
        if (partes.length == 1) return new String[]{partes[0], ""};
        if (partes.length == 2) return new String[]{partes[1], partes[0]};
        if (partes.length == 3) return new String[]{partes[2], partes[0] + " " + partes[1]};
        String nombres = partes[0] + " " + partes[1];
        StringBuilder apellidos = new StringBuilder();
        for (int i = 2; i < partes.length; i++) apellidos.append(partes[i]).append(" ");
        return new String[]{apellidos.toString().trim(), nombres};
    }

    private String obtenerDniDesdePersonal(String nombresApellidos) {
        String sql = "SELECT dni FROM personal WHERE nombres_apellidos = ?";
        try (Connection conn = DatabaseManager.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, nombresApellidos);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    String unico = rs.getString("dni");
                    if (!rs.next()) return unico;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "---";
    }

    private String convertirNumero(long n) {
        if (n == 0) return "CERO";
        if (n < 30) return UNIDADES[(int) n];
        if (n < 100) return DECENAS[(int) (n / 10)] + ((n % 10) > 0 ? " Y " + UNIDADES[(int) (n % 10)] : "");
        if (n == 100) return "CIEN";
        if (n < 1000) return CENTENAS[(int) (n / 100)] + ((n % 100) > 0 ? " " + convertirNumero(n % 100) : "");
        if (n < 2000) return "MIL" + ((n % 1000) > 0 ? " " + convertirNumero(n % 1000) : "");
        if (n < 1000000)
            return convertirNumero(n / 1000) + " MIL" + ((n % 1000) > 0 ? " " + convertirNumero(n % 1000) : "");
        if (n < 2000000) return "UN MILLON" + ((n % 1000000) > 0 ? " " + convertirNumero(n % 1000000) : "");
        return convertirNumero(n / 1000000) + " MILLONES" + ((n % 1000000) > 0 ? " " + convertirNumero(n % 1000000) : "");
    }

    private String convertirMontoALetras(double monto) {
        long enteros = (long) Math.floor(monto);
        int decimales = (int) Math.round((monto - enteros) * 100);
        String textoEnteros = (enteros == 0) ? "CERO" : convertirNumero(enteros);
        return textoEnteros + " CON " + String.format("%02d", decimales) + "/100 SOLES";
    }

    private void mostrarVentanaOpcionesExito(String periodo, File archivoPDF) {
        Alert alert = Dialogos.alerta(Alert.AlertType.INFORMATION);
        alert.setTitle("Reporte Generado");
        alert.setHeaderText("Archivo de " + periodo + " generado correctamente.");
        alert.setContentText("El archivo se guardó en:\n" + archivoPDF.getAbsolutePath() + "\n¿Qué desea hacer a continuación?");
        String accionAbrir = archivoPDF.getName().toLowerCase(Locale.ROOT).endsWith(".pdf") ? "Ver / Imprimir PDF" : "Abrir Excel";
        alert.getButtonTypes().setAll(new ButtonType(accionAbrir), new ButtonType("Menú Principal"), new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent()) {
            if (res.get().getText().equals(accionAbrir)) {
                try {
                    if (archivoPDF.exists() && java.awt.Desktop.isDesktopSupported())
                        java.awt.Desktop.getDesktop().open(archivoPDF);
                } catch (Exception ex) {
                    mostrarAlerta("Error", "No se pudo abrir el archivo: " + ex.getMessage(), Alert.AlertType.ERROR);
                }
            } else if (res.get().getText().equals("Menú Principal")) {
                regresarAlMenuPrincipal(null);
            }
        }
    }

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    @FXML
    public void regresarAlMenuPrincipal(ActionEvent event) {
        try {
            Stage stage = null;
            if (event != null && event.getSource() instanceof javafx.scene.Node)
                stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            else if (rootPane != null && rootPane.getScene() != null) stage = (Stage) rootPane.getScene().getWindow();
            if (stage == null) return;
            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/menu-principal.fxml");
            if (menuUrl != null) {
                Parent rootMenu = FXMLLoader.load(menuUrl);
                Scene escenaActual = stage.getScene();
                if (escenaActual != null) NavegacionFinanzas.mostrar(escenaActual, rootMenu, "menu-principal.fxml");
                else stage.setScene(Vistas.escena(rootMenu));
                stage.setTitle("Sistema de Reportes - Menú Principal");
                stage.setMaximized(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirModalApertura() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-apertura.fxml"));
            Parent root = loader.load();
            CajaChicaAperturaController controller = loader.getController();
            controller.setMainController(this);
            Stage stage = new Stage();
            stage.setTitle("Apertura de Nuevo Periodo");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirModalEditar() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-apertura.fxml"));
            Parent root = loader.load();
            CajaChicaAperturaController controller = loader.getController();
            controller.setMainController(this);
            Map<String, Object> datos = CajaChicaDAO.obtenerPeriodoPorId(periodoIdActual);
            if (datos != null) {
                controller.cargarDatosParaEdicion((Integer) datos.get("id"), (String) datos.get("periodo"), (Double) datos.get("monto_apertura"), (String) datos.get("responsable"), (String) datos.get("documento_encargo"), (String) datos.get("fecha_emision"));
            }
            Stage stage = new Stage();
            stage.setTitle("Editar Periodo");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirModalCierre() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-cierre.fxml"));
            Parent root = loader.load();
            CajaChicaCierreController controller = loader.getController();
            controller.setMainController(this);
            controller.cargarDatosCierre(periodoIdActual, lblPeriodo.getText(), lblFondoFijo.getText(), lblTotalGastado.getText(), lblSaldoActual.getText(), lblResponsable.getText());
            Stage stage = new Stage();
            stage.setTitle("Cierre y Arqueo");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirModalVerPeriodos() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-periodos.fxml"));
            Parent root = loader.load();
            CajaChicaPeriodosController controller = loader.getController();
            controller.setMainController(this);
            Stage stage = new Stage();
            stage.setTitle("Historial de Periodos");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirVentanaReposicion() {
        // Usando la variable exacta "periodoIdActual" y verificando si es -1
        if (periodoIdActual == -1) {
            mostrarAlerta("Advertencia", "Debe seleccionar o aperturar un periodo primero.", Alert.AlertType.WARNING);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/CajaChicaReposicion.fxml"));
            Parent root = loader.load();

            CajaChicaReposicionController controller = loader.getController();
            controller.setMainController(this);

            controller.cargarDatosPeriodo(periodoIdActual, lblPeriodo.getText());

            Stage stage = new Stage();
            stage.setTitle("Rendición y Reposición");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "No se pudo abrir la ventana de reposición.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void abrirModalGasto() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/eesppj/sistemareportesapp/caja-chica-gasto.fxml"));
            Parent root = loader.load();
            CajaChicaGastoController controller = loader.getController();
            controller.setPeriodoId(periodoIdActual);
            controller.setMainController(this);
            Stage stage = new Stage();
            stage.setTitle("Registrar Gasto");
            stage.setScene(Vistas.escena(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    public static class FilaReporteCaja {

        private String tituloIndicador;
        private Integer itemNro;
        private String descripcion;
        private BigDecimal monto;

        private String comprobante;
        private String naturalezaNumero;

        private String fecha;

        public String getTituloIndicador() {
            return tituloIndicador;
        }

        public void setTituloIndicador(String tituloIndicador) {
            this.tituloIndicador = tituloIndicador;
        }

        public Integer getItemNro() {
            return itemNro;
        }

        public void setItemNro(Integer itemNro) {
            this.itemNro = itemNro;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }

        public BigDecimal getMonto() {
            return monto;
        }

        public void setMonto(BigDecimal monto) {
            this.monto = monto;
        }

        public String getComprobante() {
            return comprobante;
        }

        public void setComprobante(String comprobante) {
            this.comprobante = comprobante;
        }

        public String getNaturalezaNumero() {
            return naturalezaNumero;
        }

        public void setNaturalezaNumero(String naturalezaNumero) {
            this.naturalezaNumero = naturalezaNumero;
        }

        public String getFecha() {
            return fecha;
        }

        public void setFecha(String fecha) {
            this.fecha = fecha;
        }
    }

    public static class DeclaracionJuradaDTO {
        private String apellidos;
        private String nombres;
        private String dni;
        private String area;
        private BigDecimal total;
        private String totalLetras;
        private JRBeanCollectionDataSource detalleGastos;

        public String getApellidos() {
            return apellidos;
        }

        public void setApellidos(String apellidos) {
            this.apellidos = apellidos;
        }

        public String getNombres() {
            return nombres;
        }

        public void setNombres(String nombres) {
            this.nombres = nombres;
        }

        public String getDni() {
            return dni;
        }

        public void setDni(String dni) {
            this.dni = dni;
        }

        public String getArea() {
            return area;
        }

        public void setArea(String area) {
            this.area = area;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public void setTotal(BigDecimal total) {
            this.total = total;
        }

        public String getTotalLetras() {
            return totalLetras;
        }

        public void setTotalLetras(String totalLetras) {
            this.totalLetras = totalLetras;
        }

        public JRBeanCollectionDataSource getDetalleGastos() {
            return detalleGastos;
        }

        public void setDetalleGastos(JRBeanCollectionDataSource detalleGastos) {
            this.detalleGastos = detalleGastos;
        }

    }
    // =================================================================================
    // GENERACIÓN DE REPORTE EXCEL DIRECTO DE LA BD
    // =================================================================================
// =================================================================================
    // GENERACIÓN DE REPORTE EXCEL (COMPLETO CON NATURALEZA Y DATOS DE PERSONAL)
    // =================================================================================
// =================================================================================
    // GENERACIÓN DE REPORTE EXCEL (COMPLETO CON NATURALEZA Y DATOS DE PERSONAL)
    // =================================================================================
// =================================================================================
    // GENERACIÓN DE REPORTE EXCEL (COMPLETO CON NATURALEZA Y DATOS DE PERSONAL)
    // =================================================================================
    @FXML
    private void generarReporteExcel() {
        try {
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();

            // --- FUENTES (TODO EN Bahnschrift Condensed) ---
            String tipoLetra = "Bahnschrift Condensed";

            org.apache.poi.ss.usermodel.Font fontGeneral = workbook.createFont();
            fontGeneral.setFontName(tipoLetra);

            org.apache.poi.ss.usermodel.Font fontTitulo = workbook.createFont();
            fontTitulo.setFontName(tipoLetra);
            fontTitulo.setBold(true);
            fontTitulo.setFontHeightInPoints((short) 14);
            fontTitulo.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());

            org.apache.poi.ss.usermodel.Font fontCabecera = workbook.createFont();
            fontCabecera.setFontName(tipoLetra);
            fontCabecera.setBold(true);

            org.apache.poi.ss.usermodel.Font fontNegrita = workbook.createFont();
            fontNegrita.setFontName(tipoLetra);
            fontNegrita.setBold(true);

            // --- ESTILOS VISUALES GENERALES ---
            org.apache.poi.ss.usermodel.CellStyle estiloTitulo = workbook.createCellStyle();
            estiloTitulo.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            estiloTitulo.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            estiloTitulo.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            estiloTitulo.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloTitulo.setFont(fontTitulo);
            estiloTitulo.setWrapText(true);

            // Estilo para las cabeceras de tablas (Gris claro - menos colorido)
            org.apache.poi.ss.usermodel.CellStyle estiloCabecera = workbook.createCellStyle();
            estiloCabecera.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
            estiloCabecera.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            estiloCabecera.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            estiloCabecera.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloCabecera.setFont(fontCabecera);
            estiloCabecera.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCabecera.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCabecera.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCabecera.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCabecera.setWrapText(true);

            // Estilo para los datos de la tabla
            org.apache.poi.ss.usermodel.CellStyle estiloCelda = workbook.createCellStyle();
            estiloCelda.setFont(fontGeneral);
            estiloCelda.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCelda.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCelda.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCelda.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloCelda.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloCelda.setWrapText(true);

            org.apache.poi.ss.usermodel.DataFormat format = workbook.createDataFormat();

            org.apache.poi.ss.usermodel.CellStyle estiloMoneda = workbook.createCellStyle();
            estiloMoneda.cloneStyleFrom(estiloCelda);
            estiloMoneda.setDataFormat(format.getFormat("#,##0.00"));

            // --- ESTILOS PARA RESUMEN FINANCIERO (COLORES ESPECÍFICOS) ---
            org.apache.poi.ss.usermodel.CellStyle estiloFondoFijo = workbook.createCellStyle();
            estiloFondoFijo.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.PALE_BLUE.getIndex());
            estiloFondoFijo.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            estiloFondoFijo.setFont(fontNegrita);
            estiloFondoFijo.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            estiloFondoFijo.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloFondoFijo.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloFondoFijo.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloFondoFijo.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloFondoFijo.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloFondoFijo.setWrapText(true);

            org.apache.poi.ss.usermodel.CellStyle estiloFondoFijoMoneda = workbook.createCellStyle();
            estiloFondoFijoMoneda.cloneStyleFrom(estiloFondoFijo);
            estiloFondoFijoMoneda.setDataFormat(format.getFormat("\"S/\" #,##0.00"));

            org.apache.poi.ss.usermodel.CellStyle estiloGasto = workbook.createCellStyle();
            estiloGasto.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.ROSE.getIndex());
            estiloGasto.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            estiloGasto.setFont(fontNegrita);
            estiloGasto.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            estiloGasto.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloGasto.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloGasto.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloGasto.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloGasto.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloGasto.setWrapText(true);

            org.apache.poi.ss.usermodel.CellStyle estiloGastoMoneda = workbook.createCellStyle();
            estiloGastoMoneda.cloneStyleFrom(estiloGasto);
            estiloGastoMoneda.setDataFormat(format.getFormat("\"S/\" #,##0.00"));

            org.apache.poi.ss.usermodel.CellStyle estiloSaldo = workbook.createCellStyle();
            estiloSaldo.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.LIGHT_GREEN.getIndex());
            estiloSaldo.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            estiloSaldo.setFont(fontNegrita);
            estiloSaldo.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            estiloSaldo.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
            estiloSaldo.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloSaldo.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloSaldo.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloSaldo.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            estiloSaldo.setWrapText(true);

            org.apache.poi.ss.usermodel.CellStyle estiloSaldoMoneda = workbook.createCellStyle();
            estiloSaldoMoneda.cloneStyleFrom(estiloSaldo);
            estiloSaldoMoneda.setDataFormat(format.getFormat("\"S/\" #,##0.00"));

            // Estilos para totales al pie de tabla
            org.apache.poi.ss.usermodel.CellStyle estiloTotalesL = workbook.createCellStyle();
            estiloTotalesL.cloneStyleFrom(estiloCelda);
            estiloTotalesL.setFont(fontNegrita);
            estiloTotalesL.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.RIGHT);

            org.apache.poi.ss.usermodel.CellStyle estiloTotalesV = workbook.createCellStyle();
            estiloTotalesV.cloneStyleFrom(estiloTotalesL);
            estiloTotalesV.setDataFormat(format.getFormat("#,##0.00"));
            estiloTotalesV.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.RIGHT);

            // 2. Extraer TODOS los periodos
            String sqlPeriodos = "SELECT id, periodo, responsable, monto_apertura, total_gastado, saldo_actual, fecha_emision, documento_encargo FROM caja_chica_periodos ORDER BY id ASC";

            try (java.sql.Connection conn = DatabaseManager.getConnection();
                 java.sql.PreparedStatement pstPer = conn.prepareStatement(sqlPeriodos);
                 java.sql.ResultSet rsPer = pstPer.executeQuery()) {

                boolean hayPeriodos = false;

                while (rsPer.next()) {
                    hayPeriodos = true;
                    int idPeriodo = rsPer.getInt("id");
                    String periodoNombre = rsPer.getString("periodo");
                    String responsable = rsPer.getString("responsable");
                    String fechaApertura = rsPer.getString("fecha_emision");
                    String docEncargo = rsPer.getString("documento_encargo");

                    double fondoFijo = rsPer.getDouble("monto_apertura");
                    double gastoPeriodo = rsPer.getDouble("total_gastado");
                    double saldoActual = rsPer.getDouble("saldo_actual");

                    String nombreHoja = periodoNombre.replaceAll("[:\\\\/*?|\\[\\]]", "-");
                    if (nombreHoja.length() > 31) nombreHoja = nombreHoja.substring(0, 31);

                    org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet(nombreHoja);
                    int rowNum = 0;

                    // Título Principal
                    org.apache.poi.ss.usermodel.Row rowT = sheet.createRow(rowNum++);
                    rowT.setHeightInPoints(25);
                    org.apache.poi.ss.usermodel.Cell cellT = rowT.createCell(0);
                    cellT.setCellValue("REPORTE DE CAJA CHICA - PERIODO: " + periodoNombre);
                    cellT.setCellStyle(estiloTitulo);
                    sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum - 1, rowNum - 1, 0, 11));

                    org.apache.poi.ss.usermodel.CellStyle estiloNegritaDato = workbook.createCellStyle();
                    estiloNegritaDato.setFont(fontNegrita);

                    // Datos generales
                    org.apache.poi.ss.usermodel.Row rowR = sheet.createRow(rowNum++);
                    rowR.createCell(0).setCellValue("RESPONSABLE:"); rowR.getCell(0).setCellStyle(estiloNegritaDato);
                    org.apache.poi.ss.usermodel.Cell cResp = rowR.createCell(1); cResp.setCellValue(responsable != null ? responsable : "-"); cResp.setCellStyle(workbook.createCellStyle()); cResp.getCellStyle().setFont(fontGeneral);

                    org.apache.poi.ss.usermodel.Row rowF = sheet.createRow(rowNum++);
                    rowF.createCell(0).setCellValue("FECHA APERTURA:"); rowF.getCell(0).setCellStyle(estiloNegritaDato);
                    org.apache.poi.ss.usermodel.Cell cFech = rowF.createCell(1); cFech.setCellValue(fechaApertura != null ? fechaApertura : "-"); cFech.setCellStyle(workbook.createCellStyle()); cFech.getCellStyle().setFont(fontGeneral);

                    org.apache.poi.ss.usermodel.Row rowDE = sheet.createRow(rowNum++);
                    rowDE.createCell(0).setCellValue("DOC. ENCARGO:"); rowDE.getCell(0).setCellStyle(estiloNegritaDato);
                    org.apache.poi.ss.usermodel.Cell cEnc = rowDE.createCell(1); cEnc.setCellValue(docEncargo != null ? docEncargo : "-"); cEnc.setCellStyle(workbook.createCellStyle()); cEnc.getCellStyle().setFont(fontGeneral);

                    rowNum++; // Fila vacía

                    // =====================================================================
                    // BLOQUE RESUMEN FINANCIERO (CON SEPARACIONES DE 1 CASILLA)
                    // =====================================================================
                    org.apache.poi.ss.usermodel.Row rowFondo = sheet.createRow(rowNum++);
                    rowFondo.setHeightInPoints(30);

                    // 1. Fondo Fijo (Celdas 0 y 1)
                    org.apache.poi.ss.usermodel.Cell cFF_L = rowFondo.createCell(0); cFF_L.setCellValue("FONDO FIJO:"); cFF_L.setCellStyle(estiloFondoFijo);
                    org.apache.poi.ss.usermodel.Cell cFF_V = rowFondo.createCell(1); cFF_V.setCellValue(fondoFijo); cFF_V.setCellStyle(estiloFondoFijoMoneda);
                    // Celda 2: ESPACIO VACÍO

                    // 2. Gasto Periodo (Celdas 3 y 4)
                    org.apache.poi.ss.usermodel.Cell cGP_L = rowFondo.createCell(3); cGP_L.setCellValue("GASTO PERIODO:"); cGP_L.setCellStyle(estiloGasto);
                    org.apache.poi.ss.usermodel.Cell cGP_V = rowFondo.createCell(4); cGP_V.setCellValue(gastoPeriodo); cGP_V.setCellStyle(estiloGastoMoneda);
                    // Celda 5: ESPACIO VACÍO

                    // 3. Saldo Disponible (Celdas 6 y 7)
                    org.apache.poi.ss.usermodel.Cell cSD_L = rowFondo.createCell(6); cSD_L.setCellValue("SALDO\nDISPONIBLE:"); cSD_L.setCellStyle(estiloSaldo);
                    org.apache.poi.ss.usermodel.Cell cSD_V = rowFondo.createCell(7); cSD_V.setCellValue(saldoActual); cSD_V.setCellStyle(estiloSaldoMoneda);

                    rowNum++; // Fila vacía antes de las tablas

                    // 3. Extraer Gastos
                    String sqlGastos = "SELECT g.indicador, g.fecha_registro, g.fecha_emision, g.tipo_comprobante, g.naturaleza_comprobante, g.numero_comprobante, " +
                            "g.descripcion, g.op_gravada, g.igv, g.importe_total, g.situacion, g.es_declaracion_jurada, " +
                            "g.dj_dni, g.dj_nombres, p.ruc, p.senores " +
                            "FROM caja_chica_gastos g " +
                            "LEFT JOIN proveedores_caja_chica p ON g.proveedor_id = p.id " +
                            "WHERE g.periodo_id = ? ORDER BY g.indicador ASC, g.fecha_registro ASC";

                    try (java.sql.PreparedStatement pstG = conn.prepareStatement(sqlGastos)) {
                        pstG.setInt(1, idPeriodo);
                        try (java.sql.ResultSet rsG = pstG.executeQuery()) {

                            String indicadorActual = "";
                            double totalIndicador = 0.0;
                            String[] cabeceras = {"SITUACIÓN", "F. REGISTRO", "F. EMISIÓN", "TIPO COMP.", "NATURALEZA", "NRO COMP.", "RUC/DNI", "PROVEEDOR/TRABAJADOR", "DESCRIPCIÓN", "OP. GRAV", "IGV", "TOTAL"};

                            while (rsG.next()) {
                                String ind = rsG.getString("indicador");

                                if (!ind.equals(indicadorActual)) {
                                    // Poner totales de la tabla anterior
                                    if (!indicadorActual.isEmpty()) {
                                        org.apache.poi.ss.usermodel.Row rowTot = sheet.createRow(rowNum++);
                                        org.apache.poi.ss.usermodel.Cell cellTotL = rowTot.createCell(10);
                                        cellTotL.setCellValue("TOTAL:"); cellTotL.setCellStyle(estiloTotalesL);

                                        org.apache.poi.ss.usermodel.Cell cellTotV = rowTot.createCell(11);
                                        cellTotV.setCellValue(totalIndicador); cellTotV.setCellStyle(estiloTotalesV);
                                        rowNum++; // Fila vacía entre secciones
                                    }

                                    indicadorActual = ind;
                                    totalIndicador = 0.0;

                                    String tituloInd = ind.equals("DJ") ? "DECLARACIÓN JURADA" : getTituloIndicador(ind);
                                    if (tituloInd == null) tituloInd = "OTROS GASTOS";

                                    // Cabecera de la Sección
                                    org.apache.poi.ss.usermodel.Row rowInd = sheet.createRow(rowNum++);
                                    for (int colComb = 0; colComb <= 11; colComb++) {
                                        org.apache.poi.ss.usermodel.Cell cAux = rowInd.createCell(colComb);
                                        cAux.setCellStyle(estiloCabecera);
                                        if (colComb == 0) cAux.setCellValue("SECCIÓN: " + tituloInd);
                                    }
                                    sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum - 1, rowNum - 1, 0, 11));

                                    // Columnas
                                    org.apache.poi.ss.usermodel.Row rowCab = sheet.createRow(rowNum++);
                                    for (int i = 0; i < cabeceras.length; i++) {
                                        org.apache.poi.ss.usermodel.Cell c = rowCab.createCell(i);
                                        c.setCellValue(cabeceras[i]); c.setCellStyle(estiloCabecera);
                                    }
                                }

                                org.apache.poi.ss.usermodel.Row rowGastoFila = sheet.createRow(rowNum++);
                                int col = 0;

                                org.apache.poi.ss.usermodel.Cell cSit = rowGastoFila.createCell(col++); cSit.setCellValue(rsG.getString("situacion")); cSit.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cFReg = rowGastoFila.createCell(col++); cFReg.setCellValue(rsG.getString("fecha_registro") != null ? rsG.getString("fecha_registro").split(" ")[0] : ""); cFReg.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cFEm = rowGastoFila.createCell(col++); cFEm.setCellValue(rsG.getString("fecha_emision")); cFEm.setCellStyle(estiloCelda);

                                String tipoC = "", numC = "", docP = "", nomP = "", natC = "";

                                natC = rsG.getString("naturaleza_comprobante");
                                if (natC == null || natC.equals("-")) {
                                    natC = "";
                                }

                                if (rsG.getInt("es_declaracion_jurada") == 1 || "DJ".equals(ind)) {
                                    tipoC = "Declaración Jurada"; numC = "S/N";

                                    String nTrab = rsG.getString("dj_nombres");
                                    if (nTrab == null || nTrab.trim().isEmpty()) nTrab = rsG.getString("senores");
                                    nomP = (nTrab != null) ? nTrab : "-";

                                    String dTrab = rsG.getString("dj_dni");
                                    if (dTrab == null || dTrab.trim().isEmpty()) dTrab = obtenerDniDesdePersonal(nomP);

                                    if (dTrab == null || dTrab.startsWith("S/R-") || dTrab.equals("---")) docP = "-";
                                    else docP = dTrab;

                                } else {
                                    tipoC = rsG.getString("tipo_comprobante");
                                    numC = rsG.getString("numero_comprobante");
                                    nomP = rsG.getString("senores") != null ? rsG.getString("senores") : "-";

                                    String rucProv = rsG.getString("ruc");
                                    if (rucProv == null || rucProv.startsWith("S/R-")) docP = "-";
                                    else docP = rucProv;
                                }

                                org.apache.poi.ss.usermodel.Cell cTipo = rowGastoFila.createCell(col++); cTipo.setCellValue(tipoC); cTipo.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cNat = rowGastoFila.createCell(col++); cNat.setCellValue(natC); cNat.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cNum = rowGastoFila.createCell(col++); cNum.setCellValue(numC); cNum.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cDoc = rowGastoFila.createCell(col++); cDoc.setCellValue(docP); cDoc.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cNom = rowGastoFila.createCell(col++); cNom.setCellValue(nomP); cNom.setCellStyle(estiloCelda);
                                org.apache.poi.ss.usermodel.Cell cDesc = rowGastoFila.createCell(col++); cDesc.setCellValue(rsG.getString("descripcion")); cDesc.setCellStyle(estiloCelda);

                                org.apache.poi.ss.usermodel.Cell cOp = rowGastoFila.createCell(col++); cOp.setCellValue(rsG.getDouble("op_gravada")); cOp.setCellStyle(estiloMoneda);
                                org.apache.poi.ss.usermodel.Cell cIgv = rowGastoFila.createCell(col++); cIgv.setCellValue(rsG.getDouble("igv")); cIgv.setCellStyle(estiloMoneda);

                                double totalG = rsG.getDouble("importe_total");
                                org.apache.poi.ss.usermodel.Cell cTot = rowGastoFila.createCell(col++); cTot.setCellValue(totalG); cTot.setCellStyle(estiloMoneda);

                                totalIndicador += totalG;
                            }

                            // Total de la última tabla procesada
                            if (!indicadorActual.isEmpty()) {
                                org.apache.poi.ss.usermodel.Row rowTot = sheet.createRow(rowNum++);
                                org.apache.poi.ss.usermodel.Cell cellTotL = rowTot.createCell(10);
                                cellTotL.setCellValue("TOTAL:"); cellTotL.setCellStyle(estiloTotalesL);

                                org.apache.poi.ss.usermodel.Cell cellTotV = rowTot.createCell(11);
                                cellTotV.setCellValue(totalIndicador); cellTotV.setCellStyle(estiloTotalesV);
                            }
                        }
                    }

                    // --- AJUSTE ESTÉTICO Y FIJO DE COLUMNAS (Para trabajar con Wrap Text) ---
                    sheet.setColumnWidth(0, 12 * 256); // SITUACIÓN (Fondo Fijo Label)
                    sheet.setColumnWidth(1, 12 * 256); // F. REGISTRO (Fondo Fijo Valor)
                    sheet.setColumnWidth(2,  4 * 256); // F. EMISIÓN (Espacio vacío, columna más angosta)
                    sheet.setColumnWidth(3, 16 * 256); // TIPO COMP. (Gasto Periodo Label)
                    sheet.setColumnWidth(4, 15 * 256); // NATURALEZA (Gasto Periodo Valor)
                    sheet.setColumnWidth(5,  4 * 256); // NRO COMP. (Espacio vacío, columna más angosta)
                    sheet.setColumnWidth(6, 12 * 256); // RUC/DNI (Saldo Disponible Label)
                    sheet.setColumnWidth(7, 24 * 256); // PROVEEDOR/TRABAJADOR (Saldo Disponible Valor)
                    sheet.setColumnWidth(8, 35 * 256); // DESCRIPCIÓN
                    sheet.setColumnWidth(9, 11 * 256); // OP. GRAV
                    sheet.setColumnWidth(10, 11 * 256); // IGV
                    sheet.setColumnWidth(11, 13 * 256); // TOTAL
                }

                if (!hayPeriodos) {
                    mostrarAlerta("Sin Datos", "No hay periodos de Caja Chica registrados para exportar.", javafx.scene.control.Alert.AlertType.WARNING);
                    workbook.close();
                    return;
                }
            }

            java.io.File directorio = new java.io.File("Finanzas/Reportes_Excel/Caja_Chica");
            if (!directorio.exists()) directorio.mkdirs();

            String timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String nombreArchivo = "Finanzas/Reportes_Excel/Caja_Chica/Historial_Completo_" + timestamp + ".xlsx";

            try (java.io.FileOutputStream fileOut = new java.io.FileOutputStream(nombreArchivo)) {
                workbook.write(fileOut);
            }
            workbook.close();

            java.io.File archivoGenerado = new java.io.File(nombreArchivo);
            mostrarVentanaOpcionesExito("HISTORIAL COMPLETO", archivoGenerado);

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error", "Ocurrió un error al generar el archivo Excel: " + e.getMessage(), javafx.scene.control.Alert.AlertType.ERROR);
        }
    }
    // =================================================================================
    // DTO Exclusivo para la tabla de Excel
    public static class FilaExcelDTO {
        private String indicador;
        private String fechaRegistro;
        private String fechaEmision;
        private String tipoComprobante;
        private String nroComprobante;
        private String docProveedor;
        private String nombreProveedor;
        private String descripcion;
        private BigDecimal opGravada;
        private BigDecimal igv;
        private BigDecimal total;
        private String situacion;

        public String getIndicador() { return indicador; }
        public void setIndicador(String indicador) { this.indicador = indicador; }
        public String getFechaRegistro() { return fechaRegistro; }
        public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }
        public String getFechaEmision() { return fechaEmision; }
        public void setFechaEmision(String fechaEmision) { this.fechaEmision = fechaEmision; }
        public String getTipoComprobante() { return tipoComprobante; }
        public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }
        public String getNroComprobante() { return nroComprobante; }
        public void setNroComprobante(String nroComprobante) { this.nroComprobante = nroComprobante; }
        public String getDocProveedor() { return docProveedor; }
        public void setDocProveedor(String docProveedor) { this.docProveedor = docProveedor; }
        public String getNombreProveedor() { return nombreProveedor; }
        public void setNombreProveedor(String nombreProveedor) { this.nombreProveedor = nombreProveedor; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
        public BigDecimal getOpGravada() { return opGravada; }
        public void setOpGravada(BigDecimal opGravada) { this.opGravada = opGravada; }
        public BigDecimal getIgv() { return igv; }
        public void setIgv(BigDecimal igv) { this.igv = igv; }
        public BigDecimal getTotal() { return total; }
        public void setTotal(BigDecimal total) { this.total = total; }
        public String getSituacion() { return situacion; }
        public void setSituacion(String situacion) { this.situacion = situacion; }
    }
}
