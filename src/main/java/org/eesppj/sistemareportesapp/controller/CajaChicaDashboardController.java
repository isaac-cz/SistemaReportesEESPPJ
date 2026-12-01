package org.eesppj.sistemareportesapp.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import org.eesppj.sistemareportesapp.ui.*;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.eesppj.sistemareportesapp.db.DatabaseManager;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ResourceBundle;

public class CajaChicaDashboardController implements Initializable {

    @FXML private TabPane tabPanePrincipal;

    // Nodos de Estadísticas
    @FXML private BarChart<String, Number> barChartPeriodos;
    @FXML private PieChart pieChartIndicadores;

    // Nodos de Gestión (Indicadores)
    @FXML private TableView<IndicadorDTO> tablaIndicadores;
    @FXML private TableColumn<IndicadorDTO, String> colCodigo;
    @FXML private TableColumn<IndicadorDTO, String> colDesc;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtDesc;

    // Nodos de Configuración
    @FXML private ColorPicker colorPickerFondo;

    private VBox mainRootPane;
    private ObservableList<IndicadorDTO> listaIndicadores = FXCollections.observableArrayList();

    public void setMainRootPane(VBox mainRootPane) {
        this.mainRootPane = mainRootPane;
    }

    public void seleccionarPestana(int index) {
        tabPanePrincipal.getSelectionModel().select(index);
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // 1. Asegurar que la tabla exista en la BD (Se autoconstruye si no existe)
        verificarYCrearTablaIndicadores();

        // 2. Cargar Gráficos
        cargarGraficoBarras();
        cargarGraficoCircular();

        // 3. Configurar y Cargar Tabla de Gestión
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colDesc.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        cargarTablaIndicadores();

        // 4. Configurar Evento del Color Picker
        colorPickerFondo.setOnAction(e -> {
            if (mainRootPane != null && !mainRootPane.getChildren().isEmpty()) {
                // Obtenemos el HBox central del MainController para cambiar su color
                Node areaTrabajo = mainRootPane.getChildren().get(0);
                String hexColor = toHexString(colorPickerFondo.getValue());
                areaTrabajo.setStyle("-fx-background-color: " + hexColor + ";");
            }
        });
    }

    // =========================================================================
    // LÓGICA DE ESTADÍSTICAS
    // =========================================================================
    private void cargarGraficoBarras() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Total Gastado (S/)");
        String sql = "SELECT periodo, total_gastado FROM caja_chica_periodos ORDER BY id ASC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                series.getData().add(new XYChart.Data<>(rs.getString("periodo"), rs.getDouble("total_gastado")));
            }
        } catch (Exception e) { e.printStackTrace(); }

        barChartPeriodos.getData().add(series);
    }

    private void cargarGraficoCircular() {
        ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();
        String sql = "SELECT indicador, SUM(importe_total) as suma FROM caja_chica_gastos GROUP BY indicador";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                pieChartData.add(new PieChart.Data("Ind. " + rs.getString("indicador"), rs.getDouble("suma")));
            }
        } catch (Exception e) { e.printStackTrace(); }

        pieChartIndicadores.setData(pieChartData);
    }

    // =========================================================================
    // LÓGICA DE GESTIÓN (INDICADORES)
    // =========================================================================
    private void verificarYCrearTablaIndicadores() {
        String sqlCreate = "CREATE TABLE IF NOT EXISTS caja_chica_indicadores (id INTEGER PRIMARY KEY AUTOINCREMENT, codigo TEXT UNIQUE, descripcion TEXT);";
        try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sqlCreate);

            // Insertar datos por defecto si está vacía para que no se vea feo la primera vez
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM caja_chica_indicadores");
            if (rs.next() && rs.getInt(1) == 0) {
                stmt.execute("INSERT INTO caja_chica_indicadores (codigo, descripcion) VALUES " +
                        "('A', 'COMBUSTIBLE PARA COMISIÓN DE SERVICIOS 2.3.1.3.1.1')," +
                        "('B', 'ALIMENTOS PARA REUNIONES Y ATENCIONES OFICIALES 2.3.1.1.1.1')," +
                        "('C', 'BIENES CORRIENTES NO PROGRAMABLES URGENTES 2.3.1.5.1.1')," +
                        "('D', 'GASTOS NOTARIALES 2.3.2.6.1.2')," +
                        "('E', 'SERVICIOS DE MENSAJERIA NACIONAL 2.3.2.2.3.1')," +
                        "('F', 'OTROS SERVICIOS DE TERCEROS URGENTES 2.3.2.7.11.99');");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void cargarTablaIndicadores() {
        listaIndicadores.clear();
        String sql = "SELECT id, codigo, descripcion FROM caja_chica_indicadores ORDER BY codigo ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                listaIndicadores.add(new IndicadorDTO(rs.getInt("id"), rs.getString("codigo"), rs.getString("descripcion")));
            }
        } catch (Exception e) { e.printStackTrace(); }
        tablaIndicadores.setItems(listaIndicadores);
    }

    @FXML
    private void guardarIndicador() {
        if (txtCodigo.getText().trim().isEmpty() || txtDesc.getText().trim().isEmpty()) {
            mostrarAlerta("Campos vacíos", "Debe ingresar el código y la descripción.");
            return;
        }
        String sql = "INSERT INTO caja_chica_indicadores (codigo, descripcion) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, txtCodigo.getText().trim().toUpperCase());
            pst.setString(2, txtDesc.getText().trim().toUpperCase());
            pst.executeUpdate();
            cargarTablaIndicadores();
            txtCodigo.clear(); txtDesc.clear();
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo guardar. Es posible que el código ya exista.");
        }
    }

    @FXML
    private void eliminarIndicador() {
        IndicadorDTO seleccionado = tablaIndicadores.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta("Selección vacía", "Debe seleccionar un indicador de la tabla para eliminarlo.");
            return;
        }
        String sql = "DELETE FROM caja_chica_indicadores WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, seleccionado.getId());
            pst.executeUpdate();
            cargarTablaIndicadores();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // =========================================================================
    // UTILIDADES
    // =========================================================================
    private String toHexString(Color color) {
        return String.format("#%02X%02X%02X",
                (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255),
                (int) (color.getBlue() * 255));
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = Dialogos.alerta(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo); alert.setHeaderText(null); alert.setContentText(mensaje);
        alert.showAndWait();
    }

    // Clase Interna (DTO) para la tabla
    public static class IndicadorDTO {
        private int id;
        private String codigo;
        private String descripcion;

        public IndicadorDTO(int id, String codigo, String descripcion) {
            this.id = id; this.codigo = codigo; this.descripcion = descripcion;
        }
        public int getId() { return id; }
        public String getCodigo() { return codigo; }
        public String getDescripcion() { return descripcion; }
    }
}