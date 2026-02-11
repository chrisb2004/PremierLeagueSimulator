package org.example.premierleague.datos;

import org.example.premierleague.dto.EquipoDTO;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class EquipoDatos {
    private static final String SQL_INSERT =
            "INSERT INTO equipos (nombre, ciudad, estadio, anio_fundacion) " +
                    "VALUES (?, ?, ?, ?)";

    private static final String SQL_INSERT_CON_ID =
            "INSERT INTO equipos (id_equipo, nombre, ciudad, estadio, anio_fundacion) " +
                    "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE equipos SET nombre = ?, ciudad = ?, estadio = ?, anio_fundacion = ? WHERE id_equipo = ?";

    private static final String SQL_DELETE =
            "DELETE FROM equipos WHERE id_equipo = ?";

    private static final String SQL_SOFT_DELETE =
            "UPDATE equipos SET activo = 0 WHERE id_equipo = ?";

    private static final String SQL_REACTIVAR =
            "UPDATE equipos SET activo = 1, ciudad = ?, estadio = ?, anio_fundacion = ? WHERE nombre = ? AND activo = 0";

    private static final String SQL_ID_POR_NOMBRE =
            "SELECT id_equipo FROM equipos WHERE nombre = ? LIMIT 1";

    private static final String SQL_SELECT_ALL_ACTIVOS =
            "SELECT id_equipo, nombre, ciudad, estadio, anio_fundacion " +
                    "FROM equipos WHERE activo = 1 ORDER BY nombre ASC";

    private static final String SQL_SELECT_BY_ID =
            "SELECT id_equipo, nombre, ciudad, estadio, anio_fundacion " +
                    "FROM equipos WHERE id_equipo = ?";

    private static final String SQL_EQUIPO_TIENE_PARTIDOS_JUGADOS_EN_TEMPORADA =
            "SELECT 1 FROM partidos p JOIN jornadas j ON p.id_jornada = j.id_jornada " +
                    "WHERE j.id_temporada = ? AND (p.id_equipo_casa = ? OR p.id_equipo_visita = ?) " +
                    "AND p.goles_casa IS NOT NULL AND p.goles_visita IS NOT NULL LIMIT 1";

    private static final String SQL_HAY_PARTIDOS_JUGADOS_EN_TEMPORADA =
            "SELECT 1 FROM partidos p JOIN jornadas j ON p.id_jornada = j.id_jornada " +
                    "WHERE j.id_temporada = ? AND p.goles_casa IS NOT NULL AND p.goles_visita IS NOT NULL LIMIT 1";

    private static final String SQL_DELETE_PARTIDOS_DE_EQUIPO =
            "DELETE FROM partidos WHERE id_equipo_casa = ? OR id_equipo_visita = ?";

    /** Carga todos los equipos activos (para EquipoLogica.cargarEquipos). */
    public List<EquipoDTO> cargar() {
        return listarActivos();
    }

    /**
     * Sincroniza la lista con la BD: inserta nuevos, actualiza existentes y elimina los que ya no están en la lista.
     */
    public void guardar(List<EquipoDTO> equipos) {
        if (equipos == null) return;
        try (Connection con = ConnectionFactory.getConnection()) {
            List<Integer> idsEnLista = new ArrayList<>();
            for (EquipoDTO e : equipos) {
                if (obtenerPorId(e.getIdEquipo()) != null) {
                    actualizar(con, e);
                } else {
                    insertarConId(con, e);
                }
                idsEnLista.add(e.getIdEquipo());
            }
            eliminarOtros(con, idsEnLista);
        } catch (SQLException e) {
            throw new RuntimeException("Error guardando equipos: " + e.getMessage(), e);
        }
    }

    private void insertarConId(Connection con, EquipoDTO equipo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERT_CON_ID)) {
            ps.setInt(1, equipo.getIdEquipo());
            ps.setString(2, equipo.getNombre());
            ps.setString(3, equipo.getCiudad());
            ps.setString(4, equipo.getEstadio());
            ps.setInt(5, equipo.getAnioFundacion());
            ps.executeUpdate();
        }
    }

    private void actualizar(Connection con, EquipoDTO equipo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, equipo.getNombre());
            ps.setString(2, equipo.getCiudad());
            ps.setString(3, equipo.getEstadio());
            ps.setInt(4, equipo.getAnioFundacion());
            ps.setInt(5, equipo.getIdEquipo());
            ps.executeUpdate();
        }
    }

    private void eliminarOtros(Connection con, List<Integer> idsMantener) throws SQLException {
        if (idsMantener.isEmpty()) return;
        List<Integer> existentes = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT id_equipo FROM equipos")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) existentes.add(rs.getInt(1));
            }
        }
        for (Integer id : existentes) {
            if (idsMantener.contains(id)) continue;
            try {
                eliminarPartidosDeEquipo(con, id);
            } catch (SQLException ignored) { }
            try (PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }

    /** Verifica si hay partidos jugados en la temporada indicada. */
    public boolean hayPartidosJugadosEnTemporada(int idTemporada) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_HAY_PARTIDOS_JUGADOS_EN_TEMPORADA)) {
            ps.setInt(1, idTemporada);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return true;
        }
    }

    /** Verifica si un equipo ha jugado algún partido en la temporada indicada. */
    public boolean equipoTienePartidosJugadosEnTemporada(int idEquipo, int idTemporada) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_EQUIPO_TIENE_PARTIDOS_JUGADOS_EN_TEMPORADA)) {
            ps.setInt(1, idTemporada);
            ps.setInt(2, idEquipo);
            ps.setInt(3, idEquipo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return true;
        }
    }

    private void eliminarPartidosDeEquipo(Connection con, int idEquipo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DELETE_PARTIDOS_DE_EQUIPO)) {
            ps.setInt(1, idEquipo);
            ps.setInt(2, idEquipo);
            ps.executeUpdate();
        }
    }

    // CREATE (insert sin id; el id lo genera la BD). Si existe inactivo con mismo nombre, lo reactiva.
    public int insertar(EquipoDTO equipo) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, equipo.getNombre());
            ps.setString(2, equipo.getCiudad());
            ps.setString(3, equipo.getEstadio());
            ps.setInt(4, equipo.getAnioFundacion());

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return -1;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                try (Connection con = ConnectionFactory.getConnection();
                     PreparedStatement ps = con.prepareStatement(SQL_REACTIVAR)) {
                    ps.setString(1, equipo.getCiudad());
                    ps.setString(2, equipo.getEstadio());
                    ps.setInt(3, equipo.getAnioFundacion());
                    ps.setString(4, equipo.getNombre());
                    int updated = ps.executeUpdate();
                    if (updated > 0) {
                        try (PreparedStatement psId = con.prepareStatement(SQL_ID_POR_NOMBRE)) {
                            psId.setString(1, equipo.getNombre());
                            try (ResultSet rs = psId.executeQuery()) {
                                if (rs.next()) return rs.getInt("id_equipo");
                            }
                        }
                    }
                } catch (SQLException ex) {
                    throw new RuntimeException("Error insertando equipo: " + e.getMessage(), e);
                }
            }
            throw new RuntimeException("Error insertando equipo: " + e.getMessage(), e);
        }
    }

    // READ - listar activos
    public List<EquipoDTO> listarActivos() {
        List<EquipoDTO> lista = new ArrayList<>();
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_ALL_ACTIVOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(convertirADTO(rs));
            }
            return lista;

        } catch (SQLException e) {
            throw new RuntimeException("Error listando equipos: " + e.getMessage(), e);
        }
    }

    /** Actualiza un equipo existente. Retorna true si se actualizo al menos una fila. */
    public boolean actualizar(EquipoDTO equipo) {
        try (Connection con = ConnectionFactory.getConnection()) {
            actualizar(con, equipo);
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Error actualizando equipo: " + e.getMessage(), e);
        }
    }

    /** Borrado logico (activo=0). Retorna true si se desactivo. */
    public boolean desactivar(int id) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SOFT_DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error desactivando equipo: " + e.getMessage(), e);
        }
    }

    // READ - por id
    public EquipoDTO obtenerPorId(int id) {
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_BY_ID)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return convertirADTO(rs);
                return null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error obteniendo equipo por id: " + e.getMessage(), e);
        }
    }

    // Mapeo ResultSet -> DTO
    private EquipoDTO convertirADTO(ResultSet rs) throws SQLException {
        EquipoDTO e = new EquipoDTO();
        e.setIdEquipo(rs.getInt("id_equipo"));
        e.setNombre(rs.getString("nombre"));
        e.setCiudad(rs.getString("ciudad"));
        e.setEstadio(rs.getString("estadio"));

        // YEAR puede venir como int o como Date según driver/config, esto es lo más estable:
        e.setAnioFundacion(rs.getInt("anio_fundacion"));

        return e;
    }
}