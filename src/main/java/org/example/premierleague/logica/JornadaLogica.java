package org.example.premierleague.logica;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;

import java.util.ArrayList;
import java.util.List;

public class JornadaLogica {

    /**
     * Genera todas las jornadas (38) para un torneo de 20 equipos.
     * Cada equipo juega contra todos los demás dos veces (una vez en casa, una vez de visita).
     * 
     * @param equipos Lista de equipos (debe tener exactamente 20 equipos)
     * @return Lista de jornadas, cada jornada contiene 10 partidos
     */
    public List<List<PartidoDTO>> generarJornadas(List<EquipoDTO> equipos) {
        if (equipos == null || equipos.size() != 20) {
            throw new IllegalArgumentException("Se requieren exactamente 20 equipos para generar las jornadas");
        }

        List<List<PartidoDTO>> todasLasJornadas = new ArrayList<>();
        
        // Primera vuelta: jornadas 1-19
        // Cada equipo juega contra todos los demás una vez
        List<List<PartidoDTO>> primeraVuelta = generarPrimeraVuelta(equipos);
        todasLasJornadas.addAll(primeraVuelta);
        
        // Segunda vuelta: jornadas 20-38
        // Se invierten los partidos de la primera vuelta (casa/visita)
        List<List<PartidoDTO>> segundaVuelta = generarSegundaVuelta(primeraVuelta);
        todasLasJornadas.addAll(segundaVuelta);
        
        return todasLasJornadas;
    }

    /**
     * Genera la primera vuelta (19 jornadas) usando algoritmo round-robin.
     * En la jornada 1: equipo[0] vs equipo[1], equipo[2] vs equipo[3], etc.
     */
    private List<List<PartidoDTO>> generarPrimeraVuelta(List<EquipoDTO> equipos) {
        List<List<PartidoDTO>> jornadas = new ArrayList<>();
        int numEquipos = equipos.size();
        
        // Crear una lista de índices para rotar (el primer equipo permanece fijo)
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < numEquipos; i++) {
            indices.add(i);
        }
        
        // Generar 19 jornadas
        for (int jornada = 0; jornada < numEquipos - 1; jornada++) {
            List<PartidoDTO> partidosJornada = new ArrayList<>();
            
            // Emparejar equipos: 0v1, 2v3, 4v5, etc. (pares consecutivos)
            for (int i = 0; i < numEquipos / 2; i++) {
                int indiceCasa = indices.get(i * 2);
                int indiceVisita = indices.get(i * 2 + 1);
                
                EquipoDTO equipoCasa = equipos.get(indiceCasa);
                EquipoDTO equipoVisita = equipos.get(indiceVisita);
                
                partidosJornada.add(new PartidoDTO(equipoCasa, equipoVisita));
            }
            
            jornadas.add(partidosJornada);
            
            // Rotar los equipos para la siguiente jornada
            // El primer equipo (índice 0) permanece fijo
            // Rotamos los demás: movemos el último al segundo lugar
            if (jornada < numEquipos - 2) {
                int ultimo = indices.remove(numEquipos - 1);
                indices.add(1, ultimo);
            }
        }
        
        return jornadas;
    }

    /**
     * Genera la segunda vuelta invirtiendo casa/visita de la primera vuelta.
     */
    private List<List<PartidoDTO>> generarSegundaVuelta(List<List<PartidoDTO>> primeraVuelta) {
        List<List<PartidoDTO>> segundaVuelta = new ArrayList<>();
        
        for (List<PartidoDTO> jornada : primeraVuelta) {
            List<PartidoDTO> jornadaInvertida = new ArrayList<>();
            
            for (PartidoDTO partido : jornada) {
                // Invertir casa/visita
                PartidoDTO partidoInvertido = new PartidoDTO(
                    partido.getEquipoVisita(),  // El que era visita ahora es casa
                    partido.getEquipoCasa()      // El que era casa ahora es visita
                );
                jornadaInvertida.add(partidoInvertido);
            }
            
            segundaVuelta.add(jornadaInvertida);
        }
        
        return segundaVuelta;
    }
}
