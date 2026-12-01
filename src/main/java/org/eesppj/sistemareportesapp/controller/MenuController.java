package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Apariencia;
import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Navegacion;
import org.eesppj.sistemareportesapp.ui.Paginador;
import org.eesppj.sistemareportesapp.ui.Refrescable;
import org.eesppj.sistemareportesapp.ui.Tablas;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.ArticuloDAO;
import org.eesppj.sistemareportesapp.db.DatabaseManager;
import org.eesppj.sistemareportesapp.model.Articulo;
import org.eesppj.sistemareportesapp.service.ExcelExportService;
import org.eesppj.sistemareportesapp.util.SesionActual;

import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MenuController implements Initializable, Refrescable {

    @FXML private BorderPane rootPane;
    @FXML private Label lblPeriodoActual;
    @FXML private ImageView imgLogoMenu;
    @FXML private Label lblFechaActual, lblTotalServicio, lblTotalCompra, lblTotalPecosa, lblStockCritico;

    // Tabla de Alertas
    @FXML private TableView<Articulo> tablaAlertasStock;
    @FXML private TableColumn<Articulo, Integer> colAlertaId;
    @FXML private TableColumn<Articulo, String> colAlertaDesc, colAlertaUnidad, colAlertaEstado;
    @FXML private TableColumn<Articulo, Double> colAlertaStock;

    private final ArticuloDAO articuloDAO = new ArticuloDAO();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Guardia de seguridad: el Menú Principal solo debe ser accesible con sesión iniciada.
        if (!SesionActual.haySesionActiva()) {
            Platform.runLater(this::irALoginPorSeguridad);
            return;
        }

        cargarLogo();
        configurarFecha();
        configurarTablaAlertas();
        Tablas.preparar(tablaAlertasStock);
        Tablas.estado(colAlertaEstado);
        actualizarDashboard(null);

        // Maximizar al iniciar sin tapar barra de tareas
        Platform.runLater(() -> {
            if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getWindow() != null) {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setMaximized(true);
            }
        });
    }

    /**
     * Redirige a la pantalla de login si se intenta acceder al menú principal sin haber
     * iniciado sesión (por ejemplo, si se recarga esta vista directamente).
     */
    private void irALoginPorSeguridad() {
        try {
            if (rootPane == null || rootPane.getScene() == null || rootPane.getScene().getWindow() == null) return;
            Stage stage = (Stage) rootPane.getScene().getWindow();

            URL loginUrl = getClass().getResource("/org/eesppj/sistemareportesapp/login.fxml");
            if (loginUrl == null) loginUrl = getClass().getResource("/login.fxml");
            if (loginUrl == null) return;

            Parent rootLogin = FXMLLoader.load(loginUrl);
            stage.setScene(new Scene(rootLogin, 950, 560));
            Apariencia.aplicar(stage.getScene());
            stage.setMaximized(false);
            stage.setTitle("Sistema de Reportes - Iniciar Sesión");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cargarLogo() {
        try {
            Image imagenCargada = null;

            // 1. Búsqueda relativa a la clase
            InputStream is = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/images/logo_eesppj.png");
            if (is == null) is = getClass().getResourceAsStream("/images/logo_eesppj.png");
            if (is == null) is = getClass().getResourceAsStream("/org/eesppj/sistemareportesapp/logo_eesppj.png");
            if (is == null) is = getClass().getResourceAsStream("/logo_eesppj.png");

            // 2. Búsqueda relativa al ClassLoader
            if (is == null) {
                ClassLoader cl = getClass().getClassLoader();
                is = cl.getResourceAsStream("org/eesppj/sistemareportesapp/images/logo_eesppj.png");
                if (is == null) is = cl.getResourceAsStream("images/logo_eesppj.png");
                if (is == null) is = cl.getResourceAsStream("org/eesppj/sistemareportesapp/logo_eesppj.png");
                if (is == null) is = cl.getResourceAsStream("logo_eesppj.png");
            }

            if (is != null) {
                imagenCargada = new Image(is);
            } else {
                // 3. Respaldo directo en disco para desarrollo en IntelliJ
                File[] posiblesRutas = new File[] {
                        new File("src/main/resources/org/eesppj/sistemareportesapp/images/logo_eesppj.png"),
                        new File("src/main/resources/images/logo_eesppj.png"),
                        new File("src/main/resources/org/eesppj/sistemareportesapp/logo_eesppj.png"),
                        new File("src/main/resources/logo_eesppj.png"),
                        new File("logo_eesppj.png")
                };

                for (File f : posiblesRutas) {
                    if (f.exists()) {
                        imagenCargada = new Image(f.toURI().toString());
                        break;
                    }
                }
            }

            if (imagenCargada != null && imgLogoMenu != null) {
                imgLogoMenu.setImage(imagenCargada);
                imgLogoMenu.setFitWidth(150.0);
                imgLogoMenu.setFitHeight(48.0);
                imgLogoMenu.setPreserveRatio(true);
                imgLogoMenu.setSmooth(true);
            } else {
                System.out.println(" AVISO: No se encontró logo_eesppj.png en ninguna de las rutas esperadas.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void configurarFecha() {
        LocalDate hoy = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "ES"));
        String fechaTexto = hoy.format(fmt);
        lblFechaActual.setText(fechaTexto.substring(0, 1).toUpperCase() + fechaTexto.substring(1));
    }

    private void configurarTablaAlertas() {
        colAlertaId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colAlertaDesc.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colAlertaUnidad.setCellValueFactory(new PropertyValueFactory<>("unidadMedida"));
        colAlertaStock.setCellValueFactory(new PropertyValueFactory<>("stock"));

        colAlertaEstado.setCellValueFactory(cellData -> {
            double stock = cellData.getValue().getStock();
            if (stock <= 0) return new SimpleStringProperty(" AGOTADO");
            if (stock <= 5) return new SimpleStringProperty(" CRÍTICO");
            return new SimpleStringProperty(" BAJO");
        });
    }

    @FXML
    public void actualizarDashboard(ActionEvent event) {
        lblPeriodoActual.setText(new org.eesppj.sistemareportesapp.dao.PeriodoDAO().activo().toString());
        lblTotalServicio.setText(String.valueOf(contarRegistros("ordenes_servicio")));
        lblTotalCompra.setText(String.valueOf(contarRegistros("ordenes_compra")));
        lblTotalPecosa.setText(String.valueOf(contarRegistros("reportes")));

        List<Articulo> todos = articuloDAO.obtenerTodos();
        ObservableList<Articulo> criticos = FXCollections.observableArrayList();
        for (Articulo a : todos) {
            if (a.getStock() <= 5) {
                criticos.add(a);
            }
        }
        tablaAlertasStock.setItems(criticos);
        lblStockCritico.setText(String.valueOf(criticos.size()));
    }

    private int contarRegistros(String tabla) {
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tabla + " WHERE periodo_id=" + new org.eesppj.sistemareportesapp.dao.PeriodoDAO().activo().id())) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudieron consultar los contadores", e); }
        return 0;
    }

    @FXML void iniciarNuevoPeriodo(ActionEvent event) {
        try { if(org.eesppj.sistemareportesapp.ui.InicioPeriodo.iniciar())actualizarDashboard(null); }
        catch(Exception e) { org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo iniciar el periodo", e); }
    }

    // ================== DIÁLOGO EXPORTAR A EXCEL (CON PLANTILLA Y SELECCIÓN) ==================
    @FXML
    void abrirModalExportarExcel(ActionEvent event) {
        Dialog<Void> dialog = Dialogos.dialogo();
        dialog.setTitle("Exportar Reporte General a Excel");
        dialog.setHeaderText("Seleccione los datos y hojas que incluirá la plantilla de Excel:");
        dialog.getDialogPane().setPrefWidth(Math.min(1020, javafx.stage.Screen.getPrimary().getVisualBounds().getWidth()-80));

        ButtonType btnExportar = new ButtonType(" Generar Archivo Excel", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnExportar, ButtonType.CANCEL);

        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("card");

        CheckBox chkInventario = new CheckBox("  Inventario de Artículos y Control de Stocks");
        CheckBox chkBanda = new CheckBox("  Inventario de Banda Sinfónica");
        chkBanda.setId("chkInventarioBanda");
        CheckBox chkServicio = new CheckBox("  Órdenes de Servicio (Historial Completo)");
        CheckBox chkCompra = new CheckBox("  Órdenes de Compra (Historial Completo)");
        CheckBox chkPecosa = new CheckBox("  Pedidos - Comprobantes de Salida (PECOSA)");
        CheckBox chkPersonal = new CheckBox("  Directorio de Personal y Áreas");
        CheckBox chkProveedores = new CheckBox("  Directorio de Proveedores");

        var periodosExcel = new org.eesppj.sistemareportesapp.dao.PeriodoDAO();
        ComboBox<org.eesppj.sistemareportesapp.model.Periodo> periodoServicio = selectorPeriodoExcel("periodoExcelServicio", chkServicio, periodosExcel);
        ComboBox<org.eesppj.sistemareportesapp.model.Periodo> periodoCompra = selectorPeriodoExcel("periodoExcelCompra", chkCompra, periodosExcel);
        ComboBox<org.eesppj.sistemareportesapp.model.Periodo> periodoPecosa = selectorPeriodoExcel("periodoExcelPecosa", chkPecosa, periodosExcel);

        chkInventario.setSelected(false);
        chkServicio.setSelected(false);
        chkCompra.setSelected(false);
        chkPecosa.setSelected(false);
        chkPersonal.setSelected(false);
        chkProveedores.setSelected(false);

        content.getChildren().addAll(
                new Label("Marque los módulos que desea incorporar:"),
                chkInventario, chkBanda, filaPeriodoExcel(chkServicio, periodoServicio), filaPeriodoExcel(chkCompra, periodoCompra),
                filaPeriodoExcel(chkPecosa, periodoPecosa), chkPersonal, chkProveedores
        );
        for (CheckBox opcion : java.util.List.of(chkInventario,chkBanda,chkServicio,chkCompra,chkPecosa,chkPersonal,chkProveedores)) {
            opcion.setWrapText(true);
            opcion.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            opcion.setMaxWidth(Double.MAX_VALUE);
        }

        dialog.getDialogPane().setContent(content);

        dialog.getDialogPane().lookupButton(btnExportar).addEventFilter(ActionEvent.ACTION, evento -> {
            if (java.util.List.of(chkInventario, chkBanda, chkServicio, chkCompra, chkPecosa, chkPersonal, chkProveedores)
                    .stream().noneMatch(CheckBox::isSelected)) {
                evento.consume();
                org.eesppj.sistemareportesapp.ui.ExportacionExcel.seleccionRequerida("un módulo");
                return;
            }
            if (!procesarExportacionExcel(chkServicio.isSelected(), chkCompra.isSelected(), chkPecosa.isSelected(),
                    chkInventario.isSelected(), chkPersonal.isSelected(), chkProveedores.isSelected(), chkBanda.isSelected(),
                    periodoServicio.getValue(), periodoCompra.getValue(), periodoPecosa.getValue()))
                evento.consume();
        });
        dialog.showAndWait();
    }

    private ComboBox<org.eesppj.sistemareportesapp.model.Periodo> selectorPeriodoExcel(String id, CheckBox check,
            org.eesppj.sistemareportesapp.dao.PeriodoDAO periodos) {
        var combo = new ComboBox<org.eesppj.sistemareportesapp.model.Periodo>();
        combo.setId(id); combo.getItems().setAll(periodos.todos()); combo.setValue(periodos.activo());
        combo.setPrefWidth(250); combo.setMinWidth(210);
        combo.disableProperty().bind(check.selectedProperty().not());
        return combo;
    }

    private HBox filaPeriodoExcel(CheckBox check, ComboBox<?> periodo) {
        HBox fila = new HBox(16, check, periodo); fila.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(check, javafx.scene.layout.Priority.ALWAYS); check.setMinWidth(0);
        return fila;
    }

    private boolean procesarExportacionExcel(boolean serv, boolean comp, boolean pec, boolean inv, boolean per, boolean prov, boolean banda,
            org.eesppj.sistemareportesapp.model.Periodo servicio, org.eesppj.sistemareportesapp.model.Periodo compra,
            org.eesppj.sistemareportesapp.model.Periodo pecosa) {
        String descripcion = "Reporte General EESPPJ: módulos seleccionados.";
        if (serv) descripcion += "\nServicio: " + servicio;
        if (comp) descripcion += "\nCompra: " + compra;
        if (pec) descripcion += "\nPECOSA: " + pecosa;
        return org.eesppj.sistemareportesapp.ui.ExportacionExcel.generar(descripcion,
                "Reporte_General_EESPPJ", archivo -> ExcelExportService.exportarReportePeriodos(archivo, serv, comp, pec, inv, per, prov, banda,
                    servicio.id(), compra.id(), pecosa.id()));
    }

    // ================== HISTORIAL DE PDFS CON CIERRE INTELIGENTE ==================
    @FXML
    void abrirModalVisorPdfs(ActionEvent event) {
        Dialog<Void> dialog = Dialogos.dialogo();
        dialog.setTitle("Historial de Documentos PDF Generados");
        dialog.setHeaderText("Seleccione un archivo para visualizarlo e imprimirlo:");

        ButtonType btnCerrar = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(btnCerrar);

        VBox box = new VBox(12);
        box.setPrefWidth(740);
        dialog.getDialogPane().setPrefWidth(800);
        box.setPrefHeight(380);
        box.setPadding(new Insets(10));

        ComboBox<org.eesppj.sistemareportesapp.model.Periodo> cmbPeriodoPdf=new ComboBox<>();
        cmbPeriodoPdf.setId("cmbPeriodoPdf");cmbPeriodoPdf.getItems().setAll(new org.eesppj.sistemareportesapp.dao.PeriodoDAO().todos());
        cmbPeriodoPdf.setValue(new org.eesppj.sistemareportesapp.dao.PeriodoDAO().activo());
        cmbPeriodoPdf.setPrefWidth(380);
        HBox periodoPdf=new HBox(12,new Label("Periodo:"),cmbPeriodoPdf);
        HBox topFiltros = new HBox(10);
        ComboBox<String> cmbFiltro = new ComboBox<>(FXCollections.observableArrayList("Todos", "Órdenes de Servicio", "Órdenes de Compra", "Pedidos Salida (PECOSA)", "Fichas de Asignación"));
        cmbFiltro.setValue("Todos");
        TextField txtBuscarPdf = new TextField();
        txtBuscarPdf.setId("txtBuscarPdf");
        txtBuscarPdf.setPromptText("Buscar por número o nombre...");
        HBox.setHgrow(txtBuscarPdf, javafx.scene.layout.Priority.ALWAYS);
        topFiltros.getChildren().addAll(new Label("Tipo:"), cmbFiltro, txtBuscarPdf);

        ListView<File> listaPdfs = new ListView<>();
        listaPdfs.setId("listaPdfs");
        Paginador<File> paginasPdf = new Paginador<>();
        listaPdfs.setItems(paginasPdf.visibles());

        // === EL ÚNICO CAMBIO ESTÁ AQUÍ ADENTRO ===
        Runnable recargarPdfs = () -> {
            List<File> todosLosPdfs = new ArrayList<>();
            File carpetaReportes = org.eesppj.sistemareportesapp.service.RutasPeriodo.pdf(cmbPeriodoPdf.getValue().id()).toFile();

            // 1. Entramos a la carpeta Reportes y escaneamos sus subcarpetas
            if (carpetaReportes.exists() && carpetaReportes.isDirectory()) {
                File[] contenidos = carpetaReportes.listFiles();
                if (contenidos != null) {
                    for (File f : contenidos) {
                        if (f.isDirectory()) {
                            // Si encuentra subcarpetas (ej. Orden_Compra), busca los PDFs adentro
                            File[] pdfs = f.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));
                            if (pdfs != null) todosLosPdfs.addAll(Arrays.asList(pdfs));
                        } else if (f.getName().toLowerCase().endsWith(".pdf")) {
                            // Por si algún PDF se guardó suelto en la raíz de Reportes
                            todosLosPdfs.add(f);
                        }
                    }
                }
            }

            ObservableList<File> list = FXCollections.observableArrayList();
            String f = cmbFiltro.getValue();
            String busqueda = txtBuscarPdf.getText().trim().toLowerCase();

            // 2. Filtramos la lista consolidada de PDFs
            for (File a : todosLosPdfs) {
                String name = a.getName().toLowerCase();
                boolean coincideTipo = "Todos".equals(f) ||
                        ("Órdenes de Servicio".equals(f) && name.contains("servicio")) ||
                        ("Órdenes de Compra".equals(f) && name.contains("compra")) ||
                        ("Pedidos Salida (PECOSA)".equals(f) && (name.contains("salida") || name.contains("pecosa"))) ||
                        ("Fichas de Asignación".equals(f) && name.startsWith("ficha_asignacion_"));

                boolean coincideTexto = busqueda.isEmpty() || name.contains(busqueda);

                if (coincideTipo && coincideTexto) {
                    list.add(a);
                }
            }
            paginasPdf.datos(list);
        };
        // === FIN DEL CAMBIO ===

        cmbPeriodoPdf.setOnAction(e -> recargarPdfs.run());
        cmbFiltro.setOnAction(e -> recargarPdfs.run());
        txtBuscarPdf.textProperty().addListener((obs, ov, nv) -> recargarPdfs.run());
        recargarPdfs.run();

        listaPdfs.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(File item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(" " + item.getName() + "   [" + (item.length() / 1024) + " KB]");
                }
            }
        });

        Button btnAbrirPdf = new Button(" Abrir Documento PDF");
        btnAbrirPdf.setMaxWidth(Double.MAX_VALUE);
        btnAbrirPdf.setPrefHeight(38);
        btnAbrirPdf.getStyleClass().add("primary-button");
        btnAbrirPdf.setGraphic(new org.kordamp.ikonli.javafx.FontIcon("fth-folder"));

        btnAbrirPdf.setOnAction(e -> {
            File sel = listaPdfs.getSelectionModel().getSelectedItem();
            if (sel != null && Desktop.isDesktopSupported()) {
                try {
                    Desktop.getDesktop().open(sel);
                    dialog.close();
                } catch (Exception ex) {
                    mostrarMensajeTemporal("Error", "No se pudo abrir el PDF: " + ex.getMessage());
                }
            } else {
                mostrarMensajeTemporal("Atención", "Seleccione un archivo PDF de la lista.");
            }
        });

        box.getChildren().addAll(periodoPdf, topFiltros, listaPdfs, paginasPdf, btnAbrirPdf);
        dialog.getDialogPane().setContent(box);
        dialog.showAndWait();
    }

    // ================== RUTAS DE NAVEGACIÓN (TRANSICIÓN SIN PARPADEO) ==================
    @FXML
    void abrirGeneradorOrdenServicio(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/generador-orden-servicio.fxml", "Sistema de Reportes - Generar Orden de Servicio");
    }

    @FXML
    void abrirGeneradorOrdenCompra(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/generador-orden-compra.fxml", "Sistema de Reportes - Generar Orden de Compra");
    }

    @FXML
    void abrirGeneradorReporte(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/generador-reporte.fxml", "Sistema de Reportes - Pedido Comprobante de Salida");
    }

    @FXML
    void abrirCrudPersonal(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/crud-personal.fxml", "Sistema de Reportes - Gestión de Personal");
    }

    @FXML
    void abrirCrudInventario(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/crud-inventario.fxml", "Sistema de Reportes - Gestión de Inventario de Artículos");
    }

    @FXML
    void abrirGestionProveedores(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/proveedores.fxml", "Sistema de Reportes - Gestión de Proveedores de Compra");
    }

    @FXML
    void abrirCambioCredenciales(ActionEvent event) {
        cambiarEscenaSuave(event, "/org/eesppj/sistemareportesapp/cambio-credenciales.fxml", "Sistema de Reportes - Cambiar Usuario/Contraseña");
    }

    @FXML
    void cerrarAplicacion(ActionEvent event) {
        Alert alert = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmar Salida");
        alert.setHeaderText("¿Está seguro de cerrar el Sistema de Reportes?");
        alert.setContentText("Los registros guardados se conservarán. Los formularios sin guardar se descartarán.");

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            Platform.exit();
            System.exit(0);
        }
    }

    /**
     * Reemplaza el root de la escena activa sin destruir el Stage ni alterar el estado maximizado.
     */
    private void cambiarEscenaSuave(ActionEvent event, String rutaFxml, String titulo) {
        if (Navegacion.abrir(rutaFxml, titulo)) return;
        try {
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

            URL fxmlUrl = getClass().getResource(rutaFxml);
            if (fxmlUrl == null) {
                String nombreSimple = rutaFxml.substring(rutaFxml.lastIndexOf('/') + 1);
                fxmlUrl = getClass().getResource("/" + nombreSimple);
            }

            if (fxmlUrl == null) {
                mostrarMensajeTemporal("Error", "No se encontró la vista: " + rutaFxml);
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent nuevaVista = loader.load();

            // Reemplazo limpio de root en la misma escena (Cero parpadeos)
            Scene escenaActual = stage.getScene();
            if (escenaActual != null) {
                escenaActual.setRoot(nuevaVista);
            } else {
                stage.setScene(new Scene(nuevaVista));
            }

            stage.setTitle(titulo);
            stage.setMaximized(true);

        } catch (Exception e) {
            mostrarMensajeTemporal("Error", "No se pudo cargar la vista: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void mostrarMensajeTemporal(String titulo, String contenido) {
        Alert.AlertType tipo = "Error".equals(titulo) ? Alert.AlertType.ERROR
                : "Atención".equals(titulo) ? Alert.AlertType.WARNING : Alert.AlertType.INFORMATION;
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(contenido);
        alert.showAndWait();
    }

    @Override public void refrescar() { actualizarDashboard(null); }
    @FXML private void crearBackup(ActionEvent event) {
        try {
            java.nio.file.Path copia = org.eesppj.sistemareportesapp.service.BackupService.crear(
                    java.nio.file.Path.of("sistema_reportes.db"), java.nio.file.Path.of("Backups"));
            Alert alerta = Dialogos.alerta(Alert.AlertType.INFORMATION);
            alerta.setTitle("Copia de seguridad creada");
            alerta.setHeaderText("La copia superó la comprobación de integridad");
            alerta.setContentText("Base original conservada.\n\nCopia: " + copia);
            alerta.showAndWait();
            Navegacion.aviso("Copia de seguridad creada y verificada.");
        } catch (Exception error) {
            error.printStackTrace();
            Alert alerta = Dialogos.alerta(Alert.AlertType.ERROR);
            alerta.setTitle("No se pudo crear la copia de seguridad");
            alerta.setHeaderText("La base original no se ha sustituido");
            alerta.setContentText(error.getMessage()); alerta.showAndWait();
        }
    }
}
