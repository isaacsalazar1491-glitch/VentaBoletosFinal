package com.estadio.service;

// 1. IMPORTANTE: Estos imports conectan tus estructuras manuales con el servicio
import com.estadio.datastructures.ListaEnlazadaBoletos;
import com.estadio.datastructures.MapaPrecios;
import com.estadio.model.Boleto;
import com.estadio.model.Categoria;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestiona el registro de boletos vendidos y centraliza la consulta de costos
 * utilizando las estructuras personalizadas MapaPrecios y ListaEnlazadaBoletos.
 */
public class GestorBoletos {

    // Estructura personalizada para el manejo de costos (Requisito 3)
    private MapaPrecios catalogoPrecios;
    
    // Mapa que asocia cada evento/categoría con  propia lista enlazada (Requisito 1)
    private final Map<String, ListaEnlazadaBoletos> boletosVendidos = new HashMap<>();
    private final GestorAsientos gestorAsientos;

    public GestorBoletos(GestorAsientos gestorAsientos) 
    {
        if (gestorAsientos == null)
            throw new IllegalArgumentException("GestorAsientos no puede ser null.");
        this.gestorAsientos = gestorAsientos;
        
        // Inicialización segura del catálogo
        this.catalogoPrecios = new MapaPrecios(new HashMap<>());
    }

    /**
     * Carga los precios desde la DB hacia tu MapaPrecios manual.
     */
    public void cargarPreciosDesdeDB(Map<String, Double> preciosDB) 
    {
        this.catalogoPrecios = new MapaPrecios(new HashMap<>(preciosDB));
    }

    private String clave(String eventoId, Categoria categoria) 
    {
        return eventoId + "::" + categoria.name();
    }

    /**
     * Devuelve lista enlazada manual para la categoría y evento indicados.
     */
    private ListaEnlazadaBoletos getLista(String eventoId, Categoria categoria) 
    {
        return boletosVendidos.computeIfAbsent(clave(eventoId, categoria), k -> new ListaEnlazadaBoletos());
    }

    /**
     * Registra la venta y utiliza el método insertarALFinal de lalista manual.
     */
public List<Boleto> registrarVentaEnBloque(String eventoId, Categoria categoria, List<int[]> asientos) 
{
    if (asientos == null || asientos.isEmpty())
        throw new IllegalArgumentException("La lista de asientos no puede ser null o vacía.");

    // 1. Verificar y marcar en Matriz 
    gestorAsientos.ocuparAsientosEnBloque(eventoId, categoria, asientos);

    // 2. Crear boletos y guardar en BD
    double precio = catalogoPrecios.obtenerPrecio(categoria.name());
    List<Boleto> nuevos = new ArrayList<>();

    for (int[] a : asientos) 
    {
        String numAsiento = (char)('A' + a[0]) + String.valueOf(a[1] + 1);
        Boleto b = new Boleto(categoria, precio, numAsiento);
        getLista(eventoId, categoria).insertarALFinal(b);
        nuevos.add(b);
        guardarBoletoEnDB(eventoId, b); 
    }

    return nuevos;
}

private void guardarBoletoEnDB(String eventoId, Boleto b) 
{
    String sql = "INSERT INTO boletos (id, numero_asiento, categoria, vendido, evento_id) " +
                 "VALUES (?, ?, ?, 1, ?)";

    try (java.sql.Connection conn = com.estadio.repository.ConexionDB.conectar();
         java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) 
    {

        stmt.setString(1, b.getIdBoleto());
        stmt.setString(2, b.getNumAsiento());
        stmt.setString(3, b.getCategoria().name());
        stmt.setString(4, eventoId);
        stmt.executeUpdate();

        System.out.println("Boleto guardado: " + b.getNumAsiento() + " - " + b.getCategoria());

    } catch (java.sql.SQLException e) 
    {
        System.err.println("Error al guardar boleto: " + e.getMessage());
    }
}

    /**
     * Devuelve una lista estándar de Java para que la interfaz (WebView) la pueda leer,
     * pero extrayendo los datos de tu ListaEnlazadaBoletos manual.
     */
    public List<Boleto> getBoletosVendidos(String eventoId, Categoria categoria) 
    {
        return getLista(eventoId, categoria).obtenerTodos(); 
    }

    public double getPrecio(Categoria categoria) 
    { 
        return catalogoPrecios.obtenerPrecio(categoria.name()); 
    }

    public void actualizarPrecio(Categoria categoria, double precio) 
    {
        catalogoPrecios.actualizarPrecio(categoria.name(), precio);
    }

    public void imprimirCatalogo() 
    {
        catalogoPrecios.mostrarTodosLosPrecios();
    }
    
    
}