package com.estadio.service;

import com.estadio.model.Evento;
import com.estadio.repository.UsuarioRepository;

import java.util.List;

/**
 * Catálogo de eventos.
 * Delega completamente a la DB a través de UsuarioRepository,
 * eliminando la caché hardcodeada que causaba inconsistencias
 * cuando el admin creaba, editaba o eliminaba eventos.
 */
public class GestorEventos 
{

    private final UsuarioRepository repo;

    public GestorEventos(UsuarioRepository repo) 
    {
        this.repo = repo;
    }

    public Evento getEvento(String id) 
    {
        Evento e = repo.getEventoPorId(id);
        if (e == null) throw new IllegalArgumentException("Evento no encontrado: " + id);
        return e;
    }

    public List<Evento> getTodos() 
    {
        return repo.getAllEventos();
    }

    public String getTodosComoJson() 
    {
        return repo.getEventosJson();
    }
}