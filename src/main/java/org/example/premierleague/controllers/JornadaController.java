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
import org.example.premierleague.datos.JornadaDatos;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.EstadisticasManager;
import org.example.premierleague.logica.JornadaLogica;
import org.example.premierleague.logica.JornadaSimulacionLogica;

import java.util.List;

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

    /**
     * Obtiene las jornadas estáticas. Usado por otros controladores para acceder a las jornadas.
     * @return Lista de jornadas, o null si no se han generado aún
     */
    public static List<List<PartidoDTO>> getTodasLasJornadas() {
        return todasLasJornadas;
    }

    /**
     * Establece las jornadas estáticas. Usado para inicializar las jornadas desde otros controladores.
     * @param jornadas Lista de jornadas a establecer
     */
    public static void setTodasLasJornadas(List<List<PartidoDTO>> jornadas) {
        todasLasJornadas = jornadas;
    }
    private int jornadaActual = 1; // Jornada actual (1-38) - for viewing
    private int jornadaTarget = 1; // Jornada objetivo a simular hasta (1-38) - independent from jornadaActual
    private final EquipoLogica equipoLogica = new EquipoLogica(new EquipoDatos("data/equipos.xml"));
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private final JornadaSimulacionLogica simulacionLogica = JornadaSimulacionLogica.getInstancia();
    private List<EquipoDTO> equipos;

    @FXML
    public void initialize() {
        configurarTabla();
        cargarEquiposYGenerarJornadas();
        
        // Load saved jornada results from XML
        try {
            if (todasLasJornadas != null && equipos != null) {
                simulacionLogica.cargarResultadosGuardados(todasLasJornadas, equipos);
            }
        } catch (Exception e) {
            mostrarError("Error", "Error al cargar resultados guardados: " + e.getMessage());
        }
        
        // Find the first unsimulated jornada
        int primeraJornadaNoSimulada = todasLasJornadas != null ? 
            simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size()) : 1;
        
        // Initialize jornadaActual for viewing (start at 1, user can browse)
        jornadaActual = 1;
        
        // Initialize jornadaTarget to first unsimulated jornada (for simulation)
        jornadaTarget = primeraJornadaNoSimulada > 0 ? primeraJornadaNoSimulada : 38;
        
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
        int primeraJornadaNoSimulada = todasLasJornadas != null ? 
            simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size()) : 1;
        
        if (primeraJornadaNoSimulada > 0 && jornadaTarget > primeraJornadaNoSimulada) {
            jornadaTarget--;
            actualizarLabelSimulacion();
        }
    }

    private void actualizarLabelSimulacion() {
        // Show target jornada (just the number, e.g., "2/38")
        lblSimJornada.setText(jornadaTarget + "/38");
    }

    @FXML
    private void simularJornadas() {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            mostrarError("Error", "No hay jornadas disponibles para simular.");
            return;
        }

        // Find the first unsimulated jornada
        int primeraJornadaNoSimulada = simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size());
        
        if (primeraJornadaNoSimulada < 1) {
            mostrarError("Error", "Todas las jornadas ya han sido simuladas.");
            return;
        }
        
        // Validate using the logic class
        String errorValidacion = simulacionLogica.validarRangoSimulacion(todasLasJornadas, primeraJornadaNoSimulada, jornadaTarget);
        if (errorValidacion != null) {
            mostrarError("Error", errorValidacion);
            return;
        }

        // Simulate using the logic class
        try {
            int jornadasSimuladasCount = simulacionLogica.simularJornadas(todasLasJornadas, primeraJornadaNoSimulada, jornadaTarget);

            // Update target to the next unsimulated jornada
            jornadaTarget = simulacionLogica.obtenerSiguienteJornadaObjetivo(jornadaTarget, todasLasJornadas.size());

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
        } catch (Exception e) {
            mostrarError("Error", "Error al simular jornadas: " + e.getMessage());
        }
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
