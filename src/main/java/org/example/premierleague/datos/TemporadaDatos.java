package org.example.premierleague.datos;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.TemporadaDTO;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TemporadaDatos {

    private static final String SQL_LISTAR_TEMPORADAS =
            "SELECT id_temporada, nombre FROM temporadas ORDER BY anio_inicio DESC";

    private static final String SQL_ANIO_TEMPORADA =
            "SELECT anio_inicio, anio_fin FROM temporadas WHERE id_temporada = ?";

    private static final String SQL_INSERT_TEMPORADA =
            "INSERT INTO temporadas (nombre, anio_inicio, anio_fin, activa) VALUES (?, ?, ?, 1)";

    private static final String SQL_INSERT_JORNADA =
            "INSERT INTO jornadas (id_temporada, numero) VALUES (?, ?)";

    private static final String SQL_PARTIDOS_JUGADOS_POR_TEMPORADA =
            "SELECT p.id_equipo_casa, p.id_equipo_visita, p.goles_casa, p.goles_visita " +
                    "FROM partidos p " +
                    "JOIN jornadas j ON p.id_jornada = j.id_jornada " +
                    "WHERE j.id_temporada = ? AND p.goles_casa IS NOT NULL AND p.goles_visita IS NOT NULL";

    public List<TemporadaDTO> listarTemporadas() {
        List<TemporadaDTO> lista = new ArrayList<>();
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR_TEMPORADAS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new TemporadaDTO(rs.getInt("id_temporada"), rs.getString("nombre")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando temporadas: " + e.getMessage(), e);
        }
        return lista;
    }

    /**
     * Calcula la tabla de posiciones para una temporada a partir de los partidos jugados en la BD.
     */
    public List<EquipoDTO> obtenerTablaPosiciones(int idTemporada, List<EquipoDTO> equiposBase) {
        if (equiposBase == null || equiposBase.isEmpty()) return new ArrayList<>();

        Map<Integer, EquipoDTO> stats = new HashMap<>();
        for (EquipoDTO e : equiposBase) {
            EquipoDTO conStats = new EquipoDTO(e.getIdEquipo(), e.getNombre(), e.getCiudad(), e.getEstadio(), e.getAnioFundacion());
            conStats.setPartidosJugados(0);
            conStats.setPartidosGanados(0);
            conStats.setPartidosEmpatados(0);
            conStats.setPartidosPerdidos(0);
            conStats.setPuntos(0);
            conStats.setGolesAFavor(0);
            conStats.setGolesEnContra(0);
            conStats.setDiferenciaGoles(0);
            stats.put(e.getIdEquipo(), conStats);
        }

        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_PARTIDOS_JUGADOS_POR_TEMPORADA)) {
            ps.setInt(1, idTemporada);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idCasa = rs.getInt("id_equipo_casa");
                    int idVisita = rs.getInt("id_equipo_visita");
                    int gC = rs.getInt("goles_casa");
                    int gV = rs.getInt("goles_visita");

                    EquipoDTO casa = stats.get(idCasa);
                    EquipoDTO visita = stats.get(idVisita);
                    if (casa == null || visita == null) continue;

                    casa.setGolesAFavor(casa.getGolesAFavor() + gC);
                    casa.setGolesEnContra(casa.getGolesEnContra() + gV);
                    visita.setGolesAFavor(visita.getGolesAFavor() + gV);
                    visita.setGolesEnContra(visita.getGolesEnContra() + gC);
                    casa.setPartidosJugados(casa.getPartidosJugados() + 1);
                    visita.setPartidosJugados(visita.getPartidosJugados() + 1);

                    if (gC > gV) {
                        casa.setPuntos(casa.getPuntos() + 3);
                        casa.setPartidosGanados(casa.getPartidosGanados() + 1);
                        visita.setPartidosPerdidos(visita.getPartidosPerdidos() + 1);
                    } else if (gV > gC) {
                        visita.setPuntos(visita.getPuntos() + 3);
                        visita.setPartidosGanados(visita.getPartidosGanados() + 1);
                        casa.setPartidosPerdidos(casa.getPartidosPerdidos() + 1);
                    } else {
                        casa.setPuntos(casa.getPuntos() + 1);
                        visita.setPuntos(visita.getPuntos() + 1);
                        casa.setPartidosEmpatados(casa.getPartidosEmpatados() + 1);
                        visita.setPartidosEmpatados(visita.getPartidosEmpatados() + 1);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo tabla de posiciones: " + e.getMessage(), e);
        }

        for (EquipoDTO e : stats.values()) {
            e.setDiferenciaGoles(e.getGolesAFavor() - e.getGolesEnContra());
        }

        List<EquipoDTO> resultado = new ArrayList<>(stats.values());
        resultado.sort(java.util.Comparator
                .comparingInt(EquipoDTO::getPuntos).reversed()
                .thenComparingInt(EquipoDTO::getDiferenciaGoles).reversed()
                .thenComparingInt(EquipoDTO::getGolesAFavor).reversed());
        return resultado;
    }

    /** Obtiene anio_inicio y anio_fin de una temporada. Devuelve null si no existe. */
    public int[] obtenerAniosTemporada(int idTemporada) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_ANIO_TEMPORADA)) {
            ps.setInt(1, idTemporada);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new int[]{rs.getInt("anio_inicio"), rs.getInt("anio_fin")};
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo temporada: " + e.getMessage(), e);
        }
        return null;
    }

    private static final String SQL_ID_POR_NOMBRE =
            "SELECT id_temporada FROM temporadas WHERE nombre = ? LIMIT 1";

    /** Crea una nueva temporada y devuelve su id. Si ya existe con ese nombre, devuelve el id existente. */
    public int crearNuevaTemporada(String nombre, int anioInicio, int anioFin) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT_TEMPORADA, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setInt(2, anioInicio);
            ps.setInt(3, anioFin);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                try (Connection con = ConnectionFactory.getConnection();
                     PreparedStatement ps = con.prepareStatement(SQL_ID_POR_NOMBRE)) {
                    ps.setString(1, nombre);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) return rs.getInt("id_temporada");
                    }
                } catch (SQLException ex) {
                    throw new RuntimeException("Error creando temporada: " + e.getMessage(), e);
                }
            } else {
                throw new RuntimeException("Error creando temporada: " + e.getMessage(), e);
            }
        }
        return 0;
    }

    private static final String SQL_INSERT_JORNADA_IGNORE =
            "INSERT IGNORE INTO jornadas (id_temporada, numero) VALUES (?, ?)";

    /** Crea las 38 jornadas para una temporada. No falla si ya existen. */
    public void crearJornadasParaTemporada(int idTemporada) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT_JORNADA_IGNORE)) {
            for (int n = 1; n <= 38; n++) {
                ps.setInt(1, idTemporada);
                ps.setInt(2, n);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error creando jornadas: " + e.getMessage(), e);
        }
    }
}
