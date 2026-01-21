package org.example.premierleague.controllers;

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

import java.util.Comparator;

public class TablaPosicionesController {
    @FXML private BorderPane rootPane;
    @FXML private TableView<EquipoDTO> tblPosiciones;
    @FXML private TableColumn<EquipoDTO, Number> colPosicion;
    @FXML private TableColumn<EquipoDTO, String> colName;

    private final ObservableList<EquipoDTO> data = FXCollections.observableArrayList();
    private final EquipoLogica logica = new EquipoLogica(new EquipoDatos("data/equipos.xml"));

    @FXML
    public void initialize() {
        // Nombre
        colName.setCellValueFactory(c -> c.getValue().nombreProperty());

        // Posición: 1..N según el orden (alfabético por nombre)
        colPosicion.setCellValueFactory(cell -> {
            int idx = tblPosiciones.getItems().indexOf(cell.getValue());
            return new ReadOnlyObjectWrapper<>(idx + 1);
        });

        cargarOrdenado();
        tblPosiciones.setItems(data);
    }

    private void cargarOrdenado() {
        try {
            data.setAll(logica.cargarEquipos());
            data.sort(Comparator.comparing(
                    e -> e.getNombre() == null ? "" : e.getNombre().trim().toLowerCase()
            ));
        } catch (Exception e) {
            // En este controlador mantenemos simple: si falla, la tabla queda vacía
            data.clear();
        }
    }

    @FXML
    private void irAEquipos() {
        try {
            cambiarEscena("equipo-view.fxml", "Gestión de equipos - Premier League");
        } catch (Exception e) {
            // Mostrar un alerta simple si falla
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
}
