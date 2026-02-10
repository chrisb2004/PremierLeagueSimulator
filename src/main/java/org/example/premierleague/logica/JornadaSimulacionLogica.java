package org.example.premierleague.logica;

import org.example.premierleague.client.ClientConfig;
import org.example.premierleague.client.JornadaServiceClient;
import org.example.premierleague.datos.JornadaDatos;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class JornadaSimulacionLogica {

    private static JornadaSimulacionLogica instancia;
    private final EstadisticasManager estadisticasManager;
    private final Set<Integer> jornadasSimuladas = new HashSet<>();
    private static boolean useSocket = true;

    private JornadaSimulacionLogica(EstadisticasManager estadisticasManager) {
        this.estadisticasManager = estadisticasManager;
    }

    public static void setUseSocket(boolean use) { useSocket = use; }

    public static JornadaSimulacionLogica getInstancia() {
        if (instancia == null) {
            instancia = new JornadaSimulacionLogica(EstadisticasManager.getInstancia());
        }
        return instancia;
    }

    private boolean resultadosCargados = false;

    public void cargarResultadosGuardados(List<List<PartidoDTO>> todasLasJornadas,
                                         List<EquipoDTO> equipos) throws Exception {
        if (resultadosCargados) return;
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) return;
        if (useSocket) {
            try (var c = new JornadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                c.cargarResultadosJornadas(todasLasJornadas, equipos, idTemporada);
            }
        } else {
            new JornadaDatos().cargarResultadosJornadas(todasLasJornadas, equipos);
        }
        
        // Marcar jornadas como simuladas si tienen partidos jugados
        for (int i = 0; i < todasLasJornadas.size(); i++) {
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(i);
            boolean tienePartidosJugados = partidosJornada.stream().anyMatch(PartidoDTO::isJugado);
            if (tienePartidosJugados) {
                jornadasSimuladas.add(i + 1);
                // Procesar partidos para actualizar estadísticas
                for (PartidoDTO partido : partidosJornada) {
                    if (partido.isJugado()) {
                        estadisticasManager.procesarPartido(partido);
                    }
                }
            }
        }
        
        resultadosCargados = true;
    }

    public int encontrarPrimeraJornadaNoSimulada(int totalJornadas) {
        for (int i = 1; i <= totalJornadas; i++) {
            if (!jornadasSimuladas.contains(i)) {
                return i;
            }
        }
        return -1;
    }

    public String validarRangoSimulacion(List<List<PartidoDTO>> todasLasJornadas, 
                                         int jornadaInicio, int jornadaFin) {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            return "No hay jornadas disponibles para simular.";
        }

        if (jornadaInicio < 1 || jornadaInicio > todasLasJornadas.size()) {
            return "La jornada de inicio no es válida.";
        }

        if (jornadaFin < jornadaInicio) {
            return "La jornada objetivo debe ser mayor o igual a la jornada de inicio.";
        }

        if (jornadaFin > todasLasJornadas.size()) {
            return "La jornada objetivo no puede ser mayor a " + todasLasJornadas.size() + ".";
        }

        // Verificar que ninguna jornada en el rango ya esté simulada
        for (int numJornada = jornadaInicio; numJornada <= jornadaFin; numJornada++) {
            if (jornadasSimuladas.contains(numJornada)) {
                return "La jornada " + numJornada + " ya ha sido simulada. No se puede resimular.";
            }

            // Verificar también si tiene partidos jugados
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(numJornada - 1);
            boolean tienePartidosJugados = partidosJornada.stream().anyMatch(PartidoDTO::isJugado);
            if (tienePartidosJugados) {
                jornadasSimuladas.add(numJornada);
                return "La jornada " + numJornada + " ya ha sido simulada. No se puede resimular.";
            }
        }

        return null; // Validación exitosa
    }

    /** Asegura que el calendario generado en memoria esté persistido en la BD. */
    public void asegurarCalendarioPersistido(List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        int idTemporada = SelectedTemporada.getId();
        if (idTemporada <= 0) return;
        if (useSocket) {
            try (var c = new JornadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                c.asegurarCalendarioPersistido(idTemporada, todasLasJornadas);
            }
        } else {
            new JornadaDatos().asegurarCalendarioPersistido(todasLasJornadas);
        }
    }

    public int simularJornadas(List<List<PartidoDTO>> todasLasJornadas, 
                               int jornadaInicio, int jornadaFin) throws Exception {
        Random random = new Random();
        int jornadasSimuladasCount = 0;

        for (int numJornada = jornadaInicio; numJornada <= jornadaFin; numJornada++) {
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(numJornada - 1);

            for (PartidoDTO partido : partidosJornada) {
                if (!partido.isJugado()) {
                    int golesCasa = random.nextInt(11);
                    int golesVisita = random.nextInt(11);

                    partido.setGolesCasa(golesCasa);
                    partido.setGolesVisita(golesVisita);

                    estadisticasManager.procesarPartido(partido);
                }
            }

            jornadasSimuladas.add(numJornada);
            jornadasSimuladasCount++;
        }
        int idTemporada = SelectedTemporada.getId();
        // #region agent log
        try (java.io.FileWriter fw = new java.io.FileWriter("/Users/chrisb04/Documents/Progra #3/PremierLeagueFinal/.cursor/debug.log", true)) {
            fw.write("{\"hypothesisId\":\"H2\",\"location\":\"JornadaSimulacionLogica:simularJornadas\",\"message\":\"idTemporada antes guardar\",\"data\":{\"idTemporada\":" + idTemporada + "}}\n");
        } catch (Exception _) {}
        // #endregion
        if (idTemporada <= 0) throw new IllegalStateException("No hay temporada seleccionada");
        if (useSocket) {
            try (var c = new JornadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                c.guardarJornadas(idTemporada, todasLasJornadas);
            }
        } else {
            new JornadaDatos().guardarJornadas(todasLasJornadas);
        }
        return jornadasSimuladasCount;
    }

    public boolean esJornadaSimulada(int numeroJornada) {
        return jornadasSimuladas.contains(numeroJornada);
    }

    /** Limpia el estado para empezar una nueva temporada. */
    public void reiniciarParaNuevaTemporada() {
        jornadasSimuladas.clear();
        resultadosCargados = false;
    }

    public int obtenerSiguienteJornadaObjetivo(int jornadaFin, int totalJornadas) {
        int siguienteJornadaNoSimulada = jornadaFin + 1;
        while (siguienteJornadaNoSimulada <= totalJornadas && 
               jornadasSimuladas.contains(siguienteJornadaNoSimulada)) {
            siguienteJornadaNoSimulada++;
        }
        
        if (siguienteJornadaNoSimulada <= totalJornadas) {
            return siguienteJornadaNoSimulada;
        } else {
            return totalJornadas;
        }
    }
}
