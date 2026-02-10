package org.example.premierleague.client;

import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.TemporadaDTO;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TemporadaServiceClient implements Closeable {

    private final Socket socket;
    private final BufferedReader in;
    private final BufferedWriter out;

    public TemporadaServiceClient(String host, int port) throws IOException {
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

    public List<TemporadaDTO> listar() throws IOException {
        String res = send("LIST_TEMPORADAS");
        ensureOK(res);
        String payload = res.substring(3).trim();
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        List<TemporadaDTO> list = new ArrayList<>();
        if (payload.isBlank()) return list;
        for (String row : payload.split("\\|\\|")) {
            String[] c = row.split(";", -1);
            list.add(new TemporadaDTO(Integer.parseInt(c[0].trim()), c.length > 1 ? c[1] : ""));
        }
        return list;
    }

    public int[] obtenerAniosTemporada(int idTemporada) throws IOException {
        String res = send("ANIOS_TEMPORADA|" + idTemporada);
        ensureOK(res);
        String payload = res.substring(3).trim().replace("|", "");
        String[] parts = payload.split(";");
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }

    public List<EquipoDTO> obtenerTablaPosiciones(int idTemporada, List<EquipoDTO> equiposBase) throws IOException {
        String res = send("TABLA_POSICIONES|" + idTemporada);
        ensureOK(res);
        String payload = res.substring(3).trim();
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        if (payload.isBlank()) return new ArrayList<>();
        Map<Integer, EquipoDTO> basePorId = new HashMap<>();
        for (EquipoDTO e : equiposBase) basePorId.put(e.getIdEquipo(), e);
        List<EquipoDTO> tabla = new ArrayList<>();
        for (String row : payload.split("\\|\\|")) {
            String[] c = row.split(";", -1);
            if (c.length < 10) continue;
            int id = Integer.parseInt(c[0].trim());
            EquipoDTO base = basePorId.get(id);
            if (base == null) continue;
            EquipoDTO conStats = new EquipoDTO(id, c[1], base.getCiudad(), base.getEstadio(), base.getAnioFundacion());
            conStats.setPartidosJugados(Integer.parseInt(c[2].trim()));
            conStats.setPartidosGanados(Integer.parseInt(c[3].trim()));
            conStats.setPartidosEmpatados(Integer.parseInt(c[4].trim()));
            conStats.setPartidosPerdidos(Integer.parseInt(c[5].trim()));
            conStats.setGolesAFavor(Integer.parseInt(c[6].trim()));
            conStats.setGolesEnContra(Integer.parseInt(c[7].trim()));
            conStats.setDiferenciaGoles(Integer.parseInt(c[8].trim()));
            conStats.setPuntos(Integer.parseInt(c[9].trim()));
            tabla.add(conStats);
        }
        return tabla;
    }

    public int crearNuevaTemporada(String nombre, int anioInicio, int anioFin) throws IOException {
        String res = send("CREAR_TEMPORADA|" + escapar(nombre) + "|" + anioInicio + "|" + anioFin);
        ensureOK(res);
        String payload = res.substring(3).trim().replace("ID=", "").replace("|", "").trim();
        return Integer.parseInt(payload);
    }

    public void crearJornadasParaTemporada(int idTemporada) throws IOException {
        String res = send("CREAR_JORNADAS|" + idTemporada);
        ensureOK(res);
    }

    private String escapar(String s) {
        if (s == null) return "";
        return s.replace("|", " ").replace(";", " ");
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
