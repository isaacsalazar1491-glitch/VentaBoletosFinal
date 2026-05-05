package com.estadio;

import com.estadio.view.VentanaAdmin;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Punto de entrada del panel de administración.
 * Ejecutable independiente — los clientes nunca lo ven.
 *
 * Para correrlo en IntelliJ: Run Configuration → Main class = com.estadio.AdminApp
 * Para compilarlo como jar aparte ver pom-admin.xml
 */
public class AdminApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        new VentanaAdmin(primaryStage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
