package org.example.premierleague.logica;

import org.example.premierleague.dto.PartidoDTO;
import org.example.premierleague.datos.JornadaDatos;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Gestiona la lógica de simulación de jornadas.
 * Contiene las reglas de negocio para simular partidos y validar jornadas.
 * Singleton para mantener el estado compartido entre instancias del controlador.
 */
public class JornadaSimulacionLogica {

    private static JornadaSimulacionLogica instancia;
    private final EstadisticasManager estadisticasManager;
    private final JornadaDatos jornadaDatos;
    private final Set<Integer> jornadasSimuladas = new HashSet<>();

    private JornadaSimulacionLogica(EstadisticasManager estadisticasManager, JornadaDatos jornadaDatos) {
        this.estadisticasManager = estadisticasManager;
        this.jornadaDatos = jornadaDatos;
    }

    public static JornadaSimulacionLogica getInstancia() {
        if (instancia == null) {
            EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
            JornadaDatos jornadaDatos = new JornadaDatos("data/jornadas.xml");
            instancia = new JornadaSimulacionLogica(estadisticasManager, jornadaDatos);
        }
        return instancia;
    }

    private boolean resultadosCargados = false; // Flag para evitar cargar resultados múltiples veces

    /**
     * Carga los resultados guardados de jornadas y marca las jornadas como simuladas.
     * Solo carga los resultados una vez para evitar duplicar estadísticas.
     * @param todasLasJornadas Lista de todas las jornadas
     * @param equipos Lista de equipos
     * @throws Exception Si ocurre un error al cargar
     */
    public void cargarResultadosGuardados(List<List<PartidoDTO>> todasLasJornadas,
                                         List<org.example.premierleague.dto.EquipoDTO> equipos) throws Exception {
        // Evitar cargar resultados múltiples veces
        if (resultadosCargados) {
            return;
        }
        
        jornadaDatos.cargarResultadosJornadas(todasLasJornadas, equipos);
        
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

    /**
     * Encuentra la primera jornada no simulada.
     * @param totalJornadas Total de jornadas disponibles
     * @return Número de la primera jornada no simulada, o -1 si todas están simuladas
     */
    public int encontrarPrimeraJornadaNoSimulada(int totalJornadas) {
        for (int i = 1; i <= totalJornadas; i++) {
            if (!jornadasSimuladas.contains(i)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Valida si se puede simular un rango de jornadas.
     * @param todasLasJornadas Lista de todas las jornadas
     * @param jornadaInicio Primera jornada a simular
     * @param jornadaFin Última jornada a simular
     * @return Mensaje de error si la validación falla, null si es válido
     */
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

    /**
     * Simula un rango de jornadas.
     * @param todasLasJornadas Lista de todas las jornadas
     * @param jornadaInicio Primera jornada a simular
     * @param jornadaFin Última jornada a simular
     * @return Número de jornadas simuladas
     * @throws Exception Si ocurre un error al guardar
     */
    public int simularJornadas(List<List<PartidoDTO>> todasLasJornadas, 
                               int jornadaInicio, int jornadaFin) throws Exception {
        Random random = new Random();
        int jornadasSimuladasCount = 0;

        // Simular todas las jornadas desde la primera no simulada hasta la target
        for (int numJornada = jornadaInicio; numJornada <= jornadaFin; numJornada++) {
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(numJornada - 1);

            // Simular cada partido de la jornada
            for (PartidoDTO partido : partidosJornada) {
                if (!partido.isJugado()) {
                    // Generar goles aleatorios (0-10)
                    int golesCasa = random.nextInt(11);
                    int golesVisita = random.nextInt(11);

                    partido.setGolesCasa(golesCasa);
                    partido.setGolesVisita(golesVisita);

                    // Actualizar estadísticas
                    estadisticasManager.procesarPartido(partido);
                }
            }

            // Mark jornada as simulated
            jornadasSimuladas.add(numJornada);
            jornadasSimuladasCount++;
        }

        // Guardar resultados en XML
        jornadaDatos.guardarJornadas(todasLasJornadas);

        return jornadasSimuladasCount;
    }

    /**
     * Verifica si una jornada ha sido simulada.
     * @param numeroJornada Número de la jornada
     * @return true si la jornada ha sido simulada
     */
    public boolean esJornadaSimulada(int numeroJornada) {
        return jornadasSimuladas.contains(numeroJornada);
    }

    /**
     * Obtiene el siguiente número de jornada objetivo después de simular.
     * @param jornadaFin Última jornada simulada
     * @param totalJornadas Total de jornadas disponibles
     * @return Siguiente jornada objetivo, o la última jornada si todas están simuladas
     */
    public int obtenerSiguienteJornadaObjetivo(int jornadaFin, int totalJornadas) {
        int siguienteJornadaNoSimulada = jornadaFin + 1;
        while (siguienteJornadaNoSimulada <= totalJornadas && 
               jornadasSimuladas.contains(siguienteJornadaNoSimulada)) {
            siguienteJornadaNoSimulada++;
        }
        
        if (siguienteJornadaNoSimulada <= totalJornadas) {
            return siguienteJornadaNoSimulada;
        } else {
            // All jornadas have been simulated
            return totalJornadas;
        }
    }
}
