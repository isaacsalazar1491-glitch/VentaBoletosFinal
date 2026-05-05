package com.estadio.service;

import com.estadio.model.Categoria;
import com.estadio.repository.ConexionDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorAsientos {

    public static final int FILAS    = 10;
    public static final int COLUMNAS = 10;

    private final Map<String, boolean[][]> matrices = new HashMap<>();

    private String clave(String eventoId, Categoria categoria) {
        return eventoId + "::" + categoria.name();
    }

    private boolean[][] obtenerOCrear(String eventoId, Categoria categoria) {
        return matrices.computeIfAbsent(clave(eventoId, categoria),
                k -> new boolean[FILAS][COLUMNAS]);
    }

    public boolean isDisponible(String eventoId, Categoria categoria, int fila, int columna) {
        validarCoordenadas(fila, columna);
        return !obtenerOCrear(eventoId, categoria)[fila][columna];
    }

    public boolean[][] getMatrizAsientos(String eventoId, Categoria categoria) {
        boolean[][] original = obtenerOCrear(eventoId, categoria);
        boolean[][] copia    = new boolean[FILAS][COLUMNAS];
        for (int i = 0; i < FILAS; i++)
            System.arraycopy(original[i], 0, copia[i], 0, COLUMNAS);
        return copia;
    }

    // Filas que pertenecen a cada zona (coincide con ZONA_POR_FILA del JS):
    // VIP: filas 0-1  (2×10 = 20 asientos)
    // PREFERENCIAL: filas 2-4 (3×10 = 30 asientos)
    // GENERAL: filas 5-9 (5×10 = 50 asientos)
    private int filaInicio(Categoria categoria) {
        switch (categoria) {
            case VIP:          return 0;
            case PREFERENCIAL: return 2;
            case GENERAL:      return 5;
            default:           return 0;
        }
    }

    private int filaFin(Categoria categoria) {
        switch (categoria) {
            case VIP:          return 2;   // exclusivo
            case PREFERENCIAL: return 5;
            case GENERAL:      return 10;
            default:           return FILAS;
        }
    }

    public int contarDisponibles(String eventoId, Categoria categoria) {
        boolean[][] m = obtenerOCrear(eventoId, categoria);
        int count = 0;
        for (int i = filaInicio(categoria); i < filaFin(categoria); i++)
            for (int j = 0; j < COLUMNAS; j++)
                if (!m[i][j]) count++;
        return count;
    }

    public void ocuparAsiento(String eventoId, Categoria categoria, int fila, int columna) {
        validarCoordenadas(fila, columna);
        if (!isDisponible(eventoId, categoria, fila, columna)) {
            throw new IllegalStateException(
                    "Asiento F" + fila + "-C" + columna + " ya está ocupado en " + eventoId);
        }
        obtenerOCrear(eventoId, categoria)[fila][columna] = true;
    }

    public void ocuparAsientosEnBloque(String eventoId, Categoria categoria, List<int[]> asientos) {
        if (asientos == null || asientos.isEmpty())
            throw new IllegalArgumentException("La lista de asientos no puede ser null o vacía.");

        for (int[] a : asientos) {
            validarCoordenadas(a[0], a[1]);
            if (!isDisponible(eventoId, categoria, a[0], a[1])) {
                throw new IllegalStateException(
                        "El asiento F" + a[0] + "-C" + a[1] + " ya está ocupado. " +
                                "No se procesó ningún asiento.");
            }
        }
        for (int[] a : asientos)
            obtenerOCrear(eventoId, categoria)[a[0]][a[1]] = true;
    }

    private void validarCoordenadas(int fila, int columna) {
        if (fila < 0 || fila >= FILAS || columna < 0 || columna >= COLUMNAS)
            throw new IllegalArgumentException("Coordenadas fuera de rango: F" + fila + "-C" + columna);
    }

    public void cargarDesdeDB() {
        String sql = "SELECT numero_asiento, categoria, evento_id FROM boletos WHERE vendido = 1";
        try (Connection conn = ConexionDB.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String asiento  = rs.getString("numero_asiento");
                String catStr   = rs.getString("categoria");
                String eventoId = rs.getString("evento_id");

                int fila    = asiento.charAt(0) - 'A';
                int columna = Integer.parseInt(asiento.substring(1)) - 1;

                Categoria categoria = Categoria.valueOf(catStr.toUpperCase());
                obtenerOCrear(eventoId, categoria)[fila][columna] = true;
            }
        } catch (SQLException e) {
            System.err.println("Error al cargar asientos desde BD: " + e.getMessage());
        }
    }
}