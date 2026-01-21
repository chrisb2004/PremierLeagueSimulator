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

import java.util.List;
import java.util.Random;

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

    private List<List<PartidoDTO>> todasLasJornadas;
    private int jornadaActual = 1; // Jornada actual (1-38)
    private int jornadasASimular = 1; // Número de jornadas a simular (1-38)
    private final EquipoLogica equipoLogica = new EquipoLogica(new EquipoDatos("data/equipos.xml"));
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private List<EquipoDTO> equipos;

    @FXML
    public void initialize() {
        configurarTabla();
        cargarEquiposYGenerarJornadas();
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
            
            todasLasJornadas = jornadaLogica.generarJornadas(equipos);
            
            // Inicializar estadísticas
            estadisticasManager.inicializarEstadisticas(equipos);
            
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
        
        // Actualizar tabla
        ObservableList<PartidoDTO> datos = FXCollections.observableArrayList(partidosJornada);
        tblJornada.setItems(datos);

        // Actualizar estado de botones de navegación
        btnAnterior.setDisable(jornadaActual <= 1);
        btnSiguiente.setDisable(jornadaActual >= todasLasJornadas.size());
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
        if (jornadasASimular < 38) {
            jornadasASimular++;
            actualizarLabelSimulacion();
        }
    }

    @FXML
    private void disminuirJornadasASimular() {
        if (jornadasASimular > 1) {
            jornadasASimular--;
            actualizarLabelSimulacion();
        }
    }

    private void actualizarLabelSimulacion() {
        lblSimJornada.setText(jornadasASimular + "/38");
    }

    @FXML
    private void simularJornadas() {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            mostrarError("Error", "No hay jornadas disponibles para simular.");
            return;
        }

        Random random = new Random();
        int jornadasSimuladas = 0;
        int jornadaInicio = jornadaActual;

        // Simular las jornadas solicitadas
        for (int i = 0; i < jornadasASimular && jornadaInicio + i <= todasLasJornadas.size(); i++) {
            int numJornada = jornadaInicio + i;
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

            jornadasSimuladas++;
        }

        // Actualizar la vista de la jornada actual
        mostrarJornada(jornadaActual);
        
        // Notificar a la tabla de posiciones para que se actualice
        notificarActualizacionTablaPosiciones();

        // Mostrar mensaje de confirmación
        mostrarInfo("Simulación completada", 
            "Se simularon " + jornadasSimuladas + " jornada(s) exitosamente.");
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
