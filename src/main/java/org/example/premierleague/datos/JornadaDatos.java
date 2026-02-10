package org.example.premierleague.datos;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;
import org.example.premierleague.logica.SelectedTemporada;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Capa de acceso a datos para jornadas y partidos usando MySQL.
 * Integra temporada activa, jornadas y partidos con resultados.
 */
public class JornadaDatos {

    private static final String SQL_TEMPORADA_ACTIVA =
            "SELECT id_temporada FROM temporadas WHERE activa = 1 LIMIT 1";

    private static final String SQL_JORNADAS_POR_TEMPORADA =
            "SELECT id_jornada, numero FROM jornadas WHERE id_temporada = ? ORDER BY numero";

    private static final String SQL_INSERT_PARTIDO =
            "INSERT INTO partidos (id_jornada, id_equipo_casa, id_equipo_visita, goles_casa, goles_visita, estado) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE_RESULTADO =
            "UPDATE partidos SET goles_casa = ?, goles_visita = ?, estado = ? " +
                    "WHERE id_jornada = ? AND id_equipo_casa = ? AND id_equipo_visita = ?";

    private static final String SQL_SELECT_PARTIDOS_POR_JORNADA =
            "SELECT id_equipo_casa, id_equipo_visita, goles_casa, goles_visita " +
                    "FROM partidos WHERE id_jornada = ?";

    public JornadaDatos() {
    }

    // Constructor con ruta mantenido por compatibilidad; se ignora y se usa MySQL.
    public JornadaDatos(String rutaRelativa) {
        // Usa MySQL. la ruta no se utiliza
    }


    /** Persiste resultados. idTemporada explícito para uso desde servidor. */
    public void guardarJornadas(int idTemporada, List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) return;
        try (Connection con = ConnectionFactory.getConnection()) {
            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);
            asegurarJornadasExisten(con, idTemporada, numeroToIdJornada, todasLasJornadas.size());
            for (int i = 0; i < todasLasJornadas.size(); i++) {
                int numero = i + 1;
                Integer idJornada = numeroToIdJornada.get(numero);
                if (idJornada == null) continue;
                for (PartidoDTO p : todasLasJornadas.get(i)) {
                    if (p.getEquipoCasa() == null || p.getEquipoVisita() == null) continue;
                    int idCasa = p.getEquipoCasa().getIdEquipo();
                    int idVisita = p.getEquipoVisita().getIdEquipo();
                    Integer golesCasa = p.getGolesCasa() >= 0 ? p.getGolesCasa() : null;
                    Integer golesVisita = p.getGolesVisita() >= 0 ? p.getGolesVisita() : null;
                    String estado = (golesCasa != null && golesVisita != null) ? "JUGADO" : "PENDIENTE";
                    actualizarOInsertarPartido(con, idJornada, idCasa, idVisita, golesCasa, golesVisita, estado);
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error guardando jornadas en BD: " + e.getMessage(), e);
        }
    }

    // Persiste el calendario en la BD si aún no existe (inserta partidos) y luego actualiza resultados.
    public void guardarJornadas(List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) return;
        try (Connection con = ConnectionFactory.getConnection()) {
            int idTemporada = getIdTemporadaParaUso(con);
            if (idTemporada <= 0) {
                throw new IllegalStateException("No hay temporada activa en la base de datos. Ejecute schema.sql e init_jornadas.sql.");
            }
            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);
            asegurarJornadasExisten(con, idTemporada, numeroToIdJornada, todasLasJornadas.size());

            for (int i = 0; i < todasLasJornadas.size(); i++) {
                int numero = i + 1;
                Integer idJornada = numeroToIdJornada.get(numero);
                if (idJornada == null) continue;

                List<PartidoDTO> partidos = todasLasJornadas.get(i);
                for (PartidoDTO p : partidos) {
                    if (p.getEquipoCasa() == null || p.getEquipoVisita() == null) continue;
                    int idCasa = p.getEquipoCasa().getIdEquipo();
                    int idVisita = p.getEquipoVisita().getIdEquipo();
                    Integer golesCasa = p.getGolesCasa() >= 0 ? p.getGolesCasa() : null;
                    Integer golesVisita = p.getGolesVisita() >= 0 ? p.getGolesVisita() : null;

                    String estado = (golesCasa != null && golesVisita != null) ? "JUGADO" : "PENDIENTE";
                    actualizarOInsertarPartido(con, idJornada, idCasa, idVisita, golesCasa, golesVisita, estado);
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error guardando jornadas en BD: " + e.getMessage(), e);
        }
    }

    /**
     * Carga desde la BD los resultados (goles) y los rellena en la estructura en memoria.
     */
    public void cargarResultadosJornadas(List<List<PartidoDTO>> todasLasJornadas,
                                        List<EquipoDTO> equipos) throws Exception {
        if (todasLasJornadas == null || equipos == null) return;
        Map<Integer, EquipoDTO> equiposPorId = new HashMap<>();
        for (EquipoDTO e : equipos) equiposPorId.put(e.getIdEquipo(), e);
        try (Connection con = ConnectionFactory.getConnection()) {
            int idTemporada = getIdTemporadaParaUso(con);
            if (idTemporada <= 0) return;

            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);

            for (int i = 0; i < todasLasJornadas.size(); i++) {
                int numero = i + 1;
                Integer idJornada = numeroToIdJornada.get(numero);
                if (idJornada == null) continue;

                List<PartidoDTO> partidosJornada = todasLasJornadas.get(i);
                List<int[]> resultados = cargarResultadosJornada(con, idJornada);

                for (int[] row : resultados) {
                    int idCasa = row[0], idVisita = row[1], golesCasa = row[2], golesVisita = row[3];
                    for (PartidoDTO p : partidosJornada) {
                        if (p.getEquipoCasa() != null && p.getEquipoVisita() != null
                                && p.getEquipoCasa().getIdEquipo() == idCasa
                                && p.getEquipoVisita().getIdEquipo() == idVisita) {
                            p.setGolesCasa(golesCasa);
                            p.setGolesVisita(golesVisita);
                            break;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error cargando resultados desde BD: " + e.getMessage(), e);
        }
    }

    /**
     * Carga desde la BD el calendario completo (38 jornadas con partidos y resultados) para una temporada.
     * Devuelve null si no hay jornadas/partidos para esa temporada (habrá que generar y persistir).
     */
    public List<List<PartidoDTO>> cargarCalendarioParaTemporada(int idTemporada, List<EquipoDTO> equipos) throws Exception {
        if (equipos == null || equipos.isEmpty()) return null;
        Map<Integer, EquipoDTO> porId = new HashMap<>();
        for (EquipoDTO e : equipos) porId.put(e.getIdEquipo(), e);

        try (Connection con = ConnectionFactory.getConnection()) {
            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);
            if (numeroToIdJornada.size() < 38) return null;

            List<List<PartidoDTO>> resultado = new ArrayList<>(38);
            for (int n = 1; n <= 38; n++) {
                Integer idJornada = numeroToIdJornada.get(n);
                if (idJornada == null) return null;
                List<int[]> rows = cargarResultadosJornada(con, idJornada);
                List<PartidoDTO> partidos = new ArrayList<>();
                for (int[] r : rows) {
                    EquipoDTO casa = porId.get(r[0]);
                    EquipoDTO visita = porId.get(r[1]);
                    if (casa == null || visita == null) continue;
                    PartidoDTO p = new PartidoDTO(casa, visita);
                    p.setGolesCasa(r[2] >= 0 ? r[2] : -1);
                    p.setGolesVisita(r[3] >= 0 ? r[3] : -1);
                    partidos.add(p);
                }
                if (partidos.isEmpty()) return null;
                resultado.add(partidos);
            }
            return resultado;
        } catch (SQLException e) {
            throw new Exception("Error cargando calendario: " + e.getMessage(), e);
        }
    }

    /** Asegura calendario con idTemporada explícito (uso servidor). */
    public void asegurarCalendarioPersistido(int idTemporada, List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) return;
        try (Connection con = ConnectionFactory.getConnection()) {
            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);
            asegurarJornadasExisten(con, idTemporada, numeroToIdJornada, todasLasJornadas.size());
            for (int i = 0; i < todasLasJornadas.size(); i++) {
                int numero = i + 1;
                Integer idJornada = numeroToIdJornada.get(numero);
                if (idJornada == null) continue;
                for (PartidoDTO p : todasLasJornadas.get(i)) {
                    if (p.getEquipoCasa() == null || p.getEquipoVisita() == null) continue;
                    insertarPartidoSiNoExiste(con, idJornada,
                            p.getEquipoCasa().getIdEquipo(),
                            p.getEquipoVisita().getIdEquipo());
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error asegurando calendario en BD: " + e.getMessage(), e);
        }
    }

    /**
     * Asegura que existan las filas de partidos en la BD para el calendario generado en memoria.
     * Llamar después de JornadaLogica.generarJornadas() para que los partidos queden registrados.
     */
    public void asegurarCalendarioPersistido(List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) return;
        try (Connection con = ConnectionFactory.getConnection()) {
            int idTemporada = getIdTemporadaParaUso(con);
            if (idTemporada <= 0) return;

            Map<Integer, Integer> numeroToIdJornada = cargarMapaJornadas(con, idTemporada);
            asegurarJornadasExisten(con, idTemporada, numeroToIdJornada, todasLasJornadas.size());

            for (int i = 0; i < todasLasJornadas.size(); i++) {
                int numero = i + 1;
                Integer idJornada = numeroToIdJornada.get(numero);
                if (idJornada == null) continue;

                for (PartidoDTO p : todasLasJornadas.get(i)) {
                    if (p.getEquipoCasa() == null || p.getEquipoVisita() == null) continue;
                    insertarPartidoSiNoExiste(con, idJornada,
                            p.getEquipoCasa().getIdEquipo(),
                            p.getEquipoVisita().getIdEquipo());
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error asegurando calendario en BD: " + e.getMessage(), e);
        }
    }

    /** Usa la temporada seleccionada en la UI si hay una; si no, la temporada activa en BD. */
    private int getIdTemporadaParaUso(Connection con) throws SQLException {
        int selected = SelectedTemporada.getId();
        if (selected > 0) return selected;
        try (PreparedStatement ps = con.prepareStatement(SQL_TEMPORADA_ACTIVA);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Map<Integer, Integer> cargarMapaJornadas(Connection con, int idTemporada) throws SQLException {
        Map<Integer, Integer> mapa = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_JORNADAS_POR_TEMPORADA)) {
            ps.setInt(1, idTemporada);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mapa.put(rs.getInt("numero"), rs.getInt("id_jornada"));
                }
            }
        }
        return mapa;
    }

    private void asegurarJornadasExisten(Connection con, int idTemporada,
                                         Map<Integer, Integer> numeroToIdJornada,
                                         int totalJornadas) throws SQLException {
        if (numeroToIdJornada.size() >= totalJornadas) return;
        String sql = "INSERT INTO jornadas (id_temporada, numero) VALUES (?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int n = 1; n <= totalJornadas; n++) {
                if (numeroToIdJornada.containsKey(n)) continue;
                ps.setInt(1, idTemporada);
                ps.setInt(2, n);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        numeroToIdJornada.put(n, rs.getInt(1));
                    }
                }
            }
        }
        if (numeroToIdJornada.size() < totalJornadas) {
            Map<Integer, Integer> recarga = cargarMapaJornadas(con, idTemporada);
            numeroToIdJornada.clear();
            numeroToIdJornada.putAll(recarga);
        }
    }

    private void insertarPartidoSiNoExiste(Connection con, int idJornada, int idCasa, int idVisita) throws SQLException {
        String sql = "INSERT IGNORE INTO partidos (id_jornada, id_equipo_casa, id_equipo_visita, estado) VALUES (?,?,?,'PENDIENTE')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idJornada);
            ps.setInt(2, idCasa);
            ps.setInt(3, idVisita);
            ps.executeUpdate();
        }
    }

    private void actualizarOInsertarPartido(Connection con, int idJornada, int idCasa, int idVisita,
                                            Integer golesCasa, Integer golesVisita, String estado) throws SQLException {
        try (PreparedStatement psUpdate = con.prepareStatement(SQL_UPDATE_RESULTADO)) {
            psUpdate.setObject(1, golesCasa);
            psUpdate.setObject(2, golesVisita);
            psUpdate.setString(3, estado);
            psUpdate.setInt(4, idJornada);
            psUpdate.setInt(5, idCasa);
            psUpdate.setInt(6, idVisita);
            int updated = psUpdate.executeUpdate();
            if (updated > 0) return;
        }
        try (PreparedStatement psInsert = con.prepareStatement(SQL_INSERT_PARTIDO)) {
            psInsert.setInt(1, idJornada);
            psInsert.setInt(2, idCasa);
            psInsert.setInt(3, idVisita);
            psInsert.setObject(4, golesCasa);
            psInsert.setObject(5, golesVisita);
            psInsert.setString(6, estado);
            psInsert.executeUpdate();
        }
    }

    private List<int[]> cargarResultadosJornada(Connection con, int idJornada) throws SQLException {
        List<int[]> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_SELECT_PARTIDOS_POR_JORNADA)) {
            ps.setInt(1, idJornada);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idCasa = rs.getInt("id_equipo_casa");
                    int idVisita = rs.getInt("id_equipo_visita");
                    int gC = rs.getInt("goles_casa");
                    boolean nullC = rs.wasNull();
                    int gV = rs.getInt("goles_visita");
                    boolean nullV = rs.wasNull();
                    rows.add(new int[]{
                            idCasa, idVisita,
                            nullC ? -1 : gC,
                            nullV ? -1 : gV
                    });
                }
            }
        }
        return rows;
    }
}
