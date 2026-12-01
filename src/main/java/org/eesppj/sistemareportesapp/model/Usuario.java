package org.eesppj.sistemareportesapp.model;

public class Usuario {
    private int id;
    private String usuario;
    private String passwordHash;

    public Usuario() {}

    public Usuario(int id, String usuario, String passwordHash) {
        this.id = id;
        this.usuario = usuario;
        this.passwordHash = passwordHash;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}