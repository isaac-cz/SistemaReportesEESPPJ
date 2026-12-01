package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Apariencia;
import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.ui.Navegacion;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.dao.UsuarioDAO;
import org.eesppj.sistemareportesapp.model.Usuario;
import org.eesppj.sistemareportesapp.util.SesionActual;

import java.net.URL;
import java.util.ResourceBundle;

public class CambioCredencialesController implements Initializable {

    @FXML private VBox rootPane;
    @FXML private Label lblUsuarioActual;
    @FXML private PasswordField txtPasswordActual, txtNuevaPassword, txtConfirmarPassword;
    @FXML private TextField txtNuevoUsuario;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Usuario actual = SesionActual.getUsuarioActual();

        if (actual == null) {
            // Medida de seguridad: si por algún motivo se llega aquí sin sesión activa,
            // se regresa a la pantalla de inicio de sesión.
            Platform.runLater(() -> irALogin(null));
            return;
        }

        lblUsuarioActual.setText(actual.getUsuario());
        txtNuevoUsuario.setText(actual.getUsuario());

        Platform.runLater(() -> {
            if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getWindow() != null) {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setMaximized(true);
            }
        });
    }

    @FXML
    void guardarCambios(ActionEvent event) {
        Usuario actual = SesionActual.getUsuarioActual();
        if (actual == null) {
            mostrarAlerta("Error", "No hay una sesión activa.", Alert.AlertType.ERROR);
            return;
        }

        String passwordActual = txtPasswordActual.getText();
        if (passwordActual == null || passwordActual.isEmpty()) {
            mostrarAlerta("Atención", "Debe ingresar su contraseña actual para confirmar los cambios.", Alert.AlertType.WARNING);
            return;
        }

        // Verificamos que la contraseña actual sea correcta antes de permitir cualquier cambio
        Usuario verificado = usuarioDAO.autenticar(actual.getUsuario(), passwordActual);
        if (verificado == null) {
            mostrarAlerta("Atención", "La contraseña actual ingresada es incorrecta.", Alert.AlertType.WARNING);
            return;
        }

        String nuevoUsuario = txtNuevoUsuario.getText() != null ? txtNuevoUsuario.getText().trim() : "";
        String nuevaPassword = txtNuevaPassword.getText();
        String confirmarPassword = txtConfirmarPassword.getText();

        if (nuevoUsuario.isEmpty()) {
            mostrarAlerta("Atención", "El nombre de usuario no puede quedar vacío.", Alert.AlertType.WARNING);
            return;
        }

        boolean cambiaPassword = nuevaPassword != null && !nuevaPassword.isEmpty();
        if (cambiaPassword) {
            if (!nuevaPassword.equals(confirmarPassword)) {
                mostrarAlerta("Atención", "La nueva contraseña y su confirmación no coinciden.", Alert.AlertType.WARNING);
                return;
            }
            if (nuevaPassword.length() < 4) {
                mostrarAlerta("Atención", "La nueva contraseña debe tener al menos 4 caracteres.", Alert.AlertType.WARNING);
                return;
            }
        }

        boolean cambiaUsuario = !nuevoUsuario.equalsIgnoreCase(actual.getUsuario());
        if (cambiaUsuario && usuarioDAO.existeUsuario(nuevoUsuario)) {
            mostrarAlerta("Atención", "Ese nombre de usuario ya está en uso.", Alert.AlertType.WARNING);
            return;
        }

        if (!cambiaUsuario && !cambiaPassword) {
            mostrarAlerta("Atención", "No se realizó ningún cambio.", Alert.AlertType.WARNING);
            return;
        }

        String usuarioParaActualizar = cambiaUsuario ? nuevoUsuario : null;
        String passwordParaActualizar = cambiaPassword ? nuevaPassword : null;

        boolean ok = usuarioDAO.actualizarCredenciales(actual.getId(), usuarioParaActualizar, passwordParaActualizar);
        if (ok) {
            if (cambiaUsuario) {
                actual.setUsuario(nuevoUsuario);
                SesionActual.iniciarSesion(actual);
                lblUsuarioActual.setText(nuevoUsuario);
            }
            mostrarAlerta("Éxito", "Credenciales actualizadas correctamente.", Alert.AlertType.INFORMATION);
            limpiarPasswords();
        } else {
            mostrarAlerta("Error", "No se pudieron actualizar las credenciales.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    void limpiarCampos(ActionEvent event) {
        Usuario actual = SesionActual.getUsuarioActual();
        txtNuevoUsuario.setText(actual != null ? actual.getUsuario() : "");
        limpiarPasswords();
    }

    private void limpiarPasswords() {
        txtPasswordActual.clear();
        txtNuevaPassword.clear();
        txtConfirmarPassword.clear();
    }

    // ================== NAVEGACIÓN AL MENÚ PRINCIPAL ==================
    @FXML
    public void regresarAlMenuPrincipal(ActionEvent event) {
        try {
            Stage stage = null;
            if (event != null && event.getSource() instanceof javafx.scene.Node) {
                stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            } else if (rootPane != null && rootPane.getScene() != null) {
                stage = (Stage) rootPane.getScene().getWindow();
            }

            if (stage == null) return;

            if (Navegacion.dashboard()) return;

            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/menu-principal.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/menu-principal.fxml");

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

    private void irALogin(ActionEvent event) {
        try {
            Stage stage = null;
            if (event != null && event.getSource() instanceof javafx.scene.Node) {
                stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            } else if (rootPane != null && rootPane.getScene() != null) {
                stage = (Stage) rootPane.getScene().getWindow();
            }
            if (stage == null) return;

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

    private void mostrarAlerta(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = Dialogos.alerta(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}