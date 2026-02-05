package org.example.premierleague.dto;

public class TemporadaDTO {
    private int idTemporada;
    private String nombre;

    public TemporadaDTO() {
    }

    public TemporadaDTO(int idTemporada, String nombre) {
        this.idTemporada = idTemporada;
        this.nombre = nombre;
    }

    public int getIdTemporada() {
        return idTemporada;
    }

    public void setIdTemporada(int idTemporada) {
        this.idTemporada = idTemporada;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
