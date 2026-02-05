package org.example.premierleague.controllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;

import javafx.stage.Stage;

import org.example.premierleague.datos.EquipoDatos;
import org.example.premierleague.datos.TemporadaDatos;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.dto.TemporadaDTO;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.SelectedTemporada;

import java.util.Comparator;
import java.util.List;

public class TablaPosicionesController {

    @FXML private BorderPane rootPane;
    @FXML private ComboBox<TemporadaDTO> comboTemporadas;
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
    private final TemporadaDatos temporadaDatos = new TemporadaDatos();

    @FXML
    public void initialize() {
        configurarColumnas();
        cargarComboTemporadas();
        cargarYActualizarTabla();
    }

    private void cargarComboTemporadas() {
        List<TemporadaDTO> temporadas = temporadaDatos.listarTemporadas();
        comboTemporadas.getItems().setAll(temporadas);
        if (!temporadas.isEmpty()) {
            comboTemporadas.getSelectionModel().selectFirst();
            SelectedTemporada.setId(comboTemporadas.getValue().getIdTemporada());
        }
    }

    @FXML
    private void onTemporadaChanged() {
        TemporadaDTO sel = comboTemporadas.getValue();
        if (sel != null) {
            SelectedTemporada.setId(sel.getIdTemporada());
            cargarYActualizarTabla();
        }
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
            if (equiposBase.isEmpty()) {
                data.clear();
                tblPosiciones.setItems(data);
                return;
            }

            int idTemporada = SelectedTemporada.getId();
            if (idTemporada <= 0 && !comboTemporadas.getItems().isEmpty()) {
                TemporadaDTO first = comboTemporadas.getItems().get(0);
                idTemporada = first.getIdTemporada();
                SelectedTemporada.setId(idTemporada);
            }

            List<EquipoDTO> equiposConStats = temporadaDatos.obtenerTablaPosiciones(idTemporada, equiposBase);
            data.setAll(equiposConStats);
            tblPosiciones.setItems(data);
        } catch (Exception e) {
            data.clear();
        }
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
