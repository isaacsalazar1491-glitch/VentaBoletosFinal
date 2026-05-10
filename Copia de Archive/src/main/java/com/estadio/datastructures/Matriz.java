/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.estadio.datastructures;

/**
 * Representa la matriz física de asientos.
 */
public class Matriz 
{
    private final boolean[][] datos; // false = disponible, true = ocupado
    private final int filas;
    private final int columnas;

    public Matriz(int filas, int columnas) 
    {
        this.filas = filas;
        this.columnas = columnas;
        this.datos = new boolean[filas][columnas];
    }

    public boolean verificarDisponibilidad(int f, int c) 
    {
        // Validacion de coordenadas para evitar errores de ejecución
        if (f < 0 || f >= filas || c < 0 || c >= columnas) return false;
        return !datos[f][c]; 
    }

    public void marcarComoOcupado(int f, int c) 
    {
        if (f >= 0 && f < filas && c >= 0 && c < columnas) 
        {
            datos[f][c] = true; 
        }
    }

    // Retorna la matriz interna para uso de la interfaz gráfica
    public boolean[][] getDatos() {
        return datos;
    }
}