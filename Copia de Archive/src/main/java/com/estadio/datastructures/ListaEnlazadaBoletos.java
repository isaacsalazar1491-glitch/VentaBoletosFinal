package com.estadio.datastructures;

import com.estadio.model.Boleto;

class NodoBoleto 
{
    Boleto boleto; 
    NodoBoleto siguiente;

    public NodoBoleto(Boleto boleto) 
    {
        this.boleto = boleto;
        this.siguiente = null;
    }
}

public class ListaEnlazadaBoletos 
{
    private NodoBoleto primero;

    public ListaEnlazadaBoletos() 
    {
        this.primero = null;
    }

    public void insertarALInicio(Boleto nuevoBoleto) 
    {
        NodoBoleto nuevoNodo = new NodoBoleto(nuevoBoleto);
        nuevoNodo.siguiente = primero;
        primero = nuevoNodo;
    }

    public void insertarALFinal(Boleto nuevoBoleto) 
    {
        NodoBoleto nuevoNodo = new NodoBoleto(nuevoBoleto);
        if(primero == null) {
            primero = nuevoNodo;
            return;
        }
        NodoBoleto actual = primero;
        while (actual.siguiente != null) 
        {
            actual = actual.siguiente;
        }
        actual.siguiente = nuevoNodo; 
    }

    public void eliminarBoleto(String idBuscado) 
    {
        if (primero == null) return; 

        if (primero.boleto.getIdBoleto().equals(idBuscado)) 
        {
            primero = primero.siguiente; 
            System.out.println("Boleto " + idBuscado + " eliminado.");
            return;
        }

        NodoBoleto actual = primero;
        while (actual.siguiente != null) {
            if (actual.siguiente.boleto.getIdBoleto().equals(idBuscado)) 
            {
                actual.siguiente = actual.siguiente.siguiente;
                System.out.println("Boleto " + idBuscado + " eliminado.");
                return;
            }
            actual = actual.siguiente; 
        }
        System.out.println("No se encontró el boleto " + idBuscado);
    }
    
    //Buscar boleto por asiento"
    public Boleto obtenerBoletoPorAsiento(String asientoBuscado) 
    {
        NodoBoleto actual = primero;
        while(actual != null) 
        {
           if(actual.boleto.getNumAsiento().equals(asientoBuscado)) 
           {
               return actual.boleto; 
           }
           actual = actual.siguiente;
        }
        return null; 
    }
    
    public java.util.List<Boleto> obtenerTodos() 
    {
        java.util.List<Boleto> lista = new java.util.ArrayList<>();
        NodoBoleto actual = primero;
        while(actual != null) {
            lista.add(actual.boleto);
            actual = actual.siguiente;
        }
        return lista;
    }
}