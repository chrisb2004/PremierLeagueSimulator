package org.example.premierleague.controllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.EstadisticasManager;
import org.example.premierleague.logica.JornadaLogica;
import org.example.premierleague.logica.JornadaSimulacionLogica;

import java.util.Comparator;
import java.util.List;

public class TablaPosicionesController {
    @FXML private BorderPane rootPane;
    @FXML private TableView<EquipoDTO> tblPosiciones;
    @FXML private TableColumn<EquipoDTO, Number> colPosicion;
    @FXML private TableColumn<EquipoDTO, String> colName;
    @FXML private TableColumn<EquipoDTO, Number> colGamesPlayed;
    @FXML private TableColumn<EquipoDTO, Number> colGamesWon;
    @FXML private TableColumn<EquipoDTO, Number> colGamesTied;
    @FXML private TableColumn<EquipoDTO, Number> colGamesLost;
    @FXML private TableColumn<EquipoDTO, Number> colGoalsInFavor;
    @FXML private TableColumn<EquipoDTO, Number> colGoalsAgainst;
    @FXML private TableColumn<EquipoDTO, Number> colGoalDiff;
    @FXML private TableColumn<EquipoDTO, Number> colPts;

    private final ObservableList<EquipoDTO> data = FXCollections.observableArrayList();
    private final EquipoLogica logica = new EquipoLogica(new EquipoDatos("data/equipos.xml"));
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private final JornadaSimulacionLogica simulacionLogica = JornadaSimulacionLogica.getInstancia();

    @FXML
    public void initialize() {
        configurarColumnas();
        cargarYActualizarTabla();
    }

    private void configurarColumnas() {
        // Posición: 1..N según el orden (por puntos, GD, GF)
        colPosicion.setCellValueFactory(cell -> {
            int idx = tblPosiciones.getItems().indexOf(cell.getValue());
            return new ReadOnlyObjectWrapper<Number>(idx + 1);
        });

        // Nombre
        colName.setCellValueFactory(c -> c.getValue().nombreProperty());

        // Partidos jugados - convertir IntegerProperty a ObservableValue<Number>
        colGamesPlayed.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosJugados(), 
                c.getValue().partidosJugadosProperty()));

        // Partidos ganados
        colGamesWon.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosGanados(), 
                c.getValue().partidosGanadosProperty()));

        // Partidos empatados
        colGamesTied.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosEmpatados(), 
                c.getValue().partidosEmpatadosProperty()));

        // Partidos perdidos
        colGamesLost.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosPerdidos(), 
                c.getValue().partidosPerdidosProperty()));

        // Goles a favor
        colGoalsInFavor.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getGolesAFavor(), 
                c.getValue().golesAFavorProperty()));

        // Goles en contra
        colGoalsAgainst.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getGolesEnContra(), 
                c.getValue().golesEnContraProperty()));

        // Diferencia de goles
        colGoalDiff.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getDiferenciaGoles(), 
                c.getValue().diferenciaGolesProperty()));

        // Puntos
        colPts.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPuntos(), 
                c.getValue().puntosProperty()));
    }

    private void cargarYActualizarTabla() {
        try {
            // Cargar equipos base
            List<EquipoDTO> equiposBase = logica.cargarEquipos();
            
            // Obtener equipos con estadísticas del manager
            List<EquipoDTO> equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();
            
            // Si no hay estadísticas inicializadas, inicializarlas
            if (equiposConStats.isEmpty() && !equiposBase.isEmpty()) {
                estadisticasManager.inicializarEstadisticas(equiposBase);
                equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();
                
                // Cargar resultados guardados de jornadas si existen
                // Esto asegura que las estadísticas se actualicen al iniciar la app
                cargarResultadosJornadasGuardados(equiposBase);
            }
            
            // Actualizar datos
            equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();
            data.setAll(equiposConStats);
            
            // Ordenar por: puntos (desc), diferencia de goles (desc), goles a favor (desc)
            data.sort(Comparator
                .comparing((EquipoDTO e) -> e.getPuntos()).reversed()
                .thenComparing((EquipoDTO e) -> e.getDiferenciaGoles()).reversed()
                .thenComparing((EquipoDTO e) -> e.getGolesAFavor()).reversed()
            );
            
            tblPosiciones.setItems(data);
            
        } catch (Exception e) {
            // Si falla, la tabla queda vacía
            data.clear();
        }
    }

    /**
     * Carga los resultados guardados de jornadas y actualiza las estadísticas.
     * Este método se llama al inicializar la tabla de posiciones para asegurar
     * que las estadísticas estén actualizadas incluso si el usuario no visita
     * la vista de jornadas.
     * 
     * Usa las jornadas estáticas de JornadaController si existen, o las genera si no.
     */
    private void cargarResultadosJornadasGuardados(List<EquipoDTO> equipos) {
        try {
            // Verificar que hay exactamente 20 equipos para generar jornadas
            if (equipos.size() != 20) {
                return; // No se pueden generar jornadas sin 20 equipos
            }
            
            // Obtener jornadas estáticas de JornadaController o generarlas
            List<List<org.example.premierleague.dto.PartidoDTO>> todasLasJornadas = 
                obtenerOJenerarJornadas(equipos);
            
            // Cargar resultados guardados y actualizar estadísticas
            simulacionLogica.cargarResultadosGuardados(todasLasJornadas, equipos);
            
        } catch (Exception e) {
            // Silenciosamente ignorar errores al cargar resultados
            // (puede que no haya resultados guardados aún)
        }
    }

    /**
     * Obtiene las jornadas estáticas de JornadaController o las genera si no existen.
     */
    private List<List<org.example.premierleague.dto.PartidoDTO>> obtenerOJenerarJornadas(List<EquipoDTO> equipos) {
        // Intentar obtener las jornadas estáticas de JornadaController
        List<List<org.example.premierleague.dto.PartidoDTO>> jornadas = 
            org.example.premierleague.controllers.JornadaController.getTodasLasJornadas();
        
        if (jornadas != null && !jornadas.isEmpty()) {
            return jornadas;
        }
        
        // Generar jornadas si no existen
        List<List<org.example.premierleague.dto.PartidoDTO>> nuevasJornadas = 
            jornadaLogica.generarJornadas(equipos);
        
        // Guardar en JornadaController para que se compartan
        org.example.premierleague.controllers.JornadaController.setTodasLasJornadas(nuevasJornadas);
        
        return nuevasJornadas;
    }

    @FXML
    private void irAEquipos() {
        try {
            cambiarEscena("equipo-view.fxml", "Gestión de equipos - Premier League");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void irAJornadas() {
        try {
            cambiarEscena("jornada-view.fxml", "Jornadas - Premier League");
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

    /**
     * Método público para actualizar la tabla cuando se simulan jornadas.
     * Puede ser llamado desde otros controladores.
     */
    public void actualizarTabla() {
        cargarYActualizarTabla();
    }
}
