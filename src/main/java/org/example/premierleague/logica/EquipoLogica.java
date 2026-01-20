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

    /**
     * Verifica si existe un equipo con el mismo nombre (case-insensitive)
     * @param equipos Lista de equipos donde buscar
     * @param nombre Nombre a verificar
     * @param equipoExcluir Equipo a excluir de la búsqueda (puede ser null)
     * @return true si existe un duplicado, false en caso contrario
     */
    public boolean existeEquipoConNombre(List<EquipoDTO> equipos, String nombre, EquipoDTO equipoExcluir) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return false;
        }
        
        String nombreNormalizado = nombre.trim().toLowerCase();
        
        for (EquipoDTO equipo : equipos) {
            // Excluir el equipo actual si se está editando
            if (equipoExcluir != null && equipo.getIdEquipo() == equipoExcluir.getIdEquipo()) {
                continue;
            }
            
            if (equipo.getNombre() != null && 
                equipo.getNombre().trim().toLowerCase().equals(nombreNormalizado)) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * Verifica si existe un equipo con el mismo estadio
     * @param equipos Lista de equipos donde buscar
     * @param estadio Nombre del estadio a verificar
     * @param equipoExcluir Equipo a excluir de la búsqueda (puede ser null)
     * @return true si existe un duplicado, false en caso contrario
     */
    public boolean existeEquipoConEstadio(List<EquipoDTO> equipos, String estadio, EquipoDTO equipoExcluir) {
        if (estadio == null || estadio.trim().isEmpty()) {
            return false;
        }
        
        String estadioNormalizado = estadio.trim();
        
        for (EquipoDTO equipo : equipos) {
            // Excluir el equipo actual si se está editando
            if (equipoExcluir != null && equipo.getIdEquipo() == equipoExcluir.getIdEquipo()) {
                continue;
            }
            
            if (equipo.getEstadio() != null && 
                equipo.getEstadio().trim().equals(estadioNormalizado)) {
                return true;
            }
        }
        
        return false;
    }
}
