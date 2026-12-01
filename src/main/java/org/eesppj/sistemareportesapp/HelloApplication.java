package org.eesppj.sistemareportesapp;

import org.eesppj.sistemareportesapp.ui.Apariencia;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.eesppj.sistemareportesapp.db.DatabaseManager;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {

        Apariencia.instalar();

        // Inicializamos la base de datos
        try {
            DatabaseManager.inicializarBaseDeDatos();
            org.eesppj.sistemareportesapp.service.CierrePeriodosService.recuperar();
        } catch (Exception e) {
            org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo iniciar el sistema", e);
            javafx.application.Platform.exit(); return;
        }
        // Última barrera para fallos imprevistos de acciones JavaFX: también se informa en pantalla.
        Thread.currentThread().setUncaughtExceptionHandler((hilo, error) ->
            org.eesppj.sistemareportesapp.ui.Errores.mostrar("No se pudo completar la operación", error));

        // Cargamos la pantalla de inicio de sesión (el menú principal solo es accesible tras autenticarse)
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("login.fxml"));

        // Ajustamos el tamaño de la ventana al login
        Scene scene = new Scene(fxmlLoader.load(), 950, 560);

        Apariencia.aplicar(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(560);

        stage.setTitle("Sistema de Reportes - Iniciar Sesión");
        stage.setScene(scene);
        // Evitamos que el usuario cambie el tamaño de la ventana del menú para que no se deforme
        stage.setResizable(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}