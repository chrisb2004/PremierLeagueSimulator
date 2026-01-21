package org.example.premierleague.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;
import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.EstadisticasManager;
import org.example.premierleague.logica.JornadaLogica;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class JornadaController {

    @FXML private BorderPane rootPane;
    @FXML private Label lblJornadaCounter;
    @FXML private TableView<PartidoDTO> tblJornada;
    @FXML private TableColumn<PartidoDTO, String> colEquipoCasa;
    @FXML private TableColumn<PartidoDTO, String> colEquipoVisita;
    @FXML private TableColumn<PartidoDTO, Integer> colGolesCasa;
    @FXML private TableColumn<PartidoDTO, Integer> colGolesVisita;
    @FXML private Button btnAnterior;
    @FXML private Button btnSiguiente;
    @FXML private Label lblSimJornada;
    @FXML private Button btnAumentarSim;
    @FXML private Button btnDisminuirSim;
    @FXML private Button btnSimular;

    private static List<List<PartidoDTO>> todasLasJornadas; // Static to persist across controller instances
    private int jornadaActual = 1; // Jornada actual (1-38) - for viewing
    private int jornadaTarget = 1; // Jornada objetivo a simular hasta (1-38) - independent from jornadaActual
    private static final Set<Integer> jornadasSimuladas = new HashSet<>(); // Track which jornadas have been simulated (persistent across instances)
    private final EquipoLogica equipoLogica = new EquipoLogica(new EquipoDatos("data/equipos.xml"));
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private List<EquipoDTO> equipos;

    @FXML
    public void initialize() {
        configurarTabla();
        cargarEquiposYGenerarJornadas();
        
        // Check existing jornadas and mark as simulated if they have played matches
        if (todasLasJornadas != null) {
            for (int i = 0; i < todasLasJornadas.size(); i++) {
                List<PartidoDTO> partidosJornada = todasLasJornadas.get(i);
                boolean tienePartidosJugados = partidosJornada.stream().anyMatch(PartidoDTO::isJugado);
                if (tienePartidosJugados) {
                    jornadasSimuladas.add(i + 1); // jornada number is 1-based
                }
            }
        }
        
        // Find the first unsimulated jornada or set to 1 if all are simulated
        int primeraJornadaNoSimulada = 1;
        while (primeraJornadaNoSimulada <= 38 && jornadasSimuladas.contains(primeraJornadaNoSimulada)) {
            primeraJornadaNoSimulada++;
        }
        
        // Initialize jornadaActual for viewing (start at 1, user can browse)
        jornadaActual = 1;
        
        // Initialize jornadaTarget to first unsimulated jornada (for simulation)
        jornadaTarget = primeraJornadaNoSimulada <= 38 ? primeraJornadaNoSimulada : 38;
        
        mostrarJornada(jornadaActual);
        actualizarLabelSimulacion();
    }

    private void configurarTabla() {
        // Configurar columnas para mostrar nombres de equipos
        colEquipoCasa.setCellValueFactory(cellData -> {
            EquipoDTO equipo = cellData.getValue().getEquipoCasa();
            return new javafx.beans.property.SimpleStringProperty(
                equipo != null ? equipo.getNombre() : ""
            );
        });

        colEquipoVisita.setCellValueFactory(cellData -> {
            EquipoDTO equipo = cellData.getValue().getEquipoVisita();
            return new javafx.beans.property.SimpleStringProperty(
                equipo != null ? equipo.getNombre() : ""
            );
        });

        // Configurar columnas de goles
        colGolesCasa.setCellValueFactory(cellData -> {
            int goles = cellData.getValue().getGolesCasa();
            return new javafx.beans.property.SimpleIntegerProperty(goles).asObject();
        });

        colGolesVisita.setCellValueFactory(cellData -> {
            int goles = cellData.getValue().getGolesVisita();
            return new javafx.beans.property.SimpleIntegerProperty(goles).asObject();
        });

        // Formatear celdas de goles para mostrar "-" si no se ha jugado
        colGolesCasa.setCellFactory(column -> new TableCell<PartidoDTO, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item < 0) {
                    setText("-");
                } else {
                    setText(String.valueOf(item));
                }
            }
        });

        colGolesVisita.setCellFactory(column -> new TableCell<PartidoDTO, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item < 0) {
                    setText("-");
                } else {
                    setText(String.valueOf(item));
                }
            }
        });
    }

    private void cargarEquiposYGenerarJornadas() {
        try {
            equipos = equipoLogica.cargarEquipos();
            
            if (equipos.size() != 20) {
                mostrarError("Error", 
                    "Se requieren exactamente 20 equipos para generar las jornadas.\n" +
                    "Actualmente hay " + equipos.size() + " equipos registrados.");
                return;
            }
            
            // Only generate jornadas if they don't exist yet (persist across views)
            if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
                todasLasJornadas = jornadaLogica.generarJornadas(equipos);
            }
            
            // Inicializar estadísticas solo si no hay estadísticas existentes
            // Esto preserva las estadísticas cuando se navega entre vistas
            if (estadisticasManager.obtenerEquiposConEstadisticas().isEmpty()) {
                estadisticasManager.inicializarEstadisticas(equipos);
            }
            
        } catch (Exception e) {
            mostrarError("Error al cargar equipos", e.getMessage());
        }
    }

    private void mostrarJornada(int numeroJornada) {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            return;
        }

        if (numeroJornada < 1 || numeroJornada > todasLasJornadas.size()) {
            return;
        }

        jornadaActual = numeroJornada;
        lblJornadaCounter.setText("Jornada " + jornadaActual);

        // Obtener los partidos de la jornada actual
        List<PartidoDTO> partidosJornada = todasLasJornadas.get(jornadaActual - 1);
        
        // Actualizar tabla - create new observable list to trigger refresh
        ObservableList<PartidoDTO> datos = FXCollections.observableArrayList(partidosJornada);
        tblJornada.setItems(datos);
        
        // Force refresh of table cells
        tblJornada.refresh();

        // Actualizar estado de botones de navegación
        btnAnterior.setDisable(jornadaActual <= 1);
        btnSiguiente.setDisable(jornadaActual >= todasLasJornadas.size());
        
        // Don't update simulation label when browsing - keep it independent
    }

    @FXML
    private void anteriorJornada() {
        if (jornadaActual > 1) {
            mostrarJornada(jornadaActual - 1);
        }
    }

    @FXML
    private void siguienteJornada() {
        if (todasLasJornadas != null && jornadaActual < todasLasJornadas.size()) {
            mostrarJornada(jornadaActual + 1);
        }
    }

    @FXML
    private void aumentarJornadasASimular() {
        if (jornadaTarget < 38) {
            jornadaTarget++;
            actualizarLabelSimulacion();
        }
    }

    @FXML
    private void disminuirJornadasASimular() {
        // Find the first unsimulated jornada
        int primeraJornadaNoSimulada = 1;
        while (primeraJornadaNoSimulada <= 38 && jornadasSimuladas.contains(primeraJornadaNoSimulada)) {
            primeraJornadaNoSimulada++;
        }
        
        if (jornadaTarget > primeraJornadaNoSimulada) {
            jornadaTarget--;
            actualizarLabelSimulacion();
        }
    }

    private void actualizarLabelSimulacion() {
        // Show target jornada (independent from jornadaActual viewing)
        // Find the first unsimulated jornada to show as reference
        int primeraJornadaNoSimulada = 1;
        while (primeraJornadaNoSimulada <= 38 && jornadasSimuladas.contains(primeraJornadaNoSimulada)) {
            primeraJornadaNoSimulada++;
        }
        
        if (primeraJornadaNoSimulada > 38) {
            // All jornadas simulated
            lblSimJornada.setText("38/38");
        } else if (jornadaTarget == primeraJornadaNoSimulada) {
            // Target is the first unsimulated, just show it
            lblSimJornada.setText(jornadaTarget + "/38");
        } else {
            // Show range: first unsimulated → target
            lblSimJornada.setText(primeraJornadaNoSimulada + " → " + jornadaTarget + "/38");
        }
    }

    @FXML
    private void simularJornadas() {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            mostrarError("Error", "No hay jornadas disponibles para simular.");
            return;
        }

        // Find the first unsimulated jornada
        int primeraJornadaNoSimulada = 1;
        while (primeraJornadaNoSimulada <= 38 && jornadasSimuladas.contains(primeraJornadaNoSimulada)) {
            primeraJornadaNoSimulada++;
        }
        
        if (primeraJornadaNoSimulada > 38) {
            mostrarError("Error", "Todas las jornadas ya han sido simuladas.");
            return;
        }
        
        // Validate target jornada - must be >= first unsimulated jornada
        if (jornadaTarget < primeraJornadaNoSimulada) {
            mostrarError("Error", "La jornada objetivo debe ser mayor o igual a la jornada " + primeraJornadaNoSimulada + " (primera jornada no simulada).");
            return;
        }

        if (jornadaTarget > todasLasJornadas.size()) {
            mostrarError("Error", "La jornada objetivo no puede ser mayor a " + todasLasJornadas.size() + ".");
            return;
        }

        // Check if any jornadas in the range have already been simulated
        for (int numJornada = primeraJornadaNoSimulada; numJornada <= jornadaTarget; numJornada++) {
            if (jornadasSimuladas.contains(numJornada)) {
                mostrarError("Error", "La jornada " + numJornada + " ya ha sido simulada. No se puede resimular.");
                return;
            }
            
            // Also check if any partido in the jornada has been played (double check)
            List<PartidoDTO> partidosJornada = todasLasJornadas.get(numJornada - 1);
            boolean tienePartidosJugados = partidosJornada.stream().anyMatch(PartidoDTO::isJugado);
            if (tienePartidosJugados) {
                // Mark as simulated if it has played matches
                jornadasSimuladas.add(numJornada);
                mostrarError("Error", "La jornada " + numJornada + " ya ha sido simulada. No se puede resimular.");
                return;
            }
        }

        Random random = new Random();
        int jornadasSimuladasCount = 0;

        // Simular todas las jornadas desde la primera no simulada hasta la target
        for (int numJornada = primeraJornadaNoSimulada; numJornada <= jornadaTarget; numJornada++) {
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

        // Update target to the next unsimulated jornada (but don't change jornadaActual - user can browse independently)
        int siguienteJornadaNoSimulada = jornadaTarget + 1;
        while (siguienteJornadaNoSimulada <= todasLasJornadas.size() && 
               jornadasSimuladas.contains(siguienteJornadaNoSimulada)) {
            siguienteJornadaNoSimulada++;
        }
        
        if (siguienteJornadaNoSimulada <= todasLasJornadas.size()) {
            jornadaTarget = siguienteJornadaNoSimulada;
        } else {
            // All jornadas have been simulated
            jornadaTarget = 38;
        }

        // Refresh the table view to show updated scores (stay on current jornada being viewed)
        mostrarJornada(jornadaActual);
        
        // Force table refresh
        tblJornada.refresh();
        
        // Update label
        actualizarLabelSimulacion();
        
        // Notificar a la tabla de posiciones para que se actualice
        notificarActualizacionTablaPosiciones();

        // Mostrar mensaje de confirmación
        mostrarInfo("Simulación completada", 
            "Se simularon " + jornadasSimuladasCount + " jornada(s) exitosamente.");
    }

    private void notificarActualizacionTablaPosiciones() {
        // Este método puede ser llamado cuando se actualice la tabla de posiciones
        // Por ahora, la tabla se actualizará cuando el usuario navegue a ella
    }

    @FXML
    private void irATablaPosiciones() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/premierleague/tablaPosiciones-view.fxml"));
            Scene scene = new Scene(loader.load());
            TablaPosicionesController controller = loader.getController();
            controller.actualizarTabla(); // Refrescar la tabla con las estadísticas actualizadas
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("Tabla de Posiciones - Premier League");
            stage.setScene(scene);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irAEquipos() {
        try {
            cambiarEscena("equipo-view.fxml", "Gestión de equipos - Premier League");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cambiarEscena(String fxml, String titulo) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/premierleague/" + fxml));
        Scene scene = new Scene(loader.load());
        Stage stage = (Stage) rootPane.getScene().getWindow();
        stage.setTitle(titulo);
        stage.setScene(scene);
        stage.show();
    }

    private void mostrarError(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void mostrarInfo(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
