package org.eesppj.sistemareportesapp.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.CajaChicaDAO;
import org.eesppj.sistemareportesapp.model.CajaChicaGasto;
import org.eesppj.sistemareportesapp.db.DatabaseManager;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class CajaChicaGastoController implements Initializable {

    @FXML private ComboBox<String> cmbIndicador;
    @FXML private TextField txtSituacion;

    // Nodos Normales
    @FXML private Label lblProveedor;
    @FXML private TextField txtProveedor;
    @FXML private Label lblTipoComprobante;
    @FXML private ComboBox<String> cmbTipoComprobante;
    @FXML private Label lblNaturaleza;
    @FXML private ComboBox<String> cmbNaturaleza;
    @FXML private Label lblNroComprobante;
    @FXML private TextField txtNroComprobante;

    // Nodos DJ
    @FXML private Label lblTrabajador;
    @FXML private ComboBox<String> cmbPersonal;
    @FXML private Label lblCargoOficina;
    @FXML private HBox boxCargoOficina;
    @FXML private TextField txtCargo;
    @FXML private TextField txtOficina;

    @FXML private Label lblFecha;
    @FXML private DatePicker dateFecha;
    @FXML private DatePicker dateFechaRegistro;
    @FXML private TextField txtDescripcion;

    @FXML private TextField txtOpGravada;
    @FXML private TextField txtIgv;
    @FXML private TextField txtImporteTotal;

    private int periodoId;
    private CajaChicaMainController mainController;
    private boolean ignorarCambioFecha = false;
    private CajaChicaGasto gastoAEditar = null;

    // Mapa temporal para guardar los datos del personal (Llave: Nombre, Valor: Objeto Personal)
    private Map<String, PersonalDTO> mapaPersonal = new HashMap<>();

    public void setPeriodoId(int periodoId) {
        this.periodoId = periodoId;
    }

    public void setMainController(CajaChicaMainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Inicializar ComboBoxes
        cmbIndicador.getItems().addAll(
                "A. COMBUSTIBLE PARA COMISIÓN DE SERVICIOS 2.3.1.3.1.1",
                "B. ALIMENTOS PARA REUNIONES Y ATENCIONES OFICIALES 2.3.1.1.1.1",
                "C. BIENES CORRIENTES NO PROGRAMABLES URGENTES 2.3.1.5.1.1 Y 2.3.1.5.1.2",
                "D. GASTOS NOTARIALES 2.3.2.6.1.2",
                "E. SERVICIOS DE MENSAJERIA NACIONAL 2.3.2.2.3.1",
                "F. OTROS SERVICIOS DE TERCEROS URGENTES 2.3.2.7.11.99",
                "Declaración Jurada"
        );

        cmbTipoComprobante.getItems().addAll(
                "Factura", "Boleta de Venta", "Ticket", "Recibo por Honorarios",
                "Liquidación de Compra", "Nota de Crédito", "Otros"
        );
        cmbNaturaleza.getItems().addAll("FÍSICO", "ELECTRÓNICO");

        dateFecha.setValue(LocalDate.now());
        dateFechaRegistro.setValue(LocalDate.now());

        // LISTENER DE INDICADOR: Cambia toda la UI si es Declaración Jurada
        cmbIndicador.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isDJ = "Declaración Jurada".equals(newVal);

            // Alternar Visibilidad de Nodos (El managed=false oculta el espacio en el GridPane)
            lblTrabajador.setVisible(isDJ); lblTrabajador.setManaged(isDJ);
            cmbPersonal.setVisible(isDJ); cmbPersonal.setManaged(isDJ);
            lblCargoOficina.setVisible(isDJ); lblCargoOficina.setManaged(isDJ);
            boxCargoOficina.setVisible(isDJ); boxCargoOficina.setManaged(isDJ);

            lblProveedor.setVisible(!isDJ); lblProveedor.setManaged(!isDJ);
            txtProveedor.setVisible(!isDJ); txtProveedor.setManaged(!isDJ);
            lblTipoComprobante.setVisible(!isDJ); lblTipoComprobante.setManaged(!isDJ);
            cmbTipoComprobante.setVisible(!isDJ); cmbTipoComprobante.setManaged(!isDJ);
            lblNaturaleza.setVisible(!isDJ); lblNaturaleza.setManaged(!isDJ);
            cmbNaturaleza.setVisible(!isDJ); cmbNaturaleza.setManaged(!isDJ);
            lblNroComprobante.setVisible(!isDJ); lblNroComprobante.setManaged(!isDJ);
            txtNroComprobante.setVisible(!isDJ); txtNroComprobante.setManaged(!isDJ);

            // Cambiar la etiqueta de la fecha
            lblFecha.setText(isDJ ? "Fecha de Gasto:" : "Fecha Comprobante:");
        });

        // Cargar Base de Datos de Personal
        cargarPersonalBD();

        // Autocompletar Cargo y Oficina al seleccionar Personal
        cmbPersonal.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && mapaPersonal.containsKey(newVal)) {
                PersonalDTO p = mapaPersonal.get(newVal);
                txtCargo.setText(p.cargo != null ? p.cargo : "");
                txtOficina.setText(p.oficina != null ? p.oficina : "");
            } else {
                txtCargo.clear();
                txtOficina.clear();
            }
        });

        // Alerta de Auditoría de Fecha de Registro
        dateFechaRegistro.valueProperty().addListener((obs, oldDate, newDate) -> {
            if (ignorarCambioFecha) return;

            if (oldDate != null && newDate != null && !oldDate.equals(newDate)) {
                Alert confirm = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirmar Modificación de Fecha");
                confirm.setHeaderText("¿Está seguro de cambiar la Fecha de Registro?");
                confirm.setContentText("Por motivos de auditoría, la fecha de registro debe ser exacta al día de hoy.\n¿Realmente desea modificarla?");

                ButtonType btnSi = new ButtonType("Sí, cambiar", ButtonBar.ButtonData.YES);
                ButtonType btnNo = new ButtonType("No, mantener actual", ButtonBar.ButtonData.NO);
                confirm.getButtonTypes().setAll(btnSi, btnNo);

                Optional<ButtonType> result = confirm.showAndWait();
                if (result.isPresent() && result.get() == btnNo) {
                    ignorarCambioFecha = true;
                    Platform.runLater(() -> {
                        dateFechaRegistro.setValue(oldDate);
                        ignorarCambioFecha = false;
                    });
                }
            }
        });

        forzarMayusculas(txtSituacion);
        forzarMayusculas(txtProveedor);
        forzarMayusculas(txtNroComprobante);
        forzarMayusculas(txtDescripcion);

        txtOpGravada.textProperty().addListener((obs, oldVal, newVal) -> calcularTotal());
        txtIgv.textProperty().addListener((obs, oldVal, newVal) -> calcularTotal());
    }

    private void cargarPersonalBD() {
        String sql = "SELECT id, dni, nombres_apellidos, centro_costo_oficina, oficina FROM personal ORDER BY nombres_apellidos, id";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                PersonalDTO p = new PersonalDTO(
                        rs.getInt("id"),
                        rs.getString("dni"),
                        rs.getString("nombres_apellidos"),
                        rs.getString("centro_costo_oficina"),
                        rs.getString("oficina")
                );
                String clave = p.nombre + " · DNI " + (p.dni == null ? "sin registrar" : p.dni) + " · #" + p.id;
                mapaPersonal.put(clave, p);
                cmbPersonal.getItems().add(clave);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("No se pudo cargar la tabla personal. Verifica si existe la tabla.");
        }
    }

    private void forzarMayusculas(TextField textField) {
        textField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.equals(newVal.toUpperCase())) {
                textField.setText(newVal.toUpperCase());
            }
        });
    }

    private void calcularTotal() {
        try {
            double opGravada = txtOpGravada.getText().isEmpty() ? 0.0 : Double.parseDouble(txtOpGravada.getText().replace(",", "."));
            double igv = txtIgv.getText().isEmpty() ? 0.0 : Double.parseDouble(txtIgv.getText().replace(",", "."));
            double total = opGravada + igv;
            txtImporteTotal.setText(String.format("%.2f", total).replace(",", "."));
        } catch (NumberFormatException e) {
            txtImporteTotal.setText("0.00");
        }
    }

    @FXML
    private void guardarGasto() {
        try {
            List<String> camposFaltantes = new ArrayList<>();
            boolean isDJ = "Declaración Jurada".equals(cmbIndicador.getValue());

            // Validaciones diferenciadas
            if (cmbIndicador.getValue() == null) camposFaltantes.add("Indicador");

            if (isDJ) {
                if (cmbPersonal.getValue() == null) camposFaltantes.add("Trabajador");
            } else {
                if (cmbTipoComprobante.getValue() == null) camposFaltantes.add("Tipo de Comprobante");
                if (cmbNaturaleza.getValue() == null) camposFaltantes.add("Naturaleza del Comprobante");
                if (txtNroComprobante.getText() == null || txtNroComprobante.getText().trim().isEmpty()) camposFaltantes.add("N° de Comprobante");
            }

            if (dateFecha.getValue() == null) camposFaltantes.add(isDJ ? "Fecha de Gasto" : "Fecha de Emisión del Comprobante");
            if (dateFechaRegistro.getValue() == null) camposFaltantes.add("Fecha de Registro");
            if (txtDescripcion.getText() == null || txtDescripcion.getText().trim().isEmpty()) camposFaltantes.add("Descripción del Gasto");

            if (!camposFaltantes.isEmpty()) {
                StringBuilder mensaje = new StringBuilder("Por favor, complete los siguientes campos obligatorios:\n\n");
                for (String campo : camposFaltantes) {
                    mensaje.append(" • ").append(campo).append("\n");
                }
                mostrarAlerta("Campos Incompletos", mensaje.toString());
                return;
            }

            if (txtImporteTotal.getText().isEmpty() || !Double.isFinite(Double.parseDouble(txtImporteTotal.getText())) || Double.parseDouble(txtImporteTotal.getText()) <= 0) {
                mostrarAlerta("Importe Inválido", "El importe total debe ser mayor a S/ 0.00");
                return;
            }

            double importeTotal = Double.parseDouble(txtImporteTotal.getText());
            // ====================================================================
            // NUEVA VALIDACIÓN: ALERTA DE PRECAUCIÓN CON EXPLICACIÓN DE LA UIT
            // ====================================================================
            if (importeTotal > 900.0) {
                Alert alert = Dialogos.alerta(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Precaución: Gasto Elevado");
                alert.setHeaderText("El importe supera los S/ 900.00");

                String mensaje = String.format(Locale.US,
                        "Tenga cuidado, el monto que está intentando registrar es de S/ %.2f.\n\n" +
                                "EXPLICACIÓN NORMATIVA:\n" +
                                "Por directiva administrativa, los gastos individuales pagados con cargo al fondo " +
                                "de Caja Chica no deben exceder el límite máximo establecido, el cual corresponde " +
                                "al 20%% de una Unidad Impositiva Tributaria (UIT) vigente del año fiscal.\n\n" +
                                "¿Está seguro de que este gasto cumple con la normativa y desea guardarlo?", importeTotal);

                // SOLUCIÓN PARA QUE EL TEXTO NO SE CORTE Y LA VENTANA SEA MÁS CUADRADA:
                Label labelTexto = new Label(mensaje);
                labelTexto.setWrapText(true); // Permite que el texto baje a la siguiente línea
                labelTexto.setPrefWidth(350); // <-- NUEVO: Limita el ancho para que crezca hacia abajo (más cuadrado)

                alert.getDialogPane().setContent(labelTexto);
                alert.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE); // Ajusta la altura automáticamente

                ButtonType btnContinuar = new ButtonType("Sí, guardar", ButtonBar.ButtonData.OK_DONE);
                ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
                alert.getButtonTypes().setAll(btnContinuar, btnCancelar);

                Optional<ButtonType> resultado = alert.showAndWait();
                if (resultado.isPresent() && resultado.get() == btnCancelar) {
                    return; // Si el usuario presiona Cancelar, detenemos el guardado
                }
            }
            // ====================================================================
            // Validar Saldo de Caja Chica
            Map<String, Object> datosPeriodo = CajaChicaDAO.obtenerPeriodoPorId(periodoId);
            if (datosPeriodo != null) {
                double saldoDisponible = (Double) datosPeriodo.get("saldo_actual");
                if (gastoAEditar != null) saldoDisponible += gastoAEditar.getImporteTotal();
                if (importeTotal > saldoDisponible) {
                    Alert alert = Dialogos.alerta(Alert.AlertType.ERROR);
                    alert.setTitle("Saldo Insuficiente");
                    alert.setHeaderText("El importe supera el Saldo Disponible.");
                    alert.setContentText("Saldo actual: S/ " + String.format("%.2f", saldoDisponible) +
                            "\nIntento de gasto: S/ " + String.format("%.2f", importeTotal) +
                            "\n\nLa Caja Chica no puede quedar en negativo.");
                    alert.showAndWait();
                    return;
                }
            }

// Si estamos editando, usamos el objeto existente; si no, creamos uno nuevo
            CajaChicaGasto gasto = (gastoAEditar != null) ? gastoAEditar : new CajaChicaGasto();

            gasto.setPeriodoId(periodoId);
            gasto.setSituacion(txtSituacion.getText() != null ? txtSituacion.getText().trim() : "");
            gasto.setFechaEmision(dateFecha.getValue().toString());
            String fechaRegCompleta = dateFechaRegistro.getValue().atTime(LocalTime.now()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            gasto.setFechaRegistro(fechaRegCompleta);
            gasto.setDescripcion(txtDescripcion.getText().trim());
            gasto.setOpGravada(txtOpGravada.getText().isEmpty() ? 0.0 : Double.parseDouble(txtOpGravada.getText().replace(",", ".")));
            gasto.setIgv(txtIgv.getText().isEmpty() ? 0.0 : Double.parseDouble(txtIgv.getText().replace(",", ".")));
            gasto.setImporteTotal(importeTotal);

            if (isDJ) {
                gasto.setIndicador("DJ");
                gasto.setTipoComprobante("Declaración Jurada");
                gasto.setNaturalezaComprobante("-");
                gasto.setNumeroComprobante("S/N");
                gasto.setEsDeclaracionJurada(1);
                PersonalDTO trabajador = mapaPersonal.get(cmbPersonal.getValue());
                if (trabajador == null || trabajador.dni == null || !trabajador.dni.matches("[0-9]{8}")) {
                    mostrarAlerta("DNI del trabajador", "Complete el DNI de ocho dígitos del trabajador en Personal.");
                    return;
                }
                gasto.setProveedorId(0);
                gasto.setDjDni(trabajador.dni);
                gasto.setDjNombres(trabajador.nombre);
                gasto.setDjPersonalId(trabajador.id);
                gasto.setDjCargo(trabajador.cargo);
                gasto.setDjOficina(trabajador.oficina);
                gasto.setOpGravada(0);
                gasto.setIgv(0);
            } else {
                String indTexto = cmbIndicador.getValue();
                String indicadorBd = "OTROS";
                if (indTexto.startsWith("A.")) indicadorBd = "A";
                else if (indTexto.startsWith("B.")) indicadorBd = "B";
                else if (indTexto.startsWith("C.")) indicadorBd = "C";
                else if (indTexto.startsWith("D.")) indicadorBd = "D";
                else if (indTexto.startsWith("E.")) indicadorBd = "E";
                else if (indTexto.startsWith("F.")) indicadorBd = "F";

                gasto.setIndicador(indicadorBd);
                gasto.setProveedorId(obtenerIdProveedorCajaChica(txtProveedor.getText()));
                gasto.setTipoComprobante(cmbTipoComprobante.getValue());
                gasto.setNaturalezaComprobante(cmbNaturaleza.getValue());
                gasto.setNumeroComprobante(txtNroComprobante.getText().trim());
                gasto.setEsDeclaracionJurada(0);
                gasto.setDjDni("");
                gasto.setDjNombres("");
                gasto.setDjPersonalId(0);gasto.setDjCargo("");gasto.setDjOficina("");
            }

            // Aquí diferenciamos entre CREAR (INSERT) y EDITAR (UPDATE)
            // Aquí diferenciamos entre CREAR (INSERT) y EDITAR (UPDATE)
            boolean exito;
            if (gastoAEditar == null) {
                exito = CajaChicaDAO.registrarGasto(gasto); // INSERT
            } else {
                exito = CajaChicaDAO.actualizarGasto(gasto); // UPDATE
            }

            if (exito) {
                if (mainController != null) {
                    // AQUÍ ESTÁ EL CAMBIO: Llamamos a recalcularYActualizarUI() en lugar del anterior
                    mainController.recalcularYActualizarUI();
                }
                cerrarVentana();
            } else {
                mostrarAlerta("Error de Guardado", "Ocurrió un problema al guardar el gasto en la base de datos.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error de Formato", "Verifique que los montos ingresados sean numéricos (use punto decimal).");
        }
    }

    private int obtenerIdProveedorCajaChica(String nombreProveedor) {
        if (nombreProveedor == null || nombreProveedor.trim().isEmpty()) return 0;

        String sqlSelect = "SELECT id FROM proveedores_caja_chica WHERE senores = ? OR ruc = ?";
        String sqlInsert = "INSERT INTO proveedores_caja_chica (ruc, senores) VALUES (?, ?)";

        try (Connection conn = DatabaseManager.getConnection()) {
            try (PreparedStatement pst = conn.prepareStatement(sqlSelect)) {
                pst.setString(1, nombreProveedor.trim().toUpperCase());
                pst.setString(2, nombreProveedor.trim());
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) return rs.getInt("id");
                }
            }
            try (PreparedStatement pstIns = conn.prepareStatement(sqlInsert, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                String rucTemp = "S/R-" + System.currentTimeMillis();
                pstIns.setString(1, rucTemp.substring(0, 15));
                pstIns.setString(2, nombreProveedor.trim().toUpperCase());
                pstIns.executeUpdate();
                try (ResultSet rs = pstIns.getGeneratedKeys()) {
                    if (rs.next()) return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }
    public void cargarDatosParaEdicion(CajaChicaGasto gasto) {
        // 1. ENCENDEMOS LA BANDERA: Evita que salte la alerta de cambio de fecha al cargar datos
        this.ignorarCambioFecha = true;

        // =================================================================================
        // CORRECCIÓN: Recuperar op_gravada e igv directamente desde la base de datos.
        // Ya que el DAO que carga la tabla en el Main omitió estos campos (llegan como 0.0),
        // aquí los volvemos a solicitar por el ID del gasto para mostrarlos en el formulario.
        // =================================================================================
        String sqlConsultaMontos = "SELECT op_gravada, igv FROM caja_chica_gastos WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sqlConsultaMontos)) {
            pst.setInt(1, gasto.getId());
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    gasto.setOpGravada(rs.getDouble("op_gravada"));
                    gasto.setIgv(rs.getDouble("igv"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // =================================================================================

        this.gastoAEditar = gasto;
        this.periodoId = gasto.getPeriodoId();

        // Mapear el indicador corto ("A", "B", "DJ") al texto completo del ComboBox
        String ind = gasto.getIndicador();
        if ("DJ".equals(ind)) cmbIndicador.setValue("Declaración Jurada");
        else if ("A".equals(ind)) cmbIndicador.setValue("A. COMBUSTIBLE PARA COMISIÓN DE SERVICIOS 2.3.1.3.1.1");
        else if ("B".equals(ind)) cmbIndicador.setValue("B. ALIMENTOS PARA REUNIONES Y ATENCIONES OFICIALES 2.3.1.1.1.1");
        else if ("C".equals(ind)) cmbIndicador.setValue("C. BIENES CORRIENTES NO PROGRAMABLES URGENTES 2.3.1.5.1.1 Y 2.3.1.5.1.2");
        else if ("D".equals(ind)) cmbIndicador.setValue("D. GASTOS NOTARIALES 2.3.2.6.1.2");
        else if ("E".equals(ind)) cmbIndicador.setValue("E. SERVICIOS DE MENSAJERIA NACIONAL 2.3.2.2.3.1");
        else if ("F".equals(ind)) cmbIndicador.setValue("F. OTROS SERVICIOS DE TERCEROS URGENTES 2.3.2.7.11.99");

        txtSituacion.setText(gasto.getSituacion());
        txtDescripcion.setText(gasto.getDescripcion());

        // Asignación limpia y ordenada de los montos para que la UI los refleje correctamente
        txtOpGravada.setText(gasto.getOpGravada() > 0 ? String.valueOf(gasto.getOpGravada()) : "");
        txtIgv.setText(gasto.getIgv() > 0 ? String.valueOf(gasto.getIgv()) : "");
        txtImporteTotal.setText(String.valueOf(gasto.getImporteTotal()));

        // Cargar fechas
        try {
            if (gasto.getFechaEmision() != null && gasto.getFechaEmision().length() >= 10) {
                dateFecha.setValue(LocalDate.parse(gasto.getFechaEmision().substring(0, 10)));
            }
            if (gasto.getFechaRegistro() != null && gasto.getFechaRegistro().length() >= 10) {
                dateFechaRegistro.setValue(LocalDate.parse(gasto.getFechaRegistro().substring(0, 10)));
            }
        } catch (Exception e) { e.printStackTrace(); }

        // Cargar campos específicos según si es DJ o Normal
        if ("DJ".equals(ind)) {
            String nombreTrabajador = (gasto.getDjNombres() != null && !gasto.getDjNombres().isEmpty())
                    ? gasto.getDjNombres() : gasto.getProveedorNombre();
            String clave = nombreTrabajador + " · DNI " + gasto.getDjDni() + " (histórico)";
            mapaPersonal.put(clave,new PersonalDTO(gasto.getDjPersonalId(),gasto.getDjDni(),nombreTrabajador,gasto.getDjCargo(),gasto.getDjOficina()));
            cmbPersonal.getItems().add(clave);
            cmbPersonal.setValue(clave);
        } else {
            txtProveedor.setText(gasto.getProveedorNombre());
            cmbTipoComprobante.setValue(gasto.getTipoComprobante());
            cmbNaturaleza.setValue(gasto.getNaturalezaComprobante());
            txtNroComprobante.setText(gasto.getNumeroComprobante());
        }

        // 2. APAGAMOS LA BANDERA: A partir de ahora, si el usuario cambia la fecha manualmente, SÍ saltará la alerta.
        this.ignorarCambioFecha = false;
    }
    @FXML
    private void cancelar() {
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtDescripcion.getScene().getWindow();
        stage.close();
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = Dialogos.alerta(Alert.AlertType.WARNING);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    // Clase auxiliar interna para mapear al personal
    private static class PersonalDTO {
        int id;
        String dni;
        String nombre;
        String cargo;
        String oficina;

        public PersonalDTO(int id, String dni, String nombre, String cargo, String oficina) {
            this.id = id;
            this.dni = dni;
            this.nombre = nombre;
            this.cargo = cargo;
            this.oficina = oficina;
        }

    }
}