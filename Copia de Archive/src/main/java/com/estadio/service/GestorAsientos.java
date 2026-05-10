package com.estadio.service;

import com.estadio.datastructures.Matriz; 
import com.estadio.model.Categoria;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorAsientos 
{
    public static final int FILAS = 10;
    public static final int COLUMNAS = 10;

    // El mapa ahora asocia una clave única con un objeto Matriz
    private final Map<String, Matriz> registros = new HashMap<>();

    private String clave(String eventoId, Categoria categoria) 
    {
        return eventoId + "::" + categoria.name();
    }

    private Matriz obtenerMatriz(String eventoId, Categoria categoria) 
    {
        return registros.computeIfAbsent(clave(eventoId, categoria),
                k -> new Matriz(FILAS, COLUMNAS));
    }

    public boolean isDisponible(String eventoId, Categoria categoria, int fila, int columna) 
    {
        return obtenerMatriz(eventoId, categoria).verificarDisponibilidad(fila, columna);
    }

    public void ocuparAsiento(String eventoId, Categoria categoria, int fila, int columna) 
    {
        Matriz m = obtenerMatriz(eventoId, categoria);
        if (!m.verificarDisponibilidad(fila, columna)) {
            throw new IllegalStateException("El asiento ya se encuentra ocupado.");
        }
        m.marcarComoOcupado(fila, columna);
    }

    // Método para que la UI obtenga la cuadrícula de booleanos
    public boolean[][] getCuadricula(String eventoId, Categoria categoria) {
        return obtenerMatriz(eventoId, categoria).getDatos();
    }
    
    /**
 * Ocupa múltiples asientos de forma atómica.
 * Verifica que TODOS estén libres antes de marcar cualquiera como ocupado.
 */
public void ocuparAsientosEnBloque(String eventoId, Categoria categoria, java.util.List<int[]> asientos) {
    if (asientos == null || asientos.isEmpty()) {
        throw new IllegalArgumentException("La lista de asientos no puede estar vacía.");
    }

    // 1. Obtenemos la matriz correspondiente al evento y categoría
    Matriz m = obtenerMatriz(eventoId, categoria);

    // 2. PRIMERO verificamos que TODOS los asientos seleccionados estén libres.
    // Esto evita que si el tercer asiento está ocupado, se aparten los dos primeros por error.
    for (int[] a : asientos) {
        if (!m.verificarDisponibilidad(a[0], a[1])) {
            throw new IllegalStateException("Error: El asiento en Fila " + (a[0] + 1) + 
                                            ", Columna " + (a[1] + 1) + " ya no está disponible.");
        }
    }

    // 3. Si el ciclo anterior terminó sin errores, procedemos a ocuparlos todos.
    for (int[] a : asientos) {
        m.marcarComoOcupado(a[0], a[1]);
    }
}

  public int contarDisponibles(String eventoId, Categoria categoria) {
    boolean[][] m = getCuadricula(eventoId, categoria);
    int count = 0;
    for (int i = 0; i < FILAS; i++) {
        for (int j = 0; j < COLUMNAS; j++) {
            if (!m[i][j]) count++; // Si es false, está disponible
        }
    }
    return count;
}
  
  
  // Agrega este método al final de tu clase GestorAsientos.java
public void cargarDesdeDB() {
    // Consulta para traer solo los boletos que ya fueron vendidos
    String sql = "SELECT numero_asiento, categoria, evento_id FROM boletos WHERE vendido = 1";
    
    try (java.sql.Connection conn = com.estadio.repository.ConexionDB.conectar();
         java.sql.PreparedStatement stmt = conn.prepareStatement(sql);
         java.sql.ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            String asientoStr = rs.getString("numero_asiento"); // Ej: "A5"
            String catStr = rs.getString("categoria");
            String eventoId = rs.getString("evento_id");

            // 1. Convertir el formato "A5" a coordenadas [fila][columna]
            // 'A' - 'A' = 0, 'B' - 'A' = 1, etc.
            int fila = asientoStr.charAt(0) - 'A';
            int columna = Integer.parseInt(asientoStr.substring(1)) - 1;

            // 2. Obtener la categoría como Enum
            com.estadio.model.Categoria categoria = com.estadio.model.Categoria.valueOf(catStr.toUpperCase());
            
            // 3. Marcar como ocupado en la Matriz correspondiente
            obtenerMatriz(eventoId, categoria).marcarComoOcupado(fila, columna);
        }
        System.out.println("Asientos cargados exitosamente desde la base de datos.");
        
    } catch (java.sql.SQLException e) {
        System.err.println("Error crítico al sincronizar asientos con DB: " + e.getMessage());
    } catch (Exception e) {
        System.err.println("Error de formato en datos de asientos: " + e.getMessage());
    }
}


}