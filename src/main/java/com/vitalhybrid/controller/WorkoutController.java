package com.vitalhybrid.controller;

import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.service.ExerciseService;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.impl.ExerciseServiceImpl;
import com.vitalhybrid.service.impl.UserServiceImpl;
import com.vitalhybrid.service.impl.WorkoutServiceImpl;
import com.vitalhybrid.viewmodel.EntryViewModel;
import com.vitalhybrid.viewmodel.SetViewModel;
import com.vitalhybrid.viewmodel.WorkoutSessionViewModel;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * WorkoutController — registro de sesión de entrenamiento.
 *
 * Primera pantalla del proyecto con MVVM:
 *   - El estado vive en WorkoutSessionViewModel
 *   - El controlador escucha cambios de la ObservableList de
 *     ejercicios y reconstruye la UI dinámicamente
 */
public class WorkoutController {

    private static final Logger log = LoggerFactory.getLogger(WorkoutController.class);
    private static final DateTimeFormatter HOUR_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private VBox startPanel;
    @FXML private HBox sessionHeader;
    @FXML private VBox exercisesSection;
    @FXML private Label lblSessionType;
    @FXML private Label lblStartedAt;
    @FXML private Label lblTotalVolume;
    @FXML private ComboBox<Exercise> cbAddExercise;
    @FXML private VBox entriesContainer;
    @FXML private Label lblFeedback;
    @FXML private Label lblEmptyHint;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();
    private final ExerciseService exerciseService = new ExerciseServiceImpl();
    private final WorkoutService workoutService = new WorkoutServiceImpl();

    // ── ViewModel  ───────────────────────
    private final WorkoutSessionViewModel viewModel = new WorkoutSessionViewModel();

    // Listener reutilizable que dispara recálculo de volumen.
    private final ChangeListener<Object> volumeRecalcListener =
            (obs, oldVal, newVal) -> viewModel.recalculateVolume();

    @FXML
    public void initialize() {
        log.info("Inicializando WorkoutController");

        bindHeader();
        loadAvailableExercises();
        bindEntriesContainer();
        updateUiForState();
    }

    // ════════════════════════════════════════════════════════════
    // BINDINGS
    // ════════════════════════════════════════════════════════════

    /**
     * Conecta el label del volumen al property del ViewModel.
     * Cuando totalVolume cambia, el label se actualiza solo.
     */
    private void bindHeader() {
        lblTotalVolume.textProperty().bind(
                viewModel.totalVolumeProperty().asString("%.0f kg"));

        viewModel.sessionTypeProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                lblSessionType.setText(translateType(newVal));
            }
        });

        viewModel.startedAtProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                lblStartedAt.setText("Iniciada a las " + newVal.format(HOUR_FMT));
            }
        });
    }

    /**
     * Escucha la lista de ejercicios del ViewModel y refleja los
     * cambios.
     */
    private void bindEntriesContainer() {
        viewModel.getEntries().addListener((ListChangeListener<EntryViewModel>) change -> {
            rebuildEntriesUi();
            lblEmptyHint.setVisible(viewModel.isEmpty());
            lblEmptyHint.setManaged(viewModel.isEmpty());
        });
    }

    /**
     * Reconstruye el contenedor visual de ejercicios a partir del
     * estado actual del ViewModel.
     */
    private void rebuildEntriesUi() {
        entriesContainer.getChildren().clear();
        for (EntryViewModel entry : viewModel.getEntries()) {
            entriesContainer.getChildren().add(buildEntryCard(entry));
        }
    }

    /**
     * Construye la tarjeta visual de un ejercicio dentro de la sesión.
     */
    private Node buildEntryCard(EntryViewModel entry) {
        VBox card = new VBox(10);
        card.getStyleClass().add("exercise-card");

        // ── Cabecera de la tarjeta ──
        Label title = new Label(entry.getOrderIndex() + ". " + entry.getExercise().getName());
        title.getStyleClass().add("exercise-card-title");

        Label meta = new Label(
                entry.getExercise().getMuscleGroup().name() + " · "
                        + entry.getExercise().getExerciseType().name());
        meta.getStyleClass().add("exercise-card-meta");

        VBox titleBox = new VBox(2, title, meta);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button btnRemove = new Button("Eliminar");
        btnRemove.getStyleClass().add("icon-button");
        btnRemove.setOnAction(e -> {
            // Antes de eliminar, desuscribir los listeners de sus series.
            for (SetViewModel set : entry.getSets()) {
                unbindSetListeners(set);
            }
            viewModel.removeEntry(entry);
        });

        HBox header = new HBox(12, titleBox, btnRemove);
        header.setAlignment(Pos.CENTER_LEFT);

        // ── Tabla de series ──
        VBox setsTable = buildSetsTable(entry);

        // ── Botón "Añadir serie" ──
        Button btnAddSet = new Button("+ Añadir serie");
        btnAddSet.getStyleClass().addAll("icon-button", "icon-button-add");
        btnAddSet.setOnAction(e -> {
            SetViewModel newSet = entry.addSet();
            attachSetListeners(newSet);
            // Reconstruir solo la tabla de esta tarjeta tras añadir.
            int idx = entriesContainer.getChildren().indexOf(card);
            if (idx >= 0) {
                entriesContainer.getChildren().set(idx, buildEntryCard(entry));
            }
        });

        card.getChildren().addAll(header, setsTable, btnAddSet);
        return card;
    }

    /**
     * Construye la tabla de series de un ejercicio: cabecera + filas.
     */
    private VBox buildSetsTable(EntryViewModel entry) {
        VBox table = new VBox(2);

        // Cabecera de columnas
        HBox headerRow = new HBox(8);
        headerRow.getStyleClass().add("sets-header");
        headerRow.setAlignment(Pos.CENTER_LEFT);
        headerRow.getChildren().addAll(
                makeHeaderLabel("#", 30),
                makeHeaderLabel("REPS", 70),
                makeHeaderLabel("PESO (kg)", 70),
                makeHeaderLabel("CALENT.", 70),
                makeHeaderLabel("HECHA", 60),
                makeFillerLabel()
        );
        table.getChildren().add(headerRow);

        // Filas de cada serie
        for (SetViewModel set : entry.getSets()) {
            table.getChildren().add(buildSetRow(entry, set));
            attachSetListeners(set);
        }

        return table;
    }

    /**
     * Construye una fila de serie con sus campos editables enlazados
     * al SetViewModel correspondiente.
     */
    private HBox buildSetRow(EntryViewModel entry, SetViewModel set) {
        HBox row = new HBox(8);
        row.getStyleClass().add("set-row");
        row.setAlignment(Pos.CENTER_LEFT);

        // Número de serie (no editable)
        Label lblNumber = new Label();
        lblNumber.getStyleClass().add("set-number");
        lblNumber.textProperty().bind(set.setNumberProperty().asString());
        lblNumber.setPrefWidth(30);

        // Reps (TextField numérico)
        TextField txtReps = new TextField();
        txtReps.getStyleClass().add("set-input");
        txtReps.setPromptText("0");
        // Sincronización TextField ↔ Property (bidireccional manual).
        txtReps.setText(set.getReps() == 0 ? "" : String.valueOf(set.getReps()));
        txtReps.textProperty().addListener((obs, oldVal, newVal) -> {
            try {
                set.repsProperty().set(newVal == null || newVal.isEmpty()
                        ? 0 : Integer.parseInt(newVal));
            } catch (NumberFormatException ignored) { /* ignorar valores inválidos en vivo */ }
        });

        // Peso (TextField numérico decimal)
        TextField txtWeight = new TextField();
        txtWeight.getStyleClass().add("set-input");
        txtWeight.setPromptText("0");
        txtWeight.setText(set.getWeight() == 0 ? "" : String.valueOf(set.getWeight()));
        txtWeight.textProperty().addListener((obs, oldVal, newVal) -> {
            try {
                set.weightProperty().set(newVal == null || newVal.isEmpty()
                        ? 0 : Double.parseDouble(newVal.replace(',', '.')));
            } catch (NumberFormatException ignored) {}
        });

        // Checkboxes
        CheckBox chkWarmup = new CheckBox();
        chkWarmup.selectedProperty().bindBidirectional(set.warmupProperty());

        CheckBox chkDone = new CheckBox();
        chkDone.selectedProperty().bindBidirectional(set.completedProperty());

        // Botón eliminar serie
        Button btnRemove = new Button("✕");
        btnRemove.getStyleClass().add("icon-button");
        btnRemove.setOnAction(e -> {
            unbindSetListeners(set);
            entry.removeSet(set);
            viewModel.recalculateVolume();
            // Reconstruir la tarjeta tras eliminar
            rebuildEntriesUi();
        });

        // Anchuras para alinear con la cabecera
        txtReps.setPrefWidth(70);
        txtWeight.setPrefWidth(70);
        wrapWidth(chkWarmup, 70);
        wrapWidth(chkDone, 60);

        Region filler = new Region();
        HBox.setHgrow(filler, Priority.ALWAYS);

        row.getChildren().addAll(lblNumber, txtReps, txtWeight,
                chkWarmup, chkDone, filler, btnRemove);
        return row;
    }

    private void attachSetListeners(SetViewModel set) {
        set.repsProperty().addListener(volumeRecalcListener);
        set.weightProperty().addListener(volumeRecalcListener);
        set.warmupProperty().addListener(volumeRecalcListener);
        set.completedProperty().addListener(volumeRecalcListener);
    }

    private void unbindSetListeners(SetViewModel set) {
        set.repsProperty().removeListener(volumeRecalcListener);
        set.weightProperty().removeListener(volumeRecalcListener);
        set.warmupProperty().removeListener(volumeRecalcListener);
        set.completedProperty().removeListener(volumeRecalcListener);
    }

    // CARGA DEL CATÁLOGO DE EJERCICIOS PARA EL COMBO
    private void loadAvailableExercises() {
        Task<ObservableList<Exercise>> task = new Task<>() {
            @Override
            protected ObservableList<Exercise> call() {
                return FXCollections.observableArrayList(exerciseService.getAll());
            }
        };

        task.setOnSucceeded(ev -> {
            cbAddExercise.setItems(task.getValue());
            cbAddExercise.setConverter(new StringConverter<>() {
                @Override public String toString(Exercise e) {
                    return e == null ? "" : e.getName() + "  ·  " + e.getMuscleGroup().name();
                }
                @Override public Exercise fromString(String s) { return null; }
            });
        });

        Thread t = new Thread(task, "load-catalog-for-workout");
        t.setDaemon(true);
        t.start();
    }


    // HANDLERS DE BOTONES
    @FXML private void handleStartStrength() { startSession(WorkoutType.STRENGTH); }
    @FXML private void handleStartRunning()  { startSession(WorkoutType.RUNNING); }
    @FXML private void handleStartMixed()    { startSession(WorkoutType.MIXED); }

    private void startSession(WorkoutType type) {
        viewModel.startNew(type);
        updateUiForState();
        log.info("Sesión iniciada: tipo={}", type);
    }

    @FXML
    private void handleAddExercise() {
        Exercise selected = cbAddExercise.getValue();
        if (selected == null) {
            showError("Selecciona un ejercicio antes de añadirlo.");
            return;
        }
        clearFeedback();
        viewModel.addExercise(selected);
        cbAddExercise.setValue(null);
    }

    @FXML
    private void handleFinish() {
        if (viewModel.isEmpty()) {
            showError("Añade al menos un ejercicio antes de finalizar.");
            return;
        }

        clearFeedback();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                Optional<User> userOpt = userService.getCurrentUser();
                if (userOpt.isEmpty()) {
                    throw new IllegalStateException(
                            "Crea tu perfil antes de registrar una sesión.");
                }
                Long userId = userOpt.get().getId();

                // 1. Crear la sesión en BD
                var session = workoutService.startSession(userId, viewModel.getSessionType());

                // 2. Añadir cada ejercicio (con sus series en cascada)
                for (EntryViewModel ev : viewModel.getEntries()) {
                    workoutService.addStrengthExercise(session.getId(), ev.toEntity());
                }

                // 3. Marcar como completada (calcula duración automáticamente)
                workoutService.completeSession(session.getId());
                return null;
            }
        };

        task.setOnSucceeded(ev -> {
            log.info("Sesión finalizada y persistida");
            resetView();
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Sesión guardada");
            alert.setHeaderText(null);
            alert.setContentText("Tu sesión se ha guardado correctamente.");
            alert.showAndWait();
        });

        task.setOnFailed(ev -> {
            Throwable error = task.getException();
            String msg = error.getMessage() != null ? error.getMessage() : "Error guardando la sesión.";
            showError(msg);
            log.error("Error finalizando sesión", error);
        });

        Thread t = new Thread(task, "finish-session");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Muestra/oculta los paneles según el estado actual.
     */
    private void updateUiForState() {
        boolean active = viewModel.getStartedAt() != null;

        startPanel.setVisible(!active);
        startPanel.setManaged(!active);

        sessionHeader.setVisible(active);
        sessionHeader.setManaged(active);

        exercisesSection.setVisible(active);
        exercisesSection.setManaged(active);

        lblEmptyHint.setVisible(active && viewModel.isEmpty());
        lblEmptyHint.setManaged(active && viewModel.isEmpty());
    }

    /** Vuelve al estado "sin sesión" tras guardar correctamente. */
    private void resetView() {
        viewModel.startedAtProperty().set(null);
        viewModel.getEntries().clear();
        viewModel.recalculateVolume();
        updateUiForState();
    }

    private String translateType(WorkoutType type) {
        return switch (type) {
            case STRENGTH -> "Fuerza";
            case RUNNING -> "Running";
            case MIXED -> "Mixta";
        };
    }

    private Label makeHeaderLabel(String text, double width) {
        Label l = new Label(text);
        l.getStyleClass().add("sets-header-label");
        l.setPrefWidth(width);
        l.setAlignment(Pos.CENTER);
        return l;
    }

    private Region makeFillerLabel() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private void wrapWidth(Control control, double width) {
        control.setPrefWidth(width);
        HBox.setMargin(control, new Insets(0, 0, 0, 0));
    }

    private void showSuccess(String message) {
        lblFeedback.setText(message);
        lblFeedback.getStyleClass().removeAll("error", "success");
        lblFeedback.getStyleClass().add("success");
    }

    private void showError(String message) {
        Platform.runLater(() -> {
            lblFeedback.setText(message);
            lblFeedback.getStyleClass().removeAll("error", "success");
            lblFeedback.getStyleClass().add("error");
        });
    }

    private void clearFeedback() {
        lblFeedback.setText("");
        lblFeedback.getStyleClass().removeAll("error", "success");
    }
}