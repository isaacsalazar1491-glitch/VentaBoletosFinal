package com.estadio.repository;

import com.estadio.model.Evento;
import com.estadio.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UsuarioRepository 
{

    /** Devuelve el Usuario si las credenciales son correctas, null si no. */
    public Usuario autenticar(String username, String password) 
    {
        String sql  = "SELECT id, username, nombre, rol FROM usuarios " +
                "WHERE username = ? AND password = ? AND activo = 1";

        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {

            stmt.setString(1, username);
            stmt.setString(2, password);

            try (ResultSet rs = stmt.executeQuery()) 
            {
                if (rs.next()) 
                {
                    return new Usuario(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("nombre"),
                            Usuario.Rol.valueOf(rs.getString("rol"))
                    );
                }
            }
        } catch (SQLException e) 
        {
            System.err.println("Error al autenticar: " + e.getMessage());
        }
        return null;
    }

    // ── Gestión de eventos ───────────────────────────────────

    public Evento getEventoPorId(String id) 
    {
        String sql = "SELECT id, nombre, fecha, lugar, imagen_url FROM eventos WHERE id = ?";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) 
            {
                if (rs.next()) 
                {
                    return new Evento(
                            rs.getString("id"),
                            rs.getString("nombre"),
                            rs.getString("fecha"),
                            rs.getString("lugar"),
                            rs.getString("imagen_url"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener evento: " + e.getMessage());
        }
        return null;
    }

    /** Devuelve todos los eventos de la DB como lista de objetos Evento. */
    public List<Evento> getAllEventos() 
    {
        String sql = "SELECT id, nombre, fecha, lugar, imagen_url FROM eventos ORDER BY id";
        List<Evento> lista = new ArrayList<>();
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) 
        {
            while (rs.next()) {
                lista.add(new Evento(
                        rs.getString("id"),
                        rs.getString("nombre"),
                        rs.getString("fecha"),
                        rs.getString("lugar"),
                        rs.getString("imagen_url")));
            }
        } catch (SQLException e) 
        {
            System.err.println("Error al obtener todos los eventos: " + e.getMessage());
        }
        return lista;
    }

    public boolean existeEvento(String id) 
    {
        String sql = "SELECT 1 FROM eventos WHERE id = ?";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) 
            {
                return rs.next();
            }
        } catch (SQLException e) 
        {
            System.err.println("Error al verificar evento: " + e.getMessage());
            return false;
        }
    }

    public String getEventosJson() 
    {
        String sql = "SELECT id, nombre, fecha, lugar, imagen_url FROM eventos ORDER BY id";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) 
        {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append(String.format(
                        "{\"id\":\"%s\",\"nombre\":\"%s\",\"fecha\":\"%s\",\"lugar\":\"%s\",\"imagenUrl\":\"%s\"}",
                        esc(rs.getString("id")),
                        esc(rs.getString("nombre")),
                        esc(rs.getString("fecha")),
                        esc(rs.getString("lugar")),
                        esc(rs.getString("imagen_url"))));
                first = false;
            }
        } catch (SQLException e) 
        {
            System.err.println("Error al obtener eventos: " + e.getMessage());
        }
        return sb.append("]").toString();
    }

    public boolean crearEvento(String id, String nombre, String fecha,
                               String lugar, String imagenUrl) 
    {
        String sql = "INSERT INTO eventos (id, nombre, fecha, lugar, imagen_url, " +
                "asientos_disponibles) VALUES (?, ?, ?, ?, ?, 100)";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setString(1, id);
            stmt.setString(2, nombre);
            stmt.setString(3, fecha);
            stmt.setString(4, lugar);
            stmt.setString(5, imagenUrl);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) 
        {
            System.err.println("Error al crear evento: " + e.getMessage());
            return false;
        }
    }

    public boolean editarEvento(String id, String nombre, String fecha,
                                String lugar, String imagenUrl) 
    {
        String sql = "UPDATE eventos SET nombre=?, fecha=?, lugar=?, imagen_url=? WHERE id=?";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setString(1, nombre);
            stmt.setString(2, fecha);
            stmt.setString(3, lugar);
            stmt.setString(4, imagenUrl);
            stmt.setString(5, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) 
        {
            System.err.println("Error al editar evento: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarEvento(String id) 
    {
        try (Connection conn = ConexionDB.conectar()) 
        {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement s1 = conn.prepareStatement(
                        "UPDATE reportes_venta SET evento_id = NULL WHERE evento_id = ?")) 
                {
                    s1.setString(1, id);
                    s1.executeUpdate();
                }
                try (PreparedStatement s2 = conn.prepareStatement(
                        "DELETE FROM boletos WHERE evento_id = ?")) 
                {
                    s2.setString(1, id);
                    s2.executeUpdate();
                } catch (SQLException ignored) { }
                try (PreparedStatement s3 = conn.prepareStatement(
                        "DELETE FROM eventos WHERE id = ?")) 
                {
                    s3.setString(1, id);
                    int rows = s3.executeUpdate();
                    conn.commit();
                    return rows > 0;
                }
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("Error al eliminar evento: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.err.println("Error al eliminar evento: " + e.getMessage());
            return false;
        }
    }

    // ── Reportes ─────────────────────────────────────────────

    public String getReportesJson(int limite) 
    {
        String sql = "SELECT r.id, r.fecha_hora, r.categoria, r.cantidad_boletos, " +
                "r.total_generado, e.nombre AS evento " +
                "FROM reportes_venta r " +
                "LEFT JOIN eventos e ON r.evento_id = e.id " +
                "ORDER BY r.fecha_hora DESC LIMIT ?";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setInt(1, limite);
            try (ResultSet rs = stmt.executeQuery()) 
            {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    sb.append(String.format(
                            "{\"id\":%d,\"fechaHora\":\"%s\",\"categoria\":\"%s\"," +
                                    "\"cantidad\":%d,\"total\":%.2f,\"evento\":\"%s\"}",
                            rs.getInt("id"),
                            rs.getString("fecha_hora"),
                            rs.getString("categoria"),
                            rs.getInt("cantidad_boletos"),
                            rs.getDouble("total_generado"),
                            esc(rs.getString("evento"))
                    ));
                    first = false;
                }
            }
        } catch (SQLException e) 
        {
            System.err.println("Error al obtener reportes: " + e.getMessage());
        }
        return sb.append("]").toString();
    }

    // ── Precios de categorías ─────────────────────────────────

public java.util.Map<String, Double> getPreciosDB() 
{
    java.util.Map<String, Double> precios = new java.util.HashMap<>();
    String sql = "SELECT categoria, precio FROM precios_categoria"; 
    
    try (Connection conn = ConexionDB.conectar();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {
        
        while (rs.next()) {
            String cat = rs.getString("categoria").trim().toUpperCase();
            double monto = rs.getDouble("precio");
            precios.put(cat, monto); 
        }

    } catch (SQLException e) 
    {
        System.err.println("ERROR SQL en precios: " + e.getMessage());
    }
    return precios;
}

    public boolean actualizarPrecioDB(String categoria, double precio) {
        String sql = "INSERT INTO precios_categoria (categoria, precio) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE precio = VALUES(precio)";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, categoria);
            stmt.setDouble(2, precio);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error al actualizar precio: " + e.getMessage());
            return false;
        }
    }

    // ── Helpers ───────────────────────────────────────────────

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}