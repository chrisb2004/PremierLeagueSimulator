package org.example.premierleague.dto;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

public class PartidoDTO {

    private final ObjectProperty<EquipoDTO> equipoCasa = new SimpleObjectProperty<>(this, "equipoCasa");
    private final ObjectProperty<EquipoDTO> equipoVisita = new SimpleObjectProperty<>(this, "equipoVisita");
    private final IntegerProperty golesCasa = new SimpleIntegerProperty(this, "golesCasa", -1); // -1 means not played yet
    private final IntegerProperty golesVisita = new SimpleIntegerProperty(this, "golesVisita", -1);

    public PartidoDTO() {
    }

    public PartidoDTO(EquipoDTO equipoCasa, EquipoDTO equipoVisita) {
        setEquipoCasa(equipoCasa);
        setEquipoVisita(equipoVisita);
        setGolesCasa(-1);
        setGolesVisita(-1);
    }

    public EquipoDTO getEquipoCasa() {
        return equipoCasa.get();
    }

    public void setEquipoCasa(EquipoDTO equipoCasa) {
        this.equipoCasa.set(equipoCasa);
    }

    public ObjectProperty<EquipoDTO> equipoCasaProperty() {
        return equipoCasa;
    }

    public EquipoDTO getEquipoVisita() {
        return equipoVisita.get();
    }

    public void setEquipoVisita(EquipoDTO equipoVisita) {
        this.equipoVisita.set(equipoVisita);
    }

    public ObjectProperty<EquipoDTO> equipoVisitaProperty() {
        return equipoVisita;
    }

    public int getGolesCasa() {
        return golesCasa.get();
    }

    public void setGolesCasa(int golesCasa) {
        this.golesCasa.set(golesCasa);
    }

    public IntegerProperty golesCasaProperty() {
        return golesCasa;
    }

    public int getGolesVisita() {
        return golesVisita.get();
    }

    public void setGolesVisita(int golesVisita) {
        this.golesVisita.set(golesVisita);
    }

    public IntegerProperty golesVisitaProperty() {
        return golesVisita;
    }

    public boolean isJugado() {
        return golesCasa.get() >= 0 && golesVisita.get() >= 0;
    }
}
