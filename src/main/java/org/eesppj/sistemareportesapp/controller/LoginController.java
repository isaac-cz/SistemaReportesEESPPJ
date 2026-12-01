package org.eesppj.sistemareportesapp.controller;

import org.eesppj.sistemareportesapp.ui.Dialogos;
import org.eesppj.sistemareportesapp.dao.UsuarioDAO;
import org.eesppj.sistemareportesapp.model.Usuario;
import org.eesppj.sistemareportesapp.util.SesionActual;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.CacheHint;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Shear;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    // Contenedores y elementos visuales 3D
    @FXML private StackPane rootPane;
    @FXML private HBox loginCard;
    @FXML private StackPane leftBanner;
    @FXML private StackPane logo3DContainer;
    @FXML private Circle haloLogo;
    @FXML private Circle ringOuter;
    @FXML private Circle ringInner;
    @FXML private ImageView imgLogo;
    @FXML private VBox formContainer;
    @FXML private Circle orb1;
    @FXML private Circle orb2;
    @FXML private Button btnIngresar;

    // Fondo y campos del formulario
    @FXML private ImageView imgLoginLateral;
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Button btnVerPassword;
    @FXML private FontIcon iconEye;
    @FXML private Label lblError;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    // Transformación exclusiva para el logo (evita recalcular la sombra de loginCard)
    private final Shear logoShear = new Shear(0, 0);
    private AnimationTimer motor3DTimer;
    private boolean passwordVisible = false;

    // Coordenadas suavizadas del mouse para evitar saturar el hilo de JavaFX
    private double targetDeltaX = 0.0;
    private double targetDeltaY = 0.0;
    private double smoothDeltaX = 0.0;
    private double smoothDeltaY = 0.0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarVentanaMaximizada();
        configurarFondoPantallaCompleta();
        cargarImagenLateral();
        cargarImagenLogo();
        configurarCampoPasswordConOjito();

        if (lblError != null) lblError.setText("");

        // Activar aceleración por hardware (GPU) y motor unificado 3D
        activarCacheGPU();
        configurarRecorteBanner();
        iniciarMotorUnificado3D();
        ejecutarAnimacionEntrada();
        animarEsferasDeFondo();
        configurarHoverBoton();
    }

    /**
     * Guarda en la memoria de la tarjeta gráfica (VRAM) los nodos con efectos pesados
     * para que nunca se recalculen al mover el mouse ni al escribir.
     */
    private void activarCacheGPU() {
        if (haloLogo != null) {
            haloLogo.setCache(true);
            haloLogo.setCacheHint(CacheHint.SPEED);
        }
        if (ringOuter != null) {
            ringOuter.setCache(true);
            ringOuter.setCacheHint(CacheHint.ROTATE);
        }
        if (ringInner != null) {
            ringInner.setCache(true);
            ringInner.setCacheHint(CacheHint.ROTATE);
        }
        if (imgLogo != null) {
            imgLogo.setCache(true);
            imgLogo.setCacheHint(CacheHint.SPEED);
        }
        if (leftBanner != null) {
            leftBanner.setCache(true);
            leftBanner.setCacheHint(CacheHint.SPEED);
        }
    }

    private void configurarVentanaMaximizada() {
        Platform.runLater(() -> {
            if (rootPane != null && rootPane.getScene() != null && rootPane.getScene().getWindow() instanceof Stage) {
                Stage stage = (Stage) rootPane.getScene().getWindow();
                stage.setMaximized(true);
            } else if (rootPane != null) {
                rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
                    if (newScene != null) {
                        newScene.windowProperty().addListener((obsWin, oldWin, newWin) -> {
                            if (newWin instanceof Stage) {
                                ((Stage) newWin).setMaximized(true);
                            }
                        });
                    }
                });
            }
        });
    }

    private void configurarFondoPantallaCompleta() {
        if (imgLoginLateral != null && rootPane != null) {
            imgLoginLateral.fitWidthProperty().bind(rootPane.widthProperty());
            imgLoginLateral.fitHeightProperty().bind(rootPane.heightProperty());
        }
    }

    private void configurarCampoPasswordConOjito() {
        if (txtPassword != null && txtPasswordVisible != null) {
            txtPasswordVisible.textProperty().bindBidirectional(txtPassword.textProperty());
            txtPassword.setOnAction(this::iniciarSesion);
            txtPasswordVisible.setOnAction(this::iniciarSesion);
        }
    }

    @FXML
    void alternarVisibilidadPassword(ActionEvent event) {
        passwordVisible = !passwordVisible;

        if (txtPassword != null && txtPasswordVisible != null) {
            txtPasswordVisible.setVisible(passwordVisible);
            txtPasswordVisible.setManaged(passwordVisible);

            txtPassword.setVisible(!passwordVisible);
            txtPassword.setManaged(!passwordVisible);

            if (passwordVisible) {
                txtPasswordVisible.requestFocus();
                txtPasswordVisible.positionCaret(txtPasswordVisible.getText().length());
            } else {
                txtPassword.requestFocus();
                txtPassword.positionCaret(txtPassword.getText().length());
            }
        }

        if (iconEye != null) {
            iconEye.setIconLiteral(passwordVisible ? "fth-eye-off" : "fth-eye");
        }
    }

    private void cargarImagenLateral() {
        Image imagen = buscarImagenEnRecursos("login_lateral");
        if (imagen != null && imgLoginLateral != null) {
            imgLoginLateral.setImage(imagen);
        } else {
            System.out.println("⚠️ AVISO: No se encontró 'login_lateral.jpg/png' para el fondo.");
        }
    }

    private void cargarImagenLogo() {
        Image logo = buscarImagenEnRecursos("logo");
        if (logo == null) {
            logo = buscarImagenEnRecursos("logo_institucion");
        }
        if (logo == null && imgLoginLateral != null && imgLoginLateral.getImage() != null) {
            logo = imgLoginLateral.getImage();
        }

        if (logo != null && imgLogo != null) {
            imgLogo.setImage(logo);
        } else {
            System.out.println("⚠️ AVISO: Coloque 'logo.png' o 'logo.jpg' en src/main/resources/org/eesppj/sistemareportesapp/ para el logo 3D.");
        }
    }

    private Image buscarImagenEnRecursos(String nombreBase) {
        try {
            String[] rutasClasspath = {
                    "/org/eesppj/sistemareportesapp/" + nombreBase + ".png",
                    "/org/eesppj/sistemareportesapp/" + nombreBase + ".jpg",
                    "/images/" + nombreBase + ".png",
                    "/images/" + nombreBase + ".jpg"
            };

            for (String ruta : rutasClasspath) {
                InputStream is = getClass().getResourceAsStream(ruta);
                if (is != null) return new Image(is);
            }

            File[] posiblesArchivos = {
                    new File("src/main/resources/org/eesppj/sistemareportesapp/" + nombreBase + ".png"),
                    new File("src/main/resources/org/eesppj/sistemareportesapp/" + nombreBase + ".jpg"),
                    new File("src/main/resources/images/" + nombreBase + ".png"),
                    new File("src/main/resources/images/" + nombreBase + ".jpg")
            };

            for (File f : posiblesArchivos) {
                if (f.exists()) return new Image(f.toURI().toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * MOTOR UNIFICADO 3D (60 FPS constantes):
     * El mouse solo actualiza variables ligeras y este único reloj mueve el logo,
     * los anillos y el efecto Parallax sin bloquear jamás el formulario.
     */
    private void iniciarMotorUnificado3D() {
        if (imgLogo != null) {
            logoShear.pivotXProperty().bind(imgLogo.fitWidthProperty().divide(2));
            logoShear.pivotYProperty().bind(imgLogo.fitHeightProperty().divide(2));
            imgLogo.getTransforms().add(logoShear);
        }

        if (rootPane != null) {
            // El evento del mouse NO modifica nodos directamente (0% lag al pasar por los TextField)
            rootPane.setOnMouseMoved(event -> {
                double w = rootPane.getWidth();
                double h = rootPane.getHeight();
                if (w > 0 && h > 0) {
                    targetDeltaX = (event.getSceneX() - (w * 0.5)) / (w * 0.5);
                    targetDeltaY = (event.getSceneY() - (h * 0.5)) / (h * 0.5);
                }
            });

            rootPane.setOnMouseExited(event -> {
                targetDeltaX = 0.0;
                targetDeltaY = 0.0;
            });
        }

        motor3DTimer = new AnimationTimer() {
            private long startNanoTime = -1;

            @Override
            public void handle(long now) {
                if (startNanoTime < 0) startNanoTime = now;
                double elapsedSeconds = (now - startNanoTime) / 1_000_000_000.0;

                // 1. Interpolación suave (Lerp) del puntero del mouse
                smoothDeltaX += (targetDeltaX - smoothDeltaX) * 0.10;
                smoothDeltaY += (targetDeltaY - smoothDeltaY) * 0.10;

                // 2. Giro 3D continuo del logo + reacción a la posición del mouse
                if (imgLogo != null) {
                    double angle = (elapsedSeconds * 1.45) + (smoothDeltaX * 0.35);
                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);

                    imgLogo.setScaleX(cos);
                    logoShear.setY((sin * 0.15) + (smoothDeltaY * 0.05));
                    logoShear.setX(smoothDeltaX * 0.05);
                }

                // 3. Rotación fluida de los anillos orbitales
                if (ringOuter != null) {
                    ringOuter.setRotate((elapsedSeconds * 26.0) % 360.0);
                }
                if (ringInner != null) {
                    ringInner.setRotate(-(elapsedSeconds * 40.0) % 360.0);
                }

                // 4. Levitación del contenedor del logo + Parallax profundo
                if (logo3DContainer != null) {
                    logo3DContainer.setTranslateX(smoothDeltaX * 14.0);
                    logo3DContainer.setTranslateY((Math.sin(elapsedSeconds * 2.2) * 8.0) + (smoothDeltaY * 14.0));
                }

                // 5. Desplazamiento Parallax de la tarjeta principal (sin recalcular su sombra)
                if (loginCard != null) {
                    loginCard.setTranslateX(-smoothDeltaX * 9.0);
                    loginCard.setTranslateY(-smoothDeltaY * 9.0);
                }
            }
        };
        motor3DTimer.start();
    }

    @FXML
    void iniciarSesion(ActionEvent event) {
        String usuario = txtUsuario.getText() != null ? txtUsuario.getText().trim() : "";
        String password = txtPassword.getText() != null ? txtPassword.getText() : "";

        if (usuario.isEmpty() || password.isEmpty()) {
            mostrarError("Ingrese usuario y contraseña.");
            return;
        }

        Usuario autenticado = usuarioDAO.autenticar(usuario, password);
        if (autenticado == null) {
            mostrarError("Usuario o contraseña incorrectos.");
            return;
        }

        SesionActual.iniciarSesion(autenticado);
        mostrarError("");

        if (motor3DTimer != null) {
            motor3DTimer.stop();
        }

        try {
            Stage stage = (Stage) txtUsuario.getScene().getWindow();

            URL menuUrl = getClass().getResource("/org/eesppj/sistemareportesapp/main-view.fxml");
            if (menuUrl == null) menuUrl = getClass().getResource("/main-view.fxml");

            if (menuUrl == null) {
                mostrarError("No se encontró la vista del menú principal.");
                return;
            }

            Parent rootMenu = FXMLLoader.load(menuUrl);
            Scene escenaActual = stage.getScene();
            if (escenaActual != null) {
                escenaActual.setRoot(rootMenu);
            } else {
                stage.setScene(new Scene(rootMenu));
            }

            stage.setTitle("Sistema de Reportes - Menú Principal");
            stage.setMaximized(true);
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo cargar el menú principal: " + e.getMessage());
        }
    }

    private void mostrarError(String mensaje) {
        if (lblError != null) {
            lblError.setText(mensaje);
        } else if (mensaje != null && !mensaje.isEmpty()) {
            Alert alert = Dialogos.alerta(Alert.AlertType.ERROR);
            alert.setTitle("Error de acceso");
            alert.setHeaderText(null);
            alert.setContentText(mensaje);
            alert.showAndWait();
        }

        if (mensaje != null && !mensaje.isEmpty()) {
            animarSacudidaError();
        }
    }

    private void ejecutarAnimacionEntrada() {
        if (loginCard == null) return;

        loginCard.setOpacity(0);
        loginCard.setScaleX(0.86);
        loginCard.setScaleY(0.86);

        Timeline entrada = new Timeline(
                new KeyFrame(Duration.millis(650),
                        new KeyValue(loginCard.opacityProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(loginCard.scaleXProperty(), 1.0, Interpolator.SPLINE(0.16, 1, 0.3, 1)),
                        new KeyValue(loginCard.scaleYProperty(), 1.0, Interpolator.SPLINE(0.16, 1, 0.3, 1))
                )
        );
        entrada.play();
    }

    private void animarEsferasDeFondo() {
        if (orb1 != null) {
            orb1.setCache(true);
            orb1.setCacheHint(CacheHint.SPEED);

            TranslateTransition moveOrb1 = new TranslateTransition(Duration.seconds(6), orb1);
            moveOrb1.setByX(80);
            moveOrb1.setByY(50);
            moveOrb1.setAutoReverse(true);
            moveOrb1.setCycleCount(Animation.INDEFINITE);
            moveOrb1.play();
        }

        if (orb2 != null) {
            orb2.setCache(true);
            orb2.setCacheHint(CacheHint.SPEED);

            TranslateTransition moveOrb2 = new TranslateTransition(Duration.seconds(7.5), orb2);
            moveOrb2.setByX(-90);
            moveOrb2.setByY(-60);
            moveOrb2.setAutoReverse(true);
            moveOrb2.setCycleCount(Animation.INDEFINITE);
            moveOrb2.play();
        }
    }

    private void configurarHoverBoton() {
        if (btnIngresar == null) return;

        btnIngresar.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(140), btnIngresar);
            st.setToX(1.025);
            st.setToY(1.025);
            st.play();
        });
        btnIngresar.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(140), btnIngresar);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    private void configurarRecorteBanner() {
        if (leftBanner == null) return;

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(leftBanner.widthProperty());
        clip.heightProperty().bind(leftBanner.heightProperty());
        clip.setArcWidth(48);
        clip.setArcHeight(48);
        leftBanner.setClip(clip);
    }

    private void animarSacudidaError() {
        if (formContainer == null) return;

        Timeline shake = new Timeline(
                new KeyFrame(Duration.millis(0), new KeyValue(formContainer.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(55), new KeyValue(formContainer.translateXProperty(), -12)),
                new KeyFrame(Duration.millis(110), new KeyValue(formContainer.translateXProperty(), 12)),
                new KeyFrame(Duration.millis(165), new KeyValue(formContainer.translateXProperty(), -8)),
                new KeyFrame(Duration.millis(220), new KeyValue(formContainer.translateXProperty(), 8)),
                new KeyFrame(Duration.millis(275), new KeyValue(formContainer.translateXProperty(), 0))
        );
        shake.play();
    }
}