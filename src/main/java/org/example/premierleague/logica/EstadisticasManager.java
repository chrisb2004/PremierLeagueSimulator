package org.example.premierleague.logica;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestiona las estadísticas de los equipos.
 * Mantiene un mapa de equipos con sus estadísticas actualizadas.
 */
public class EstadisticasManager {

    private static EstadisticasManager instancia;
    private final Map<Integer, EquipoDTO> equiposConStats = new HashMap<>();

    private EstadisticasManager() {
    }

    public static EstadisticasManager getInstancia() {
        if (instancia == null) {
            instancia = new EstadisticasManager();
        }
        return instancia;
    }

    /**
     * Inicializa las estadísticas de los equipos (resetea todo a cero).
     */
    public void inicializarEstadisticas(List<EquipoDTO> equipos) {
        equiposConStats.clear();
        for (EquipoDTO equipo : equipos) {
            EquipoDTO equipoConStats = new EquipoDTO(
                equipo.getIdEquipo(),
                equipo.getNombre(),
                equipo.getCiudad(),
                equipo.getEstadio(),
                equipo.getAnioFundacion()
            );
            equipoConStats.setPartidosJugados(0);
            equipoConStats.setPuntos(0);
            equipoConStats.setGolesAFavor(0);
            equipoConStats.setGolesEnContra(0);
            equipoConStats.setDiferenciaGoles(0);
            equiposConStats.put(equipo.getIdEquipo(), equipoConStats);
        }
    }

    /**
     * Procesa un partido y actualiza las estadísticas de ambos equipos.
     */
    public void procesarPartido(PartidoDTO partido) {
        if (!partido.isJugado()) {
            return; // Solo procesar partidos que ya se jugaron
        }

        EquipoDTO equipoCasa = equiposConStats.get(partido.getEquipoCasa().getIdEquipo());
        EquipoDTO equipoVisita = equiposConStats.get(partido.getEquipoVisita().getIdEquipo());

        if (equipoCasa == null || equipoVisita == null) {
            return;
        }

        int golesCasa = partido.getGolesCasa();
        int golesVisita = partido.getGolesVisita();

        // Actualizar goles
        equipoCasa.setGolesAFavor(equipoCasa.getGolesAFavor() + golesCasa);
        equipoCasa.setGolesEnContra(equipoCasa.getGolesEnContra() + golesVisita);
        equipoVisita.setGolesAFavor(equipoVisita.getGolesAFavor() + golesVisita);
        equipoVisita.setGolesEnContra(equipoVisita.getGolesEnContra() + golesCasa);

        // Actualizar partidos jugados
        equipoCasa.setPartidosJugados(equipoCasa.getPartidosJugados() + 1);
        equipoVisita.setPartidosJugados(equipoVisita.getPartidosJugados() + 1);

        // Actualizar puntos según resultado
        if (golesCasa > golesVisita) {
            // Victoria del equipo de casa
            equipoCasa.setPuntos(equipoCasa.getPuntos() + 3);
        } else if (golesVisita > golesCasa) {
            // Victoria del equipo visitante
            equipoVisita.setPuntos(equipoVisita.getPuntos() + 3);
        } else {
            // Empate
            equipoCasa.setPuntos(equipoCasa.getPuntos() + 1);
            equipoVisita.setPuntos(equipoVisita.getPuntos() + 1);
        }
    }

    /**
     * Obtiene una copia de la lista de equipos con estadísticas actualizadas.
     */
    public List<EquipoDTO> obtenerEquiposConEstadisticas() {
        return new java.util.ArrayList<>(equiposConStats.values());
    }

    /**
     * Obtiene un equipo específico con sus estadísticas.
     */
    public EquipoDTO obtenerEquipoConEstadisticas(int idEquipo) {
        return equiposConStats.get(idEquipo);
    }

    /**
     * Resetea todas las estadísticas a cero.
     */
    public void resetearEstadisticas() {
        for (EquipoDTO equipo : equiposConStats.values()) {
            equipo.setPartidosJugados(0);
            equipo.setPuntos(0);
            equipo.setGolesAFavor(0);
            equipo.setGolesEnContra(0);
            equipo.setDiferenciaGoles(0);
        }
    }
}
