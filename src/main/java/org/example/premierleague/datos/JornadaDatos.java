package org.example.premierleague.datos;

import org.example.premierleague.dto.PartidoDTO;
import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Maneja la persistencia de jornadas y resultados de partidos en archivos XML.
 */
public class JornadaDatos {

    private final Path rutaArchivo;

    public JornadaDatos(String rutaRelativa) {
        this.rutaArchivo = Paths.get(rutaRelativa);
    }

    /**
     * Guarda todas las jornadas con sus resultados en un archivo XML.
     * @param todasLasJornadas Lista de jornadas, cada jornada contiene una lista de partidos
     * @throws Exception Si ocurre un error al guardar
     */
    public void guardarJornadas(List<List<PartidoDTO>> todasLasJornadas) throws Exception {
        if (rutaArchivo.getParent() != null) {
            Files.createDirectories(rutaArchivo.getParent());
        }

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.newDocument();

        Element root = doc.createElement("jornadas");
        doc.appendChild(root);

        for (int i = 0; i < todasLasJornadas.size(); i++) {
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(i);
            Element jornada = doc.createElement("jornada");
            jornada.setAttribute("numero", String.valueOf(i + 1));
            root.appendChild(jornada);

            for (PartidoDTO partido : partidosJornada) {
                if (partido.isJugado()) {
                    Element partidoElement = doc.createElement("partido");
                    jornada.appendChild(partidoElement);

                    append(doc, partidoElement, "idEquipoCasa", String.valueOf(partido.getEquipoCasa().getIdEquipo()));
                    append(doc, partidoElement, "idEquipoVisita", String.valueOf(partido.getEquipoVisita().getIdEquipo()));
                    append(doc, partidoElement, "golesCasa", String.valueOf(partido.getGolesCasa()));
                    append(doc, partidoElement, "golesVisita", String.valueOf(partido.getGolesVisita()));
                }
            }
        }

        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer t = tf.newTransformer();
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        t.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());

        try (OutputStream out = Files.newOutputStream(rutaArchivo, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            t.transform(new DOMSource(doc), new StreamResult(out));
        }
    }

    /**
     * Carga los resultados de jornadas desde un archivo XML y los aplica a las jornadas proporcionadas.
     * @param todasLasJornadas Lista de jornadas donde se aplicarán los resultados
     * @param equipos Lista de equipos para buscar por ID
     * @throws Exception Si ocurre un error al cargar
     */
    public void cargarResultadosJornadas(List<List<PartidoDTO>> todasLasJornadas, 
                                          List<org.example.premierleague.dto.EquipoDTO> equipos) throws Exception {
        if (!Files.exists(rutaArchivo)) {
            return; // No hay resultados guardados
        }

        // Crear mapa de equipos por ID para búsqueda rápida
        java.util.Map<Integer, org.example.premierleague.dto.EquipoDTO> equiposMap = new java.util.HashMap<>();
        for (org.example.premierleague.dto.EquipoDTO equipo : equipos) {
            equiposMap.put(equipo.getIdEquipo(), equipo);
        }

        Document doc;
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setIgnoringComments(true);
        dbf.setNamespaceAware(false);

        DocumentBuilder db = dbf.newDocumentBuilder();

        try (InputStream in = Files.newInputStream(rutaArchivo)) {
            doc = db.parse(in);
        }

        doc.getDocumentElement().normalize();

        NodeList jornadas = doc.getElementsByTagName("jornada");

        for (int i = 0; i < jornadas.getLength(); i++) {
            Node jornadaNode = jornadas.item(i);
            if (jornadaNode.getNodeType() != Node.ELEMENT_NODE) continue;

            Element jornadaElement = (Element) jornadaNode;
            int numeroJornada = parseInt(jornadaElement.getAttribute("numero"), 0);

            if (numeroJornada < 1 || numeroJornada > todasLasJornadas.size()) {
                continue;
            }

            List<PartidoDTO> partidosJornada = todasLasJornadas.get(numeroJornada - 1);
            NodeList partidos = jornadaElement.getElementsByTagName("partido");

            for (int j = 0; j < partidos.getLength(); j++) {
                Node partidoNode = partidos.item(j);
                if (partidoNode.getNodeType() != Node.ELEMENT_NODE) continue;

                Element partidoElement = (Element) partidoNode;
                int idEquipoCasa = parseInt(getText(partidoElement, "idEquipoCasa"), 0);
                int idEquipoVisita = parseInt(getText(partidoElement, "idEquipoVisita"), 0);
                int golesCasa = parseInt(getText(partidoElement, "golesCasa"), -1);
                int golesVisita = parseInt(getText(partidoElement, "golesVisita"), -1);

                // Buscar el partido correspondiente en la jornada
                for (PartidoDTO partido : partidosJornada) {
                    if (partido.getEquipoCasa().getIdEquipo() == idEquipoCasa &&
                        partido.getEquipoVisita().getIdEquipo() == idEquipoVisita) {
                        partido.setGolesCasa(golesCasa);
                        partido.setGolesVisita(golesVisita);
                        break;
                    }
                }
            }
        }
    }

    private static void append(Document doc, Element parent, String tag, String value) {
        Element el = doc.createElement(tag);
        el.appendChild(doc.createTextNode(value == null ? "" : value));
        parent.appendChild(el);
    }

    private static String getText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() == 0) return "";
        Node n = list.item(0);
        return n == null ? "" : n.getTextContent();
    }

    private static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception ex) {
            return def;
        }
    }
}
