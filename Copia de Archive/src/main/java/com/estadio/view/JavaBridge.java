package com.estadio.view;

import com.estadio.model.Boleto;
import com.estadio.model.Categoria;
import com.estadio.model.Evento;
import com.estadio.repository.UsuarioRepository;
import com.estadio.service.GestorAsientos;
import com.estadio.service.GestorBoletos;
import com.estadio.service.GestorEventos;
import com.estadio.service.GestorReportes;
import com.estadio.service.ServicioEmail; // ✅ 1. Import nuevo
import javafx.application.Platform;
import javafx.scene.web.WebEngine;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JavaBridge {

    private final WebEngine engine;
    private final GestorBoletos gestorBoletos;
    private final GestorAsientos gestorAsientos;
    private final GestorReportes gestorReportes;
    private final GestorEventos gestorEventos;
    private final UsuarioRepository usuarioRepo;
    private final ServicioEmail servicioEmail = new ServicioEmail(); // ✅ 2. Campo nuevo

    private Evento eventoActual = null;

    public JavaBridge(WebEngine engine, GestorBoletos gestorBoletos,
                      GestorAsientos gestorAsientos, GestorReportes gestorReportes,
                      GestorEventos gestorEventos, UsuarioRepository usuarioRepo) {
        this.engine = engine;
        this.gestorBoletos = gestorBoletos;
        this.gestorAsientos = gestorAsientos;
        this.gestorReportes = gestorReportes;
        this.gestorEventos = gestorEventos;
        this.usuarioRepo = usuarioRepo;
    }

    // ── home.html ────────────────────────────────────────────

    public String getEventos() {
        return usuarioRepo.getEventosJson();
    }

    public String getPrecios() {
        java.util.Map<String, Double> p = usuarioRepo.getPreciosDB();
        double vip  = p.getOrDefault("VIP",          gestorBoletos.getPrecio(Categoria.VIP));
        double pref = p.getOrDefault("PREFERENCIAL",  gestorBoletos.getPrecio(Categoria.PREFERENCIAL));
        double gral = p.getOrDefault("GENERAL",       gestorBoletos.getPrecio(Categoria.GENERAL));
        return String.format("{\"VIP\":%.2f,\"PREFERENCIAL\":%.2f,\"GENERAL\":%.2f}", vip, pref, gral);
    }

    public void navegarASeleccion(String eventoId) {
        eventoActual = gestorEventos.getEvento(eventoId);
        Platform.runLater(() ->
                engine.load(getClass().getResource("/html/seleccion.html").toExternalForm()));
    }

    public void navegarAHome() {
        Platform.runLater(() ->
                engine.load(getClass().getResource("/html/home.html").toExternalForm()));
    }

    // ── seleccion.html ───────────────────────────────────────

    public String getInfoEvento() {
        if (eventoActual == null) return "{}";
        return String.format(
                "{\"id\":\"%s\",\"nombre\":\"%s\",\"fecha\":\"%s\"," +
                        "\"lugar\":\"%s\",\"imagenUrl\":\"%s\"}",
                eventoActual.getId(), esc(eventoActual.getNombre()),
                esc(eventoActual.getFecha()), esc(eventoActual.getLugar()),
                esc(eventoActual.getImagenUrl()));
    }

    public String getAsientosEvento() {
        if (eventoActual == null) return "{}";
        StringBuilder sb = new StringBuilder("{");
        Categoria[] cats = Categoria.values();
        for (int ci = 0; ci < cats.length; ci++) {
            if (ci > 0) sb.append(",");
            sb.append("\"").append(cats[ci].name()).append("\":[");

            boolean[][] m = gestorAsientos.getCuadricula(eventoActual.getId(), cats[ci]);

            for (int i = 0; i < GestorAsientos.FILAS; i++) {
                if (i > 0) sb.append(",");
                sb.append("[");
                for (int j = 0; j < GestorAsientos.COLUMNAS; j++) {
                    if (j > 0) sb.append(",");
                    sb.append(m[i][j] ? "true" : "false");
                }
                sb.append("]");
            }
            sb.append("]");
        }
        return sb.append("}").toString();
    }

    public String getInfoCategorias() {
        if (eventoActual == null) return "[]";
        java.util.Map<String, Double> preciosDB = usuarioRepo.getPreciosDB();
        StringBuilder sb = new StringBuilder("[");
        Categoria[] cats = Categoria.values();
        for (int i = 0; i < cats.length; i++) {
            if (i > 0) sb.append(",");
            Categoria cat = cats[i];
            double precio = preciosDB.getOrDefault(cat.name(), gestorBoletos.getPrecio(cat));
            int disponibles = gestorAsientos.contarDisponibles(eventoActual.getId(), cat);
            sb.append(String.format(
                    "{\"id\":\"%s\",\"nombre\":\"%s\",\"precio\":%.2f,\"disponibles\":%d}",
                    cat.name(), cat.toString(), precio, disponibles));
        }
        return sb.append("]").toString();
    }

    // ✅ 3. Firma actualizada: ahora recibe también el correo del comprador
    public void confirmarCompraMixta(String asientosStr, String email) {
        System.out.println("DEBUG: Recibiendo compra -> " + asientosStr + " | email: " + email);
        if (eventoActual == null) return;

        Platform.runLater(() -> {
            try {
                if (asientosStr == null || asientosStr.isBlank()) {
                    engine.executeScript("mostrarError('Selecciona al menos un asiento.')");
                    return;
                }

                Map<Categoria, List<int[]>> grupos = new HashMap<>();
                for (Categoria cat : Categoria.values()) grupos.put(cat, new ArrayList<>());

                for (String parte : asientosStr.split(";")) {
                    String[] t = parte.split(",");
                    int f = Integer.parseInt(t[0].trim());
                    int c = Integer.parseInt(t[1].trim());
                    Categoria cat = Categoria.valueOf(t[2].trim());
                    grupos.get(cat).add(new int[]{f, c});
                }

                List<Boleto> todosComprados = new ArrayList<>();
                for (Map.Entry<Categoria, List<int[]>> entry : grupos.entrySet()) {
                    if (entry.getValue().isEmpty()) continue;

                    List<Boleto> grupo = gestorBoletos.registrarVentaEnBloque(
                            eventoActual.getId(), entry.getKey(), entry.getValue());

                    todosComprados.addAll(grupo);

                    gestorReportes.generarYGuardarReporte(entry.getKey(), grupo, eventoActual.getId());
                }

                double total = todosComprados.stream().mapToDouble(Boleto::getPrecio).sum();

                // ✅ Enviar ticket por correo en hilo separado para no bloquear la UI
                final Evento eventoParaEmail = eventoActual;
                final List<Boleto> boletosParaEmail = new ArrayList<>(todosComprados);
                new Thread(() ->
                    servicioEmail.enviarTicket(email, eventoParaEmail, boletosParaEmail, total)
                ).start();

                engine.executeScript("mostrarExito(" + todosComprados.size() + "," + total + ")");

            } catch (IllegalStateException | IllegalArgumentException e) {
                engine.executeScript("mostrarError('" + esc(e.getMessage()) + "')");
            } catch (IOException e) {
                engine.executeScript("mostrarError('Error al guardar reporte en disco.')");
            } catch (Exception e) {
                engine.executeScript("mostrarError('Error crítico: " + e.getClass().getSimpleName() + "')");
            }
        });
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\'");
    }
}