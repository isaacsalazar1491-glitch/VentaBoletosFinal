package com.estadio.model;

import java.util.UUID;

public class Boleto 
{
    private final String idBoleto; 
    private Categoria categoria; // Usamos el Enum para mantener la consistencia
    private double precio;
    private String numAsiento;
    private String estado;

    public Boleto(Categoria categoria, double precio, String numAsiento) 
    {
        if (categoria == null) 
        {
            throw new IllegalArgumentException("La categoría no puede ser null.");
        }
        if (precio <= 0) 
        {
            throw new IllegalArgumentException("El precio debe ser mayor a 0.");
        }
        
        this.idBoleto = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.categoria = categoria;
        this.precio = precio;
        this.numAsiento = numAsiento;
        this.estado = "Vendido"; 
    }

    // --- Getters y Setters ---
    public String getIdBoleto() 
    { 
        return idBoleto; 
    }
    
    public Categoria getCategoria() 
    { 
        return categoria; 
    }
    public void setCategoria(Categoria categoria) 
    { 
        this.categoria = categoria; 
    }
    
    public double getPrecio() 
    { 
        return precio; 
    }
    public void setPrecio(double precio) 
    { 
        this.precio = precio; 
    }
    
    public String getNumAsiento() 
    { 
        return numAsiento; 
    }
    public void setNumAsiento(String numAsiento) 
    { 
        this.numAsiento = numAsiento; 
    }
    
    public String getEstado() 
    { 
        return estado; 
    }
    public void setEstado(String estado) 
    { 
        this.estado = estado; 
    }

    @Override
    public String toString() 
    {
        return String.format("[%s] %s | Asiento: %s | $%.2f | %s",
                idBoleto, categoria.name(), numAsiento, precio, estado);
    }
}
