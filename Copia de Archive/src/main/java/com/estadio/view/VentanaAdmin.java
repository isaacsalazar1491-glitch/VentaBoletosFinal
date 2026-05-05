package com.estadio.view;

import com.estadio.repository.ReporteRepository;
import com.estadio.service.GestorAsientos;
import com.estadio.service.GestorBoletos;
import com.estadio.service.GestorEventos;
import com.estadio.service.GestorReportes;
import javafx.concurrent.Worker;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import netscape.javascript.JSObject;

/**
 * Ventana JavaFX exclusiva para el panel de administración.
 * Arranca en login-admin.html y tras autenticarse carga admin.html.
 * No interfiere en nada con VentanaWebView (app de clientes).
 */
public class VentanaAdmin {

    public VentanaAdmin(Stage stage) {
        GestorAsientos gestorAsientos = new GestorAsientos();
        gestorAsientos.cargarDesdeDB();
        GestorBoletos  gestorBoletos  = new GestorBoletos(gestorAsientos);
        GestorReportes gestorReportes = new GestorReportes(new ReporteRepository());
        com.estadio.repository.UsuarioRepository usuarioRepo = new com.estadio.repository.UsuarioRepository();
        GestorEventos  gestorEventos  = new GestorEventos(usuarioRepo);

        WebView    webView = new WebView();
        webView.setPrefSize(1280, 820);
        WebEngine  engine  = webView.getEngine();

        // Bridge exclusivo para admin — no modifica JavaBridge
        JavaBridgeAdmin bridge = new JavaBridgeAdmin(
                engine, gestorBoletos, gestorAsientos, gestorReportes, gestorEventos);

        engine.getLoadWorker().stateProperty().addListener((obs, old, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("javaApp", bridge);
                engine.executeScript("if(typeof inicializar==='function') inicializar();");
            }
        });

        // Arranca en la pantalla de login del admin
        engine.load(getClass().getResource("/html/login-admin.html").toExternalForm());

        Scene scene = new Scene(webView);
        stage.setTitle("Atmospheric Arena — Panel Administración");
        stage.setScene(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        stage.show();
    }
}