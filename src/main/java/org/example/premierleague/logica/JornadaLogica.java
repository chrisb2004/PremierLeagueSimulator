package org.example.premierleague.logica;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;

import java.util.ArrayList;
import java.util.List;

public class JornadaLogica {

    public List<List<PartidoDTO>> generarJornadas(List<EquipoDTO> equipos) {
        if (equipos == null || equipos.size() != 20) {
            throw new IllegalArgumentException("Se requieren exactamente 20 equipos para generar las jornadas");
        }

        List<List<PartidoDTO>> todasLasJornadas = new ArrayList<>();

        List<List<PartidoDTO>> primeraVuelta = generarPrimeraVuelta(equipos);
        todasLasJornadas.addAll(primeraVuelta);

        List<List<PartidoDTO>> segundaVuelta = generarSegundaVuelta(primeraVuelta);
        todasLasJornadas.addAll(segundaVuelta);
        
        return todasLasJornadas;
    }

    private List<List<PartidoDTO>> generarPrimeraVuelta(List<EquipoDTO> equipos) {
        List<List<PartidoDTO>> jornadas = new ArrayList<>();
        int numEquipos = equipos.size();

        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < numEquipos; i++) {
            indices.add(i);
        }

        for (int jornada = 0; jornada < numEquipos - 1; jornada++) {
            List<PartidoDTO> partidosJornada = new ArrayList<>();

            for (int i = 0; i < numEquipos / 2; i++) {
                int indiceCasa = indices.get(i * 2);
                int indiceVisita = indices.get(i * 2 + 1);
                
                EquipoDTO equipoCasa = equipos.get(indiceCasa);
                EquipoDTO equipoVisita = equipos.get(indiceVisita);
                
                partidosJornada.add(new PartidoDTO(equipoCasa, equipoVisita));
            }
            
            jornadas.add(partidosJornada);

            if (jornada < numEquipos - 2) {
                int ultimo = indices.remove(numEquipos - 1);
                indices.add(1, ultimo);
            }
        }
        
        return jornadas;
    }

    private List<List<PartidoDTO>> generarSegundaVuelta(List<List<PartidoDTO>> primeraVuelta) {
        List<List<PartidoDTO>> segundaVuelta = new ArrayList<>();
        
        for (List<PartidoDTO> jornada : primeraVuelta) {
            List<PartidoDTO> jornadaInvertida = new ArrayList<>();
            
            for (PartidoDTO partido : jornada) {
                PartidoDTO partidoInvertido = new PartidoDTO(
                    partido.getEquipoVisita(),
                    partido.getEquipoCasa()
                );
                jornadaInvertida.add(partidoInvertido);
            }
            
            segundaVuelta.add(jornadaInvertida);
        }
        
        return segundaVuelta;
    }
}
