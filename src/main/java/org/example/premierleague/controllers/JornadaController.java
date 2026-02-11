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

import org.example.premierleague.client.ClientConfig;
import org.example.premierleague.client.JornadaServiceClient;
import org.example.premierleague.client.TemporadaServiceClient;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.PartidoDTO;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.EstadisticasManager;
import org.example.premierleague.logica.JornadaLogica;
import org.example.premierleague.logica.JornadaSimulacionLogica;
import org.example.premierleague.logica.SelectedTemporada;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    private static List<List<PartidoDTO>> todasLasJornadas;

    public static List<List<PartidoDTO>> getTodasLasJornadas() {
        return todasLasJornadas;
    }

    public static void setTodasLasJornadas(List<List<PartidoDTO>> jornadas) {
        todasLasJornadas = jornadas;
    }

    private int jornadaActual = 1;
    private int jornadaTarget = 1;
    private final EquipoLogica equipoLogica = new EquipoLogica();
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private static final ExecutorService BG = Executors.newCachedThreadPool();
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private final JornadaSimulacionLogica simulacionLogica = JornadaSimulacionLogica.getInstancia();
    private List<EquipoDTO> equipos;

    @FXML public void initialize() {
        configurarTabla();
        cargarEquiposYGenerarJornadas();
    }

    private void finalizarCargaJornadas() {
        try {
            if (todasLasJornadas != null && equipos != null) {
                simulacionLogica.cargarResultadosGuardados(todasLasJornadas, equipos);
            }
        } catch (Exception e) {
            mostrarError("Error", "Error al cargar resultados guardados: " + e.getMessage());
        }
        int primeraJornadaNoSimulada = todasLasJornadas != null
                ? simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size())
                : 1;
        jornadaActual = 1;
        jornadaTarget = primeraJornadaNoSimulada > 0 ? primeraJornadaNoSimulada : 38;
        mostrarJornada(jornadaActual);
        actualizarLabelSimulacion();
    }

    private void configurarTabla() {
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
        BG.execute(() -> {
            try {
                // Resetear estado de simulación para que jornadaTarget refleje la temporada seleccionada,
                // no la actual (evita que temporadas pasadas muestren el selector de la temporada en curso)
                simulacionLogica.prepararParaCargarTemporada();
                estadisticasManager.resetearEstadisticas();

                equipos = equipoLogica.cargarEquipos();
                int idTemporada = SelectedTemporada.getId();
                if (idTemporada <= 0) idTemporada = 1;

                if (equipos.size() != 20) {
                    javafx.application.Platform.runLater(() -> mostrarError("Error",
                        "Se requieren exactamente 20 equipos para generar las jornadas.\n" +
                        "Actualmente hay " + equipos.size() + " equipos registrados."));
                    return;
                }

                try (var jc = new JornadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                    List<List<PartidoDTO>> cargado = jc.cargarCalendarioParaTemporada(idTemporada, equipos);
                    if (cargado != null && !cargado.isEmpty()) {
                        todasLasJornadas = cargado;
                    } else {
                        todasLasJornadas = jornadaLogica.generarJornadas(equipos);
                        simulacionLogica.asegurarCalendarioPersistido(todasLasJornadas);
                    }
                } catch (Exception ex) {
                    todasLasJornadas = jornadaLogica.generarJornadas(equipos);
                    try {
                        simulacionLogica.asegurarCalendarioPersistido(todasLasJornadas);
                    } catch (Exception e2) {
                        javafx.application.Platform.runLater(() ->
                            mostrarError("Error", "No se pudo guardar el calendario: " + e2.getMessage()));
                    }
                }

                if (estadisticasManager.obtenerEquiposConEstadisticas().isEmpty()) {
                    estadisticasManager.inicializarEstadisticas(equipos);
                }
                javafx.application.Platform.runLater(this::finalizarCargaJornadas);
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarError("Error al cargar equipos", e.getMessage()));
            }
        });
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

        tblJornada.refresh();

        btnAnterior.setDisable(jornadaActual <= 1);
        btnSiguiente.setDisable(jornadaActual >= todasLasJornadas.size());
    }

    @FXML private void anteriorJornada() {
        if (jornadaActual > 1) {
            mostrarJornada(jornadaActual - 1);
        }
    }

    @FXML private void siguienteJornada() {
        if (todasLasJornadas != null && jornadaActual < todasLasJornadas.size()) {
            mostrarJornada(jornadaActual + 1);
        }
    }

    @FXML private void aumentarJornadasASimular() {
        if (jornadaTarget < 38) {
            jornadaTarget++;
            actualizarLabelSimulacion();
        }
    }

    @FXML private void disminuirJornadasASimular() {
        int primeraJornadaNoSimulada = todasLasJornadas != null ? 
            simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size()) : 1;
        
        if (primeraJornadaNoSimulada > 0 && jornadaTarget > primeraJornadaNoSimulada) {
            jornadaTarget--;
            actualizarLabelSimulacion();
        }
    }

    private void actualizarLabelSimulacion() {
        lblSimJornada.setText(jornadaTarget + "/38");
    }

    @FXML private void simularJornadas() {
        if (todasLasJornadas == null || todasLasJornadas.isEmpty()) {
            mostrarError("Error", "No hay jornadas disponibles para simular.");
            return;
        }

        int primeraJornadaNoSimulada = simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size());
        
        if (primeraJornadaNoSimulada < 1) {
            mostrarError("Error", "Todas las jornadas ya han sido simuladas.");
            return;
        }

        String errorValidacion = simulacionLogica.validarRangoSimulacion(todasLasJornadas, primeraJornadaNoSimulada, jornadaTarget);
        if (errorValidacion != null) {
            mostrarError("Error", errorValidacion);
            return;
        }

        try {
            int jornadasSimuladasCount = simulacionLogica.simularJornadas(todasLasJornadas, primeraJornadaNoSimulada, jornadaTarget);

            jornadaTarget = simulacionLogica.obtenerSiguienteJornadaObjetivo(jornadaTarget, todasLasJornadas.size());

            mostrarJornada(jornadaActual);

            tblJornada.refresh();

            actualizarLabelSimulacion();

            notificarActualizacionTablaPosiciones();

            int siguienteNoSimulada = simulacionLogica.encontrarPrimeraJornadaNoSimulada(todasLasJornadas.size());

            if (siguienteNoSimulada < 1) {
                mostrarCampeonYIniciarNuevaTemporada();
            } else {
                mostrarInfo("Simulación completada",
                    "Se simularon " + jornadasSimuladasCount + " jornada(s) exitosamente.");
            }
        } catch (Exception e) {
            mostrarError("Error", "Error al simular jornadas: " + e.getMessage());
        }
    }

    private void notificarActualizacionTablaPosiciones() {
        // Este método puede ser llamado cuando se actualice la tabla de posiciones
        // Por ahora, la tabla se actualizará cuando el usuario navegue a ella
    }

    @FXML private void irATablaPosiciones() {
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

    @FXML private void irAEquipos() {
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

    private void mostrarCampeonYIniciarNuevaTemporada() {
        BG.execute(() -> {
            try (var tc = new TemporadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                int idTemporada = SelectedTemporada.getId();
                List<EquipoDTO> tabla = tc.obtenerTablaPosiciones(idTemporada, equipos);
                String campeon = tabla.isEmpty() ? "N/A" : tabla.get(0).getNombre();
                javafx.application.Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Temporada finalizada!");
                    alert.setHeaderText("Campeon de la Premier League");
                    alert.setContentText(campeon + " es el campeon de la temporada.");
                    alert.showAndWait();
                    iniciarNuevaTemporada();
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarError("Error", e.getMessage()));
            }
        });
    }

    private void iniciarNuevaTemporada() {
        BG.execute(() -> {
            try (var tc = new TemporadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
                int idActual = SelectedTemporada.getId();
                int[] anios = tc.obtenerAniosTemporada(idActual);
                if (anios == null) return;
                int anioInicio = anios[1];
                int anioFin = anioInicio + 1;
                String nombreNueva = String.format("%02d/%02d", anioInicio % 100, anioFin % 100);
                int idNueva = tc.crearNuevaTemporada(nombreNueva, anioInicio, anioFin);
                if (idNueva <= 0) {
                    javafx.application.Platform.runLater(() -> mostrarError("Error", "No se pudo crear la nueva temporada."));
                    return;
                }
                tc.crearJornadasParaTemporada(idNueva);
                SelectedTemporada.setId(idNueva);
                setTodasLasJornadas(null);
                simulacionLogica.reiniciarParaNuevaTemporada();
                estadisticasManager.resetearEstadisticas();
                javafx.application.Platform.runLater(this::irATablaPosiciones);
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarError("Error", e.getMessage()));
            }
        });
    }
}
