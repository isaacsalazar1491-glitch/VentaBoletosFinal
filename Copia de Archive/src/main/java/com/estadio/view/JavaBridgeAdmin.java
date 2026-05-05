package com.estadio.view;

import com.estadio.model.Categoria;
import com.estadio.model.Evento;
import com.estadio.repository.UsuarioRepository;
import com.estadio.service.GestorAsientos;
import com.estadio.service.GestorBoletos;
import com.estadio.service.GestorEventos;
import com.estadio.service.GestorReportes;
import javafx.application.Platform;
import javafx.scene.web.WebEngine;

/**
 * Bridge exclusivo del panel de administración.
 * Completamente independiente de JavaBridge (app de clientes).
 */
public class JavaBridgeAdmin {

    private final WebEngine         engine;
    private final GestorBoletos     gestorBoletos;
    private final GestorAsientos    gestorAsientos;
    private final GestorReportes    gestorReportes;
    private final GestorEventos     gestorEventos;
    private final UsuarioRepository usuarioRepo;

    private boolean autenticado = false;

    public JavaBridgeAdmin(WebEngine engine, GestorBoletos gestorBoletos,
                           GestorAsientos gestorAsientos, GestorReportes gestorReportes,
                           GestorEventos gestorEventos) {
        this.engine         = engine;
        this.gestorBoletos  = gestorBoletos;
        this.gestorAsientos = gestorAsientos;
        this.gestorReportes = gestorReportes;
        this.gestorEventos  = gestorEventos;
        this.usuarioRepo    = new UsuarioRepository();
    }

    // ══════════════════════════════════════════════════════════
    //  LOGIN ADMIN
    // ══════════════════════════════════════════════════════════

    public String login(String username, String password) {
        if (username == null || username.isBlank() ||
                password == null || password.isBlank()) {
            return "ERROR:Completa todos los campos.";
        }
        var usuario = usuarioRepo.autenticar(username.trim(), password);
        if (usuario == null || !usuario.esAdmin()) {
            return "ERROR:Credenciales incorrectas o sin permisos de administrador.";
        }
        autenticado = true;
        return "OK";
    }

    public void navegarAAdmin() {
        if (!autenticado) return;
        Platform.runLater(() ->
                engine.load(getClass().getResource("/html/admin.html").toExternalForm()));
    }

    public void cerrarSesion() {
        autenticado = false;
        Platform.runLater(() ->
                engine.load(getClass().getResource("/html/login-admin.html").toExternalForm()));
    }

    // ══════════════════════════════════════════════════════════
    //  EVENTOS — siempre desde DB para reflejar estado real
    // ══════════════════════════════════════════════════════════

    public String getEventos() {
        if (!autenticado) return "[]";
        return usuarioRepo.getEventosJson();
    }

    public String adminCrearEvento(String id, String nombre, String fecha,
                                   String lugar, String imagenUrl) {
        if (!autenticado) return "ERROR:No autenticado.";
        try {
            // Verificar duplicado en DB antes de intentar insertar
            if (usuarioRepo.existeEvento(id)) {
                return "ERROR:Ya existe un evento con ID " + id + ".";
            }
            boolean ok = usuarioRepo.crearEvento(id, nombre, fecha, lugar, imagenUrl);
            return ok ? "OK" : "ERROR:No se pudo guardar en la base de datos.";
        } catch (Exception e) {
            return "ERROR:" + e.getMessage();
        }
    }

    public String adminEditarEvento(String id, String nombre, String fecha,
                                    String lugar, String imagenUrl) {
        if (!autenticado) return "ERROR:No autenticado.";
        boolean ok = usuarioRepo.editarEvento(id, nombre, fecha, lugar, imagenUrl);
        return ok ? "OK" : "ERROR:No se encontró el evento.";
    }

    public String adminEliminarEvento(String id) {
        if (!autenticado) return "ERROR:No autenticado.";
        boolean ok = usuarioRepo.eliminarEvento(id);
        return ok ? "OK" : "ERROR:No se encontró el evento.";
    }

    // ══════════════════════════════════════════════════════════
    //  PRECIOS
    // ══════════════════════════════════════════════════════════

    public String adminGetPrecios() {
        if (!autenticado) return "{}";
        // Leer siempre desde DB para mostrar el valor real persistido
        java.util.Map<String, Double> p = usuarioRepo.getPreciosDB();
        if (p.isEmpty()) {
            // Fallback al HashMap en memoria si la tabla aún no existe
            return String.format("{\"VIP\":%.2f,\"PREFERENCIAL\":%.2f,\"GENERAL\":%.2f}",
                    gestorBoletos.getPrecio(Categoria.VIP),
                    gestorBoletos.getPrecio(Categoria.PREFERENCIAL),
                    gestorBoletos.getPrecio(Categoria.GENERAL));
        }
        return String.format("{\"VIP\":%.2f,\"PREFERENCIAL\":%.2f,\"GENERAL\":%.2f}",
                p.getOrDefault("VIP", 500.0),
                p.getOrDefault("PREFERENCIAL", 250.0),
                p.getOrDefault("GENERAL", 100.0));
    }

    public String adminActualizarPrecio(String zona, double precio) {
        if (!autenticado) return "ERROR:No autenticado.";
        try {
            Categoria cat = Categoria.valueOf(zona.toUpperCase());
            // 1. Actualizar HashMap en memoria (efecto inmediato en seleccion.html)
            gestorBoletos.actualizarPrecio(cat, precio);
            // 2. Persistir en DB (sobrevive reinicios de la app)
            boolean ok = usuarioRepo.actualizarPrecioDB(zona.toUpperCase(), precio);
            if (!ok) return "ERROR:Actualizado en memoria pero no se guardó en la base de datos.";
            return "OK";
        } catch (Exception e) {
            return "ERROR:" + e.getMessage();
        }
    }

    // ══════════════════════════════════════════════════════════
    //  REPORTES
    // ══════════════════════════════════════════════════════════

    public String adminGetReportes() {
        if (!autenticado) return "[]";
        return usuarioRepo.getReportesJson(50);
    }
}