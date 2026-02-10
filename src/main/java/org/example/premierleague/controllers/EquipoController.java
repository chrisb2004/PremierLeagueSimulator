package org.example.premierleague.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import javafx.stage.Stage;

import org.example.premierleague.client.ClientConfig;
import org.example.premierleague.client.TemporadaServiceClient;
import org.example.premierleague.dto.EquipoDTO;
import org.example.premierleague.logica.EquipoLogica;
import org.example.premierleague.logica.SelectedTemporada;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EquipoController {

    @FXML private BorderPane rootPane;
    @FXML private TableView<EquipoDTO> tblTeams;
    @FXML private TableColumn<EquipoDTO, Number> colId;
    @FXML private TableColumn<EquipoDTO, String> colName;
    @FXML private TableColumn<EquipoDTO, String> colCity;
    @FXML private TableColumn<EquipoDTO, String> colStadium;
    @FXML private TableColumn<EquipoDTO, Number> colFounded;

    @FXML private TextField txtSearch;
    @FXML private Label lblCount;
    @FXML private Label lblMode;

    @FXML private TextField txtId;
    @FXML private TextField txtName;
    @FXML private TextField txtCity;
    @FXML private TextField txtStadium;
    @FXML private TextField txtFoundedYear;

    private final ObservableList<EquipoDTO> data = FXCollections.observableArrayList();
    private final EquipoLogica logica = new EquipoLogica();
    private FilteredList<EquipoDTO> filtrados;
    private static final ExecutorService BG = Executors.newCachedThreadPool();

    private enum Mode { NUEVO, EDICION }
    private Mode mode = Mode.NUEVO;

    @FXML public void initialize() {
        colId.setCellValueFactory(c -> c.getValue().idEquipoProperty());
        colName.setCellValueFactory(c -> c.getValue().nombreProperty());
        colCity.setCellValueFactory(c -> c.getValue().ciudadProperty());
        colStadium.setCellValueFactory(c -> c.getValue().estadioProperty());
        colFounded.setCellValueFactory(c -> c.getValue().anioFundacionProperty());

        filtrados = new FilteredList<>(data, e -> true);
        SortedList<EquipoDTO> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tblTeams.comparatorProperty());
        tblTeams.setItems(ordenados);

        manejarSeleccionTabla();

        cargarEquipos();
        setMode(Mode.NUEVO);
        actualizarContador();
    }

    private void cargarEquipos() {
        BG.execute(() -> {
            try {
                var lista = logica.cargarEquipos();
                javafx.application.Platform.runLater(() -> {
                    data.setAll(lista);
                    actualizarContador();
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarErrorUsuario("Error al cargar equipos", e));
            }
        });
    }

    private void construirDatosFormulario(EquipoDTO equipo) {
        txtId.setText(String.valueOf(equipo.getIdEquipo()));
        txtName.setText(equipo.getNombre());
        txtCity.setText(equipo.getCiudad());
        txtStadium.setText(equipo.getEstadio());
        txtFoundedYear.setText(String.valueOf(equipo.getAnioFundacion()));
    }

    private void limpiarFormulario() {
        txtId.clear();
        txtName.clear();
        txtCity.clear();
        txtStadium.clear();
        txtFoundedYear.clear();
    }

    private void setMode(Mode mode) {
        this.mode = mode;
        lblMode.setText(mode == Mode.NUEVO ? "Modo: Nuevo" : "Modo: Edición");
    }

    @FXML private void buscar() {
        String cadenaBusqueda = txtSearch.getText() == null ? "" : txtSearch.getText().toLowerCase().trim();

        filtrados.setPredicate(e -> {
            if (cadenaBusqueda.isEmpty()) {
                return true;
            }
            return e.getNombre().toLowerCase().contains(cadenaBusqueda)
                    || e.getCiudad().toLowerCase().contains(cadenaBusqueda)
                    || e.getEstadio().toLowerCase().contains(cadenaBusqueda);
        });

        actualizarContador();
    }

    @FXML private void refrescar() {
        txtSearch.clear();
        filtrados.setPredicate(e -> true);
        actualizarContador();
    }

    @FXML private void crear() {
        setMode(Mode.NUEVO);
        tblTeams.getSelectionModel().clearSelection();
        limpiarFormulario();
        txtName.requestFocus();
    }

    @FXML private void guardar() {
        if (mode != Mode.NUEVO) return;
        String error = validarFormulario();
        if (error != null) {
            mostrarErrorValidacion("Error de validacion", error);
            return;
        }
        String nombreIngresado = txtName.getText().trim();
        String estadioIngresado = txtStadium.getText().trim();
        boolean nombreDuplicado = logica.existeEquipoConNombre(data, nombreIngresado, null);
        boolean estadioDuplicado = logica.existeEquipoConEstadio(data, estadioIngresado, null);
        if (nombreDuplicado || estadioDuplicado) {
            StringBuilder mensaje = new StringBuilder();
            if (nombreDuplicado && estadioDuplicado) {
                mensaje.append("Ya existe un equipo con el nombre y con el estadio indicados.");
            } else if (nombreDuplicado) {
                mensaje.append("Ya existe un equipo con el nombre: \"").append(nombreIngresado).append("\"");
            } else {
                mensaje.append("Ya existe un equipo con el estadio: \"").append(estadioIngresado).append("\"");
            }
            mostrarErrorDuplicado("Duplicado", mensaje.toString());
            return;
        }
        if (data.size() >= 20) {
            mostrarErrorValidacion("Limite alcanzado", "El maximo de equipos es 20.");
            return;
        }
        int idTemporada = obtenerIdTemporadaActual();
        if (idTemporada <= 0) {
            mostrarErrorValidacion("Error", "No hay temporada seleccionada. Vaya a Tabla de Posiciones primero.");
            return;
        }
        BG.execute(() -> {
            try {
                if (logica.hayPartidosJugadosEnTemporadaActual()) {
                    javafx.application.Platform.runLater(() ->
                        mostrarErrorValidacion("No permitido", "No se pueden agregar equipos porque ya hay partidos jugados en la temporada actual."));
                    return;
                }
                EquipoDTO nuevoEquipo = new EquipoDTO();
                nuevoEquipo.setNombre(nombreIngresado);
                nuevoEquipo.setCiudad(txtCity.getText().trim());
                nuevoEquipo.setEstadio(estadioIngresado);
                nuevoEquipo.setAnioFundacion(Integer.parseInt(txtFoundedYear.getText().trim()));
                int id = logica.crearEquipo(nuevoEquipo, idTemporada);
                javafx.application.Platform.runLater(() -> {
                    nuevoEquipo.setIdEquipo(id);
                    data.add(nuevoEquipo);
                    actualizarContador();
                    tblTeams.getSelectionModel().select(nuevoEquipo);
                    setMode(Mode.EDICION);
                    construirDatosFormulario(nuevoEquipo);
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarErrorUsuario("Error al guardar", e));
            }
        });
    }

    private int obtenerIdTemporadaActual() {
        int id = SelectedTemporada.getId();
        if (id > 0) return id;
        try (var tc = new TemporadaServiceClient(ClientConfig.getHost(), ClientConfig.getPort())) {
            var t = tc.listar();
            if (!t.isEmpty()) {
                id = t.get(0).getIdTemporada();
                SelectedTemporada.setId(id);
                return id;
            }
        } catch (Exception ignored) {}
        return 0;
    }

    @FXML private void actualizar() {
        if (mode != Mode.EDICION) return;
        EquipoDTO seleccionado = tblTeams.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarErrorValidacion("Error", "Debe seleccionar un equipo para actualizar");
            return;
        }
        String error = validarFormulario();
        if (error != null) {
            mostrarErrorValidacion("Error de validacion", error);
            return;
        }
        String nombreIngresado = txtName.getText().trim();
        String estadioIngresado = txtStadium.getText().trim();
        boolean nombreDuplicado = logica.existeEquipoConNombre(data, nombreIngresado, seleccionado);
        boolean estadioDuplicado = logica.existeEquipoConEstadio(data, estadioIngresado, seleccionado);
        if (nombreDuplicado || estadioDuplicado) {
            String m = nombreDuplicado && estadioDuplicado ? "Nombre y estadio duplicados" : (nombreDuplicado ? "Nombre duplicado" : "Estadio duplicado");
            mostrarErrorDuplicado("Duplicado", m);
            return;
        }
        seleccionado.setNombre(nombreIngresado);
        seleccionado.setCiudad(txtCity.getText().trim());
        seleccionado.setEstadio(estadioIngresado);
        seleccionado.setAnioFundacion(Integer.parseInt(txtFoundedYear.getText().trim()));
        BG.execute(() -> {
            try {
                logica.actualizarEquipo(seleccionado);
                javafx.application.Platform.runLater(() -> {
                    tblTeams.refresh();
                    setMode(Mode.NUEVO);
                    tblTeams.getSelectionModel().clearSelection();
                    limpiarFormulario();
                    actualizarContador();
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarErrorUsuario("Error al actualizar", e));
            }
        });
    }

    private void manejarSeleccionTabla() {
        tblTeams.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, equipo) -> {
                    if(equipo != null){
                        setMode(Mode.EDICION);
                        construirDatosFormulario(equipo);
                    }
                }
        );
    }

    @FXML private void limpiar() {
        limpiarFormulario();
    }

    @FXML private void eliminar() {
        EquipoDTO seleccionado = tblTeams.getSelectionModel().getSelectedItem();
        if (seleccionado == null) return;
        int idTemporada = obtenerIdTemporadaActual();
        if (idTemporada <= 0) {
            mostrarErrorValidacion("Error", "No hay temporada seleccionada.");
            return;
        }
        BG.execute(() -> {
            try {
                if (logica.equipoTienePartidosJugadosEnTemporadaActual(seleccionado.getIdEquipo())) {
                    javafx.application.Platform.runLater(() ->
                        mostrarErrorValidacion("No permitido", "No se puede eliminar el equipo porque ya ha jugado partidos en la temporada actual."));
                    return;
                }
                logica.eliminarEquipo(seleccionado.getIdEquipo(), idTemporada);
                javafx.application.Platform.runLater(() -> {
                    data.remove(seleccionado);
                    tblTeams.getSelectionModel().clearSelection();
                    limpiarFormulario();
                    setMode(Mode.NUEVO);
                    actualizarContador();
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> mostrarErrorUsuario("Error al eliminar", e));
            }
        });
    }

    private void actualizarContador() {
        lblCount.setText(filtrados.size() + " equipos");
    }

    private String validarFormulario() {
        if (txtName.getText() == null || txtName.getText().trim().length() < 3) {
            return "Nombre inválido";
        }

        if (txtCity.getText() == null || txtCity.getText().trim().length() < 2) {
            return "Ciudad inválida";
        }

        if (txtStadium.getText() == null || txtStadium.getText().trim().length() < 3) {
            return "Estadio inválido";
        }

        try {
            int anio = Integer.parseInt(txtFoundedYear.getText().trim());
            if (anio < 1800 || anio > 2100) return "Año inválido";
        } catch (Exception e) {
            return "Año inválido";
        }

        return null;
    }

    private void mostrarErrorUsuario(String titulo, Exception e) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText("Ocurrió un problema");
        alerta.setContentText(e.getMessage() != null ? e.getMessage() : "Error inesperado. Contacte al administrador");

        TextArea detalle = new TextArea();
        detalle.setEditable(false);
        detalle.setWrapText(true);

        StringBuilder sb = new StringBuilder();
        sb.append(e.toString()).append("\n\n");

        for(StackTraceElement ste : e.getStackTrace()) {
            sb.append("en: ").append(ste.toString()).append("\n");
        }
        detalle.setText(sb.toString());

        TitledPane tp = new TitledPane("Detalle técnico", detalle);
        tp.setExpanded(false);

        VBox contenido = new VBox(10, new Label("Se encontró un error. Por favor, verifique el detalle técnico a continuación"), tp);
        contenido.setMaxWidth(Double.MAX_VALUE);

        alerta.getDialogPane().setExpandableContent(contenido);
        alerta.getDialogPane().setExpanded(false);

        alerta.showAndWait();
    }

    private void mostrarErrorDuplicado(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText("Equipo duplicado detectado");
        alerta.setContentText(mensaje);
        alerta.showAndWait();
        // El usuario puede corregir el error después de presionar "Ok"
    }

    private void mostrarErrorValidacion(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.WARNING);
        alerta.setTitle(titulo);
        alerta.setHeaderText("Datos inválidos");
        alerta.setContentText(mensaje);
        alerta.showAndWait();
        // El usuario puede corregir el error después de presionar "Ok"
    }

    @FXML private void irATablaPosiciones() {
        try {
            cambiarEscena("tablaPosiciones-view.fxml", "Tabla de Posiciones - Premier League");
        } catch (Exception e) {
            mostrarErrorUsuario("Error al abrir tabla de posiciones", e);
        }
    }

    @FXML private void irAJornadas() {
        try {
            cambiarEscena("jornada-view.fxml", "Jornadas - Premier League");
        } catch (Exception e) {
            mostrarErrorUsuario("Error al abrir jornadas", e);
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
