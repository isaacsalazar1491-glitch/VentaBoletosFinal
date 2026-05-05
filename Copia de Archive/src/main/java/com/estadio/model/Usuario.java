package com.estadio.model;

public class Usuario {

    public enum Rol { USUARIO, ADMIN }

    private final int    id;
    private final String username;
    private final String nombre;
    private final Rol    rol;

    public Usuario(int id, String username, String nombre, Rol rol) {
        this.id       = id;
        this.username = username;
        this.nombre   = nombre;
        this.rol      = rol;
    }

    public int    getId()       { return id; }
    public String getUsername() { return username; }
    public String getNombre()   { return nombre; }
    public Rol    getRol()      { return rol; }
    public boolean esAdmin()    { return rol == Rol.ADMIN; }
}