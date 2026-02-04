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
    private final EquipoLogica logica = new EquipoLogica();
    private final EstadisticasManager estadisticasManager = EstadisticasManager.getInstancia();
    private final JornadaLogica jornadaLogica = new JornadaLogica();
    private final JornadaSimulacionLogica simulacionLogica = JornadaSimulacionLogica.getInstancia();

    @FXML
    public void initialize() {
        configurarColumnas();
        cargarYActualizarTabla();
    }

    private void configurarColumnas() {
        colPosicion.setCellValueFactory(cell -> {
            int idx = tblPosiciones.getItems().indexOf(cell.getValue());
            return new ReadOnlyObjectWrapper<Number>(idx + 1);
        });

        colName.setCellValueFactory(c -> c.getValue().nombreProperty());

        colGamesPlayed.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosJugados(), 
                c.getValue().partidosJugadosProperty()));

        colGamesWon.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosGanados(), 
                c.getValue().partidosGanadosProperty()));

        colGamesTied.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosEmpatados(), 
                c.getValue().partidosEmpatadosProperty()));

        colGamesLost.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPartidosPerdidos(), 
                c.getValue().partidosPerdidosProperty()));

        colGoalsInFavor.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getGolesAFavor(), 
                c.getValue().golesAFavorProperty()));

        colGoalsAgainst.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getGolesEnContra(), 
                c.getValue().golesEnContraProperty()));

        colGoalDiff.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getDiferenciaGoles(), 
                c.getValue().diferenciaGolesProperty()));

        colPts.setCellValueFactory(c -> 
            Bindings.createObjectBinding(() -> (Number)c.getValue().getPuntos(), 
                c.getValue().puntosProperty()));
    }

    private void cargarYActualizarTabla() {
        try {
            List<EquipoDTO> equiposBase = logica.cargarEquipos();
            List<EquipoDTO> equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();

            if (equiposConStats.isEmpty() && !equiposBase.isEmpty()) {
                estadisticasManager.inicializarEstadisticas(equiposBase);
                equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();

                cargarResultadosJornadasGuardados(equiposBase);
            }

            equiposConStats = estadisticasManager.obtenerEquiposConEstadisticas();
            data.setAll(equiposConStats);

            data.sort(Comparator
                .comparing((EquipoDTO e) -> e.getPuntos()).reversed()
                .thenComparing((EquipoDTO e) -> e.getDiferenciaGoles()).reversed()
                .thenComparing((EquipoDTO e) -> e.getGolesAFavor()).reversed()
            );
            
            tblPosiciones.setItems(data);
            
        } catch (Exception e) {
            data.clear();
        }
    }

    private void cargarResultadosJornadasGuardados(List<EquipoDTO> equipos) {
        try {
            if (equipos.size() != 20) {
                return;
            }

            List<List<org.example.premierleague.dto.PartidoDTO>> todasLasJornadas = 
                obtenerOJenerarJornadas(equipos);

            simulacionLogica.cargarResultadosGuardados(todasLasJornadas, equipos);
            
        } catch (Exception e) {}
    }

    private List<List<org.example.premierleague.dto.PartidoDTO>> obtenerOJenerarJornadas(List<EquipoDTO> equipos) {
        List<List<org.example.premierleague.dto.PartidoDTO>> jornadas = 
            org.example.premierleague.controllers.JornadaController.getTodasLasJornadas();
        
        if (jornadas != null && !jornadas.isEmpty()) {
            return jornadas;
        }

        List<List<org.example.premierleague.dto.PartidoDTO>> nuevasJornadas = 
            jornadaLogica.generarJornadas(equipos);

        org.example.premierleague.controllers.JornadaController.setTodasLasJornadas(nuevasJornadas);
        
        return nuevasJornadas;
    }

    @FXML private void irAEquipos() {
        try {
            cambiarEscena("equipo-view.fxml", "Gestión de equipos - Premier League");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML private void irAJornadas() {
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

    public void actualizarTabla() {
        cargarYActualizarTabla();
    }
}
