package org.example.premierleague.logica;

import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.dto.EquipoDTO;

import java.util.List;

public class EquipoLogica {

    private final EquipoDatos datos;

    public EquipoLogica(EquipoDatos datos) {
        this.datos = datos;
    }

    public List<EquipoDTO> cargarEquipos() throws Exception {
        return datos.cargar();
    }

    public void guardarEquipos(List<EquipoDTO> equipos) throws Exception {
        datos.guardar(equipos);
    }

    public int obtenerSiguienteId(List<EquipoDTO> equipos) {
        int max = 0;
        for (EquipoDTO e : equipos) {
            if (e.getIdEquipo() > max) max = e.getIdEquipo();
        }
        return max + 1;
    }
}
