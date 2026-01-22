package org.example.premierleague.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class EquipoDTO {

    private final IntegerProperty idEquipo = new SimpleIntegerProperty(this, "idEquipo", 0);
    private final StringProperty nombre = new SimpleStringProperty(this, "nombre", "");
    private final StringProperty ciudad = new SimpleStringProperty(this, "ciudad", "");
    private final StringProperty estadio = new SimpleStringProperty(this, "estadio", "");
    private final IntegerProperty anioFundacion = new SimpleIntegerProperty(this, "anioFundacion", 0);
    
    // Estadísticas
    private final IntegerProperty partidosJugados = new SimpleIntegerProperty(this, "partidosJugados", 0);
    private final IntegerProperty partidosGanados = new SimpleIntegerProperty(this, "partidosGanados", 0);
    private final IntegerProperty partidosEmpatados = new SimpleIntegerProperty(this, "partidosEmpatados", 0);
    private final IntegerProperty partidosPerdidos = new SimpleIntegerProperty(this, "partidosPerdidos", 0);
    private final IntegerProperty puntos = new SimpleIntegerProperty(this, "puntos", 0);
    private final IntegerProperty golesAFavor = new SimpleIntegerProperty(this, "golesAFavor", 0);
    private final IntegerProperty golesEnContra = new SimpleIntegerProperty(this, "golesEnContra", 0);
    private final IntegerProperty diferenciaGoles = new SimpleIntegerProperty(this, "diferenciaGoles", 0);

    public EquipoDTO() {
    }

    public EquipoDTO(int idEquipo,
                     String nombre,
                     String ciudad,
                     String estadio,
                     int anioFundacion) {
        setIdEquipo(idEquipo);
        setNombre(nombre);
        setCiudad(ciudad);
        setEstadio(estadio);
        setAnioFundacion(anioFundacion);
    }

    /* ==========================
       ID EQUIPO
       ========================== */

    public int getIdEquipo() {
        return idEquipo.get();
    }

    public void setIdEquipo(int idEquipo) {
        this.idEquipo.set(idEquipo);
    }

    public IntegerProperty idEquipoProperty() {
        return idEquipo;
    }

    /* ==========================
       NOMBRE
       ========================== */

    public String getNombre() {
        return nombre.get();
    }

    public void setNombre(String nombre) {
        this.nombre.set(nombre);
    }

    public StringProperty nombreProperty() {
        return nombre;
    }

    /* ==========================
       CIUDAD
       ========================== */

    public String getCiudad() {
        return ciudad.get();
    }

    public void setCiudad(String ciudad) {
        this.ciudad.set(ciudad);
    }

    public StringProperty ciudadProperty() {
        return ciudad;
    }

    /* ==========================
       ESTADIO
       ========================== */

    public String getEstadio() {
        return estadio.get();
    }

    public void setEstadio(String estadio) {
        this.estadio.set(estadio);
    }

    public StringProperty estadioProperty() {
        return estadio;
    }

    /* ==========================
       AÑO DE FUNDACIÓN
       ========================== */

    public int getAnioFundacion() {
        return anioFundacion.get();
    }

    public void setAnioFundacion(int anioFundacion) {
        this.anioFundacion.set(anioFundacion);
    }

    public IntegerProperty anioFundacionProperty() {
        return anioFundacion;
    }

    /* ==========================
       ESTADÍSTICAS
       ========================== */

    public int getPartidosJugados() {
        return partidosJugados.get();
    }

    public void setPartidosJugados(int partidosJugados) {
        this.partidosJugados.set(partidosJugados);
    }

    public IntegerProperty partidosJugadosProperty() {
        return partidosJugados;
    }

    public int getPuntos() {
        return puntos.get();
    }

    public void setPuntos(int puntos) {
        this.puntos.set(puntos);
    }

    public IntegerProperty puntosProperty() {
        return puntos;
    }

    public int getGolesAFavor() {
        return golesAFavor.get();
    }

    public void setGolesAFavor(int golesAFavor) {
        this.golesAFavor.set(golesAFavor);
        actualizarDiferenciaGoles();
    }

    public IntegerProperty golesAFavorProperty() {
        return golesAFavor;
    }

    public int getGolesEnContra() {
        return golesEnContra.get();
    }

    public void setGolesEnContra(int golesEnContra) {
        this.golesEnContra.set(golesEnContra);
        actualizarDiferenciaGoles();
    }

    public IntegerProperty golesEnContraProperty() {
        return golesEnContra;
    }

    public int getDiferenciaGoles() {
        return diferenciaGoles.get();
    }

    public void setDiferenciaGoles(int diferenciaGoles) {
        this.diferenciaGoles.set(diferenciaGoles);
    }

    public IntegerProperty diferenciaGolesProperty() {
        return diferenciaGoles;
    }

    public int getPartidosGanados() {
        return partidosGanados.get();
    }

    public void setPartidosGanados(int partidosGanados) {
        this.partidosGanados.set(partidosGanados);
    }

    public IntegerProperty partidosGanadosProperty() {
        return partidosGanados;
    }

    public int getPartidosEmpatados() {
        return partidosEmpatados.get();
    }

    public void setPartidosEmpatados(int partidosEmpatados) {
        this.partidosEmpatados.set(partidosEmpatados);
    }

    public IntegerProperty partidosEmpatadosProperty() {
        return partidosEmpatados;
    }

    public int getPartidosPerdidos() {
        return partidosPerdidos.get();
    }

    public void setPartidosPerdidos(int partidosPerdidos) {
        this.partidosPerdidos.set(partidosPerdidos);
    }

    public IntegerProperty partidosPerdidosProperty() {
        return partidosPerdidos;
    }

    private void actualizarDiferenciaGoles() {
        diferenciaGoles.set(golesAFavor.get() - golesEnContra.get());
    }

    @Override
    public String toString() {
        return nombre.get() + " (" + ciudad.get() + ")";
    }
}
