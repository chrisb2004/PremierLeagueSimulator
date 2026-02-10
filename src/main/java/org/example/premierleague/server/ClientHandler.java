package org.example.premierleague.server;

import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.datos.JornadaDatos;
import org.example.premierleague.datos.TemporadaDatos;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;
import org.example.premierleague.dto.TemporadaDTO;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final EquipoDatos equipoDao = new EquipoDatos();
    private final TemporadaDatos temporadaDao = new TemporadaDatos();
    private final JornadaDatos jornadaDao = new JornadaDatos();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {

            String req;
            while ((req = in.readLine()) != null) {
                String res = procesar(req);
                out.write(res);
                out.write("\n");
                out.flush();
            }

        } catch (Exception e) {
            System.err.println("Cliente desconectado/error: " + e.getMessage());
        }
    }

    private String procesar(String req) {
        if (req == null || req.isBlank()) return "ERR|Request vacio";
        try {
            String[] p = req.split("\\|", -1);
            String cmd = p[0].trim().toUpperCase();

            switch (cmd) {
                case "LIST": {
                    List<EquipoDTO> equipos = equipoDao.listarActivos();
                    return "OK|" + serializarLista(equipos);
                }
                case "GET": {
                    if (p.length < 2) return "ERR|Falta id";
                    int id = Integer.parseInt(p[1].trim());
                    EquipoDTO e = equipoDao.obtenerPorId(id);
                    if (e == null) return "ERR|Equipo no encontrado";
                    return "OK|" + serializarEquipo(e);
                }
                case "CREATE": {
                    if (p.length < 6) return "ERR|Formato: CREATE|nombre|ciudad|estadio|anio|idTemporada";
                    String nombre = p[1].trim();
                    String ciudad = p[2].trim();
                    String estadio = p[3].trim();
                    if (nombre.isEmpty()) return "ERR|Nombre vacio";
                    if (ciudad.isEmpty()) return "ERR|Ciudad vacia";
                    if (estadio.isEmpty()) return "ERR|Estadio vacio";
                    int anio = Integer.parseInt(p[4].trim());
                    if (anio < 1800 || anio > 2100) return "ERR|Anio invalido";
                    int idTemporada = Integer.parseInt(p[5].trim());
                    if (equipoDao.listarActivos().size() >= 20)
                        return "ERR|Maximo 20 equipos. No se pueden agregar mas.";
                    if (equipoDao.hayPartidosJugadosEnTemporada(idTemporada))
                        return "ERR|No se pueden agregar equipos porque ya hay partidos jugados en la temporada actual.";
                    EquipoDTO e = new EquipoDTO();
                    e.setNombre(nombre);
                    e.setCiudad(ciudad);
                    e.setEstadio(estadio);
                    e.setAnioFundacion(anio);
                    int id = equipoDao.insertar(e);
                    return (id > 0) ? "OK|ID=" + id : "ERR|No se pudo insertar";
                }
                case "UPDATE": {
                    if (p.length < 6) return "ERR|Formato: UPDATE|id|nombre|ciudad|estadio|anio";
                    EquipoDTO e = new EquipoDTO();
                    e.setIdEquipo(Integer.parseInt(p[1].trim()));
                    e.setNombre(p[2].trim());
                    e.setCiudad(p[3].trim());
                    e.setEstadio(p[4].trim());
                    e.setAnioFundacion(Integer.parseInt(p[5].trim()));
                    if (e.getNombre().isEmpty()) return "ERR|Nombre vacio";
                    if (e.getCiudad().isEmpty()) return "ERR|Ciudad vacia";
                    if (e.getEstadio().isEmpty()) return "ERR|Estadio vacio";
                    if (e.getAnioFundacion() < 1800 || e.getAnioFundacion() > 2100) return "ERR|Anio invalido";
                    boolean ok = equipoDao.actualizar(e);
                    return ok ? "OK|Actualizado" : "ERR|No se pudo actualizar";
                }
                case "DELETE": {
                    if (p.length < 3) return "ERR|Formato: DELETE|id|idTemporada";
                    int id = Integer.parseInt(p[1].trim());
                    int idTemporada = Integer.parseInt(p[2].trim());
                    if (equipoDao.equipoTienePartidosJugadosEnTemporada(id, idTemporada))
                        return "ERR|No se puede eliminar el equipo porque ya ha jugado partidos en la temporada actual.";
                    boolean ok = equipoDao.desactivar(id);
                    return ok ? "OK|Eliminado" : "ERR|No se pudo eliminar";
                }
                case "HAY_PARTIDOS_JUGADOS": {
                    if (p.length < 2) return "ERR|Falta idTemporada";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    boolean hay = equipoDao.hayPartidosJugadosEnTemporada(idTemporada);
                    return "OK|" + hay;
                }
                case "EQUIPO_TIENE_PARTIDOS": {
                    if (p.length < 3) return "ERR|Formato: EQUIPO_TIENE_PARTIDOS|idEquipo|idTemporada";
                    int idEquipo = Integer.parseInt(p[1].trim());
                    int idTemporada = Integer.parseInt(p[2].trim());
                    boolean tiene = equipoDao.equipoTienePartidosJugadosEnTemporada(idEquipo, idTemporada);
                    return "OK|" + tiene;
                }
                case "LIST_TEMPORADAS": {
                    List<TemporadaDTO> temporadas = temporadaDao.listarTemporadas();
                    return "OK|" + serializarTemporadas(temporadas);
                }
                case "ANIOS_TEMPORADA": {
                    if (p.length < 2) return "ERR|Falta idTemporada";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    int[] anios = temporadaDao.obtenerAniosTemporada(idTemporada);
                    if (anios == null) return "ERR|Temporada no encontrada";
                    return "OK|" + anios[0] + ";" + anios[1];
                }
                case "TABLA_POSICIONES": {
                    if (p.length < 2) return "ERR|Formato: TABLA_POSICIONES|idTemporada";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    List<EquipoDTO> equiposBase = equipoDao.listarActivos();
                    List<EquipoDTO> tabla = temporadaDao.obtenerTablaPosiciones(idTemporada, equiposBase);
                    return "OK|" + serializarTablaPosiciones(tabla);
                }
                case "CREAR_TEMPORADA": {
                    if (p.length < 4) return "ERR|Formato: CREAR_TEMPORADA|nombre|anioInicio|anioFin";
                    String nombre = p[1].trim();
                    int anioInicio = Integer.parseInt(p[2].trim());
                    int anioFin = Integer.parseInt(p[3].trim());
                    int id = temporadaDao.crearNuevaTemporada(nombre, anioInicio, anioFin);
                    return id > 0 ? "OK|ID=" + id : "ERR|No se pudo crear temporada";
                }
                case "CREAR_JORNADAS": {
                    if (p.length < 2) return "ERR|Falta idTemporada";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    temporadaDao.crearJornadasParaTemporada(idTemporada);
                    return "OK|Jornadas creadas";
                }
                case "CARGAR_CALENDARIO": {
                    if (p.length < 2) return "ERR|Formato: CARGAR_CALENDARIO|idTemporada";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    List<EquipoDTO> equipos = equipoDao.listarActivos();
                    List<List<PartidoDTO>> cal = jornadaDao.cargarCalendarioParaTemporada(idTemporada, equipos);
                    if (cal == null) return "OK|";
                    return "OK|" + serializarCalendario(cal);
                }
                case "ASEGURAR_CALENDARIO": {
                    if (p.length < 3) return "ERR|Formato: ASEGURAR_CALENDARIO|idTemporada|payload";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    String payloadRaw = p.length > 3 ? String.join("|", java.util.Arrays.copyOfRange(p, 2, p.length)) : p[2];
                    List<List<PartidoDTO>> cal = parsearCalendario(payloadRaw, equipoDao.listarActivos());
                    if (cal == null) return "ERR|Payload calendario invalido";
                    jornadaDao.asegurarCalendarioPersistido(idTemporada, cal);
                    return "OK|Calendario persistido";
                }
                case "GUARDAR_JORNADAS": {
                    if (p.length < 3) return "ERR|Formato: GUARDAR_JORNADAS|idTemporada|payload";
                    int idTemporada = Integer.parseInt(p[1].trim());
                    // #region agent log
                    String payloadRaw = p.length > 3 ? String.join("|", java.util.Arrays.copyOfRange(p, 2, p.length)) : p[2];
                    List<List<PartidoDTO>> calLog = parsearCalendario(payloadRaw, equipoDao.listarActivos());
                    try (java.io.FileWriter fw = new java.io.FileWriter("/Users/chrisb04/Documents/Progra #3/PremierLeagueFinal/.cursor/debug.log", true)) {
                        fw.write("{\"hypothesisId\":\"H1\",\"location\":\"ClientHandler:GUARDAR_JORNADAS\",\"message\":\"Payload split check\",\"data\":{\"pLength\":" + p.length + ",\"p2Len\":" + (p[2] != null ? p[2].length() : 0) + ",\"payloadRawLen\":" + payloadRaw.length() + ",\"idTemporada\":" + idTemporada + ",\"calSize\":" + (calLog != null ? calLog.size() : -1) + "}}\n");
                    } catch (Exception _) {}
                    // #endregion
                    List<List<PartidoDTO>> cal = calLog;
                    if (cal == null) return "ERR|Payload calendario invalido";
                    jornadaDao.guardarJornadas(idTemporada, cal);
                    return "OK|Resultados guardados";
                }
                default:
                    return "ERR|Comando no soportado: " + cmd;
            }

        } catch (NumberFormatException ex) {
            return "ERR|Valor numerico invalido";
        } catch (Exception ex) {
            return "ERR|" + ex.getMessage();
        }
    }

    private String serializarEquipo(EquipoDTO e) {
        return e.getIdEquipo() + ";" + clean(e.getNombre()) + ";" + clean(e.getCiudad()) + ";"
                + clean(e.getEstadio()) + ";" + e.getAnioFundacion();
    }

    private String serializarLista(List<EquipoDTO> equipos) {
        // Cada equipo: id;nombre;ciudad;estadio;anio  y separados por ||
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < equipos.size(); i++) {
            EquipoDTO e = equipos.get(i);
            sb.append(e.getIdEquipo()).append(";")
                    .append(clean(e.getNombre())).append(";")
                    .append(clean(e.getCiudad())).append(";")
                    .append(clean(e.getEstadio())).append(";")
                    .append(e.getAnioFundacion());
            if (i < equipos.size() - 1) sb.append("||");
        }
        return sb.toString();
    }

    private String serializarTemporadas(List<TemporadaDTO> temporadas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < temporadas.size(); i++) {
            TemporadaDTO t = temporadas.get(i);
            sb.append(t.getIdTemporada()).append(";").append(clean(t.getNombre()));
            if (i < temporadas.size() - 1) sb.append("||");
        }
        return sb.toString();
    }

    private String serializarTablaPosiciones(List<EquipoDTO> tabla) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tabla.size(); i++) {
            EquipoDTO e = tabla.get(i);
            sb.append(e.getIdEquipo()).append(";").append(clean(e.getNombre())).append(";")
                    .append(e.getPartidosJugados()).append(";").append(e.getPartidosGanados()).append(";")
                    .append(e.getPartidosEmpatados()).append(";").append(e.getPartidosPerdidos()).append(";")
                    .append(e.getGolesAFavor()).append(";").append(e.getGolesEnContra()).append(";")
                    .append(e.getDiferenciaGoles()).append(";").append(e.getPuntos());
            if (i < tabla.size() - 1) sb.append("||");
        }
        return sb.toString();
    }

    private String serializarCalendario(List<List<PartidoDTO>> calendario) {
        StringBuilder sb = new StringBuilder();
        for (int j = 0; j < calendario.size(); j++) {
            List<PartidoDTO> partidos = calendario.get(j);
            for (int i = 0; i < partidos.size(); i++) {
                PartidoDTO p = partidos.get(i);
                int idC = p.getEquipoCasa() != null ? p.getEquipoCasa().getIdEquipo() : 0;
                int idV = p.getEquipoVisita() != null ? p.getEquipoVisita().getIdEquipo() : 0;
                int gC = p.getGolesCasa() >= 0 ? p.getGolesCasa() : -1;
                int gV = p.getGolesVisita() >= 0 ? p.getGolesVisita() : -1;
                sb.append(idC).append(";").append(idV).append(";").append(gC).append(";").append(gV);
                if (i < partidos.size() - 1) sb.append("|");
            }
            if (j < calendario.size() - 1) sb.append("|||");
        }
        return sb.toString();
    }

    private List<List<PartidoDTO>> parsearCalendario(String payload, List<EquipoDTO> equipos) {
        if (payload == null || payload.isBlank()) return Collections.emptyList();
        Map<Integer, EquipoDTO> porId = new HashMap<>();
        for (EquipoDTO e : equipos) porId.put(e.getIdEquipo(), e);
        List<List<PartidoDTO>> resultado = new ArrayList<>();
        String[] jornadas = payload.split("\\|\\|\\|");
        for (String jStr : jornadas) {
            List<PartidoDTO> partidos = new ArrayList<>();
            for (String pStr : jStr.split("\\|")) {
                String[] c = pStr.split(";", -1);
                if (c.length < 4) continue;
                int idC = Integer.parseInt(c[0].trim());
                int idV = Integer.parseInt(c[1].trim());
                int gC = Integer.parseInt(c[2].trim());
                int gV = Integer.parseInt(c[3].trim());
                EquipoDTO casa = porId.get(idC);
                EquipoDTO visita = porId.get(idV);
                if (casa == null || visita == null) continue;
                PartidoDTO p = new PartidoDTO(casa, visita);
                p.setGolesCasa(gC >= 0 ? gC : -1);
                p.setGolesVisita(gV >= 0 ? gV : -1);
                partidos.add(p);
            }
            if (!partidos.isEmpty()) resultado.add(partidos);
        }
        return resultado.isEmpty() ? null : resultado;
    }

    private String clean(String s) {
        if (s == null) return "";
        return s.replace("|", " ").replace(";", " ").replace("||", " ");
    }
}
