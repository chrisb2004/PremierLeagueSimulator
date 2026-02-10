package org.example.premierleague.client;

import org.example.premierleague.dto.EquipoDTO;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente socket para operaciones de equipos.
 * Comunica con el servidor TCP mediante un protocolo texto (OK|... o ERR|...).
 */
public class EquipoServiceClientSocket implements Closeable {

    private final Socket socket;
    private final BufferedReader in;
    private final BufferedWriter out;

    public EquipoServiceClientSocket(String host, int port) throws IOException {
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

    public List<EquipoDTO> listar() throws IOException {
        String res = send("LIST");
        ensureOK(res);
        String payload = res.substring(3).trim();
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        List<EquipoDTO> list = new ArrayList<>();
        if (payload.isBlank()) return list;
        String[] rows = payload.split("\\|\\|");
        for (String row : rows) list.add(parse(row));
        return list;
    }

    public EquipoDTO obtenerPorId(int id) throws IOException {
        String res = send("GET|" + id);
        ensureOK(res);
        String payload = res.substring(3).trim();
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        return parse(payload);
    }

    public int crear(EquipoDTO e, int idTemporada) throws IOException {
        String req = "CREATE|" + escapar(e.getNombre()) + "|" + escapar(e.getCiudad()) + "|"
                + escapar(e.getEstadio()) + "|" + e.getAnioFundacion() + "|" + idTemporada;
        String res = send(req);
        ensureOK(res);
        String payload = res.substring(3).trim();
        payload = payload.startsWith("|") ? payload.substring(1) : payload;
        return Integer.parseInt(payload.replace("ID=", "").trim());
    }

    public void actualizar(EquipoDTO e) throws IOException {
        String req = "UPDATE|" + e.getIdEquipo() + "|" + escapar(e.getNombre()) + "|"
                + escapar(e.getCiudad()) + "|" + escapar(e.getEstadio()) + "|" + e.getAnioFundacion();
        String res = send(req);
        ensureOK(res);
    }

    public void eliminar(int id, int idTemporada) throws IOException {
        String res = send("DELETE|" + id + "|" + idTemporada);
        ensureOK(res);
    }

    public boolean hayPartidosJugadosEnTemporada(int idTemporada) throws IOException {
        String res = send("HAY_PARTIDOS_JUGADOS|" + idTemporada);
        ensureOK(res);
        return Boolean.parseBoolean(res.substring(3).trim().replace("|", ""));
    }

    public boolean equipoTienePartidosEnTemporada(int idEquipo, int idTemporada) throws IOException {
        String res = send("EQUIPO_TIENE_PARTIDOS|" + idEquipo + "|" + idTemporada);
        ensureOK(res);
        return Boolean.parseBoolean(res.substring(3).trim().replace("|", ""));
    }

    private String escapar(String s) {
        if (s == null) return "";
        return s.replace("|", " ").replace(";", " ");
    }

    private EquipoDTO parse(String row) {
        String[] c = row.split(";", -1);
        EquipoDTO e = new EquipoDTO();
        e.setIdEquipo(Integer.parseInt(c[0].trim()));
        e.setNombre(c.length > 1 ? c[1] : "");
        e.setCiudad(c.length > 2 ? c[2] : "");
        e.setEstadio(c.length > 3 ? c[3] : "");
        e.setAnioFundacion(c.length > 4 ? Integer.parseInt(c[4].trim()) : 0);
        return e;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
