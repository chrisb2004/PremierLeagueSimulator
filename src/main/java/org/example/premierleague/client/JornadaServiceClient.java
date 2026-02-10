package org.example.premierleague.client;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JornadaServiceClient implements Closeable {

    private final Socket socket;
    private final BufferedReader in;
    private final BufferedWriter out;

    public JornadaServiceClient(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    private String send(String msg) throws IOException {
        out.write(msg);
        out.write("\n");
        out.flush();
        return in.readLine();
    }

    private void ensureOK(String res) {
        if (res == null) throw new RuntimeException("Sin respuesta del servidor.");
        if (res.startsWith("ERR|")) throw new RuntimeException(res.substring(4));
        if (!res.startsWith("OK|")) throw new RuntimeException("Respuesta invalida: " + res);
    }

    public List<List<PartidoDTO>> cargarCalendarioParaTemporada(int idTemporada, List<EquipoDTO> equipos) throws IOException {
        String res = send("CARGAR_CALENDARIO|" + idTemporada);
        ensureOK(res);
        String payload = res.length() > 3 ? res.substring(3).trim() : "";
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        if (payload.isBlank()) return null;
        Map<Integer, EquipoDTO> porId = new HashMap<>();
        for (EquipoDTO e : equipos) porId.put(e.getIdEquipo(), e);
        List<List<PartidoDTO>> resultado = new ArrayList<>();
        for (String jStr : payload.split("\\|\\|\\|")) {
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

    public void asegurarCalendarioPersistido(int idTemporada, List<List<PartidoDTO>> calendario) throws IOException {
        String payload = serializarCalendario(calendario);
        String res = send("ASEGURAR_CALENDARIO|" + idTemporada + "|" + payload);
        ensureOK(res);
    }

    public void guardarJornadas(int idTemporada, List<List<PartidoDTO>> calendario) throws IOException {
        String payload = serializarCalendario(calendario);
        String res = send("GUARDAR_JORNADAS|" + idTemporada + "|" + payload);
        ensureOK(res);
    }

    /** Carga resultados desde el servidor y los rellena en el calendario existente. */
    public void cargarResultadosJornadas(List<List<PartidoDTO>> todasLasJornadas,
                                        List<EquipoDTO> equipos, int idTemporada) throws IOException {
        if (todasLasJornadas == null || equipos == null || idTemporada <= 0) return;
        List<List<PartidoDTO>> conResultados = cargarCalendarioParaTemporada(idTemporada, equipos);
        if (conResultados == null) return;
        for (int j = 0; j < Math.min(todasLasJornadas.size(), conResultados.size()); j++) {
            List<PartidoDTO> dest = todasLasJornadas.get(j);
            List<PartidoDTO> src = conResultados.get(j);
            for (PartidoDTO pd : dest) {
                for (PartidoDTO ps : src) {
                    if (match(pd, ps)) {
                        pd.setGolesCasa(ps.getGolesCasa());
                        pd.setGolesVisita(ps.getGolesVisita());
                        break;
                    }
                }
            }
        }
    }

    private boolean match(PartidoDTO a, PartidoDTO b) {
        int idCa = a.getEquipoCasa() != null ? a.getEquipoCasa().getIdEquipo() : 0;
        int idVa = a.getEquipoVisita() != null ? a.getEquipoVisita().getIdEquipo() : 0;
        int idCb = b.getEquipoCasa() != null ? b.getEquipoCasa().getIdEquipo() : 0;
        int idVb = b.getEquipoVisita() != null ? b.getEquipoVisita().getIdEquipo() : 0;
        return idCa == idCb && idVa == idVb;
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

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
