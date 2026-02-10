package org.example.premierleague.logica;

import org.example.premierleague.client.ClientConfig;
import org.example.premierleague.client.EquipoServiceClientSocket;
import org.example.premierleague.client.TemporadaServiceClient;
import org.example.premierleague.dto.EquipoDTO;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class EquipoLogica {

    public List<EquipoDTO> cargarEquipos() throws Exception {
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            return service.listar();
        }
    }

    public int crearEquipo(EquipoDTO e, int idTemporada) throws Exception {
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            return service.crear(e, idTemporada);
        }
    }

    public void actualizarEquipo(EquipoDTO e) throws Exception {
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            service.actualizar(e);
        }
    }

    public void eliminarEquipo(int id, int idTemporada) throws Exception {
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            service.eliminar(id, idTemporada);
        }
    }

    public boolean hayPartidosJugadosEnTemporadaActual() throws Exception {
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) {
            try (var tc = new TemporadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                var temporadas = tc.listar();
                if (temporadas.isEmpty()) return false;
                idTemporada = temporadas.get(0).getIdTemporada();
            }
        }
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            return service.hayPartidosJugadosEnTemporada(idTemporada);
        }
    }

    /** Verifica si el equipo ha jugado en la temporada actual (seleccionada). */
    public boolean equipoTienePartidosJugadosEnTemporadaActual(int idEquipo) throws Exception {
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) {
            try (var tc = new TemporadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                var temporadas = tc.listar();
                if (temporadas.isEmpty()) return false;
                idTemporada = temporadas.get(0).getIdTemporada();
            }
        }
        try (var service = new EquipoServiceClientSocket(ClientConfig.getHost(), ClientConfig.getPort())) {
            return service.equipoTienePartidosEnTemporada(idEquipo, idTemporada);
        }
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
