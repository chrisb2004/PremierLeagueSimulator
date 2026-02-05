package org.example.premierleague.logica;

import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.datos.TemporadaDatos;
import org.example.premierleague.dto.EquipoDTO;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class EquipoLogica {

    private final EquipoDatos datos;

    /** Usa la capa de datos por defecto (MySQL). */
    public EquipoLogica() {
        this(new EquipoDatos());
    }

    public EquipoLogica(EquipoDatos datos) {
        this.datos = datos;
    }

    public List<EquipoDTO> cargarEquipos() throws Exception {
        return datos.cargar();
    }

    public void guardarEquipos(List<EquipoDTO> equipos) throws Exception {
        datos.guardar(equipos);
    }

    public boolean hayPartidosJugadosEnTemporadaActual() {
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) {
            var temporadas = new TemporadaDatos().listarTemporadas();
            if (temporadas.isEmpty()) return false;
            idTemporada = temporadas.get(0).getIdTemporada();
        }
        return datos.hayPartidosJugadosEnTemporada(idTemporada);
    }

    /** Verifica si el equipo ha jugado en la temporada actual (seleccionada). */
    public boolean equipoTienePartidosJugadosEnTemporadaActual(int idEquipo) {
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) {
            var temporadas = new TemporadaDatos().listarTemporadas();
            if (temporadas.isEmpty()) return false;
            idTemporada = temporadas.get(0).getIdTemporada();
        }
        return datos.equipoTienePartidosJugadosEnTemporada(idEquipo, idTemporada);
    }

    public int obtenerSiguienteId(List<EquipoDTO> equipos) {
        int max = 0;
        for (EquipoDTO e : equipos) {
            if (e.getIdEquipo() > max) max = e.getIdEquipo();
        }
        return max + 1;
    }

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
