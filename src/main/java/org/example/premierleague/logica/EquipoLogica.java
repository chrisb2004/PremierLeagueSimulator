package org.example.premierleague.logica;

import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.dto.EquipoDTO;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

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

    /**
     * Genera un ID aleatorio de 3 dígitos (100-999) que no exista ya en la lista.
     * @throws IllegalStateException si no hay IDs disponibles
     */
    public int generarIdAleatorio3Digitos(List<EquipoDTO> equipos) {
        Set<Integer> usados = new HashSet<>();
        for (EquipoDTO e : equipos) {
            usados.add(e.getIdEquipo());
        }

        // En el peor caso hay 900 IDs posibles (100..999)
        if (usados.size() >= 900) {
            throw new IllegalStateException("No hay IDs disponibles (100-999) para asignar.");
        }

        int intentos = 0;
        while (intentos < 2000) {
            int id = ThreadLocalRandom.current().nextInt(100, 1000);
            if (!usados.contains(id)) {
                return id;
            }
            intentos++;
        }

        // Fallback determinístico si hubo demasiadas colisiones aleatorias
        for (int id = 100; id <= 999; id++) {
            if (!usados.contains(id)) {
                return id;
            }
        }

        throw new IllegalStateException("No se pudo generar un ID único (100-999).");
    }
}
