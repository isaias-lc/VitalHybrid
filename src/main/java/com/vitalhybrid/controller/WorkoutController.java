package com.vitalhybrid.controller;

import com.vitalhybrid.domain.enums.WeatherCondition;
import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.*;
import com.vitalhybrid.service.ExerciseService;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.impl.ExerciseServiceImpl;
import com.vitalhybrid.service.impl.UserServiceImpl;
import com.vitalhybrid.service.impl.WorkoutServiceImpl;
import com.vitalhybrid.viewmodel.EntryViewModel;
import com.vitalhybrid.viewmodel.RunningSessionViewModel;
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
import java.util.Locale;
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
    @FXML private VBox runningSection;
    @FXML private TextField tfDistance;
    @FXML private TextField tfHours;
    @FXML private TextField tfMinutes;
    @FXML private TextField tfSeconds;
    @FXML private Label lblPace;
    @FXML private TextField tfHeartRate;
    @FXML private TextField tfElevation;
    @FXML private TextField tfRouteName;
    @FXML private ComboBox<WeatherCondition> cbWeather;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();
    private final ExerciseService exerciseService = new ExerciseServiceImpl();
    private final WorkoutService workoutService = new WorkoutServiceImpl();

    // ── ViewModel  ───────────────────────
    private final WorkoutSessionViewModel viewModel = new WorkoutSessionViewModel();

    private final RunningSessionViewModel runningVm = new RunningSessionViewModel();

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
        initializeRunningPanel();
    }

    /**
     * Configura el panel de running: combos, bindings con el ViewModel
     * y validaciones blandas de entrada (solo dígitos en campos numéricos).
     *
     * Se llama una sola vez desde initialize(). Los bindings que se
     * establecen aquí persisten durante toda la vida del controlador.
     */
    private void initializeRunningPanel() {
        // ── ComboBox de condiciones meteorológicas ─────────────
        cbWeather.getItems().add(null);
        cbWeather.getItems().addAll(WeatherCondition.values());

        // StringConverter para mostrar el label, no el nombre del enum.
        cbWeather.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(WeatherCondition wc) {
                return wc == null ? "Sin especificar" : wc.getLabel();
            }
            @Override
            public WeatherCondition fromString(String s) { return null; }
        });

        // ── Filtros de entrada: solo dígitos en campos numéricos ──
        applyDigitsOnlyFilter(tfHours);
        applyDigitsOnlyFilter(tfMinutes);
        applyDigitsOnlyFilter(tfSeconds);
        applyDigitsOnlyFilter(tfHeartRate);
        applyDigitsOnlyFilter(tfElevation);
        applyDecimalFilter(tfDistance);

        // ── Bindings bidireccionales con el ViewModel ──────────
        var numberConv = new javafx.util.converter.NumberStringConverter(Locale.US);

        javafx.beans.binding.Bindings.bindBidirectional(
                tfDistance.textProperty(),
                runningVm.distanceKmProperty(),
                numberConv);
        javafx.beans.binding.Bindings.bindBidirectional(
                tfHours.textProperty(),
                runningVm.hoursProperty(),
                numberConv);
        javafx.beans.binding.Bindings.bindBidirectional(
                tfMinutes.textProperty(),
                runningVm.minutesProperty(),
                numberConv);
        javafx.beans.binding.Bindings.bindBidirectional(
                tfSeconds.textProperty(),
                runningVm.secondsProperty(),
                numberConv);

        bindOptionalDouble(tfHeartRate, runningVm.avgHeartRateProperty());
        bindOptionalInteger(tfElevation, runningVm.elevationGainMProperty());

        // Ruta y condición meteorológica: binding directo.
        tfRouteName.textProperty().bindBidirectional(runningVm.routeNameProperty());
        cbWeather.valueProperty().bindBidirectional(runningVm.weatherConditionProperty());

        // ── Label de ritmo: binding solo lectura ───────────────
        lblPace.textProperty().bind(runningVm.paceLabelProperty());
    }

    /**
     * Aplica un filtro al TextField para permitir solo dígitos.
     */
    private void applyDigitsOnlyFilter(TextField field) {
        field.setTextFormatter(new javafx.scene.control.TextFormatter<>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));
    }

    /**
     * Filtro para campos decimales: permite dígitos y un único punto.
     */
    private void applyDecimalFilter(TextField field) {
        field.setTextFormatter(new javafx.scene.control.TextFormatter<>(change ->
                change.getControlNewText().matches("\\d*\\.?\\d*") ? change : null));
    }

    private void bindOptionalDouble(TextField field,
                                    javafx.beans.property.ObjectProperty<Double> prop) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isBlank()) {
                prop.set(null);
            } else {
                try {
                    prop.set(Double.parseDouble(newVal));
                } catch (NumberFormatException ignored) {
                    // Texto no parseable: mantenemos el valor anterior
                }
            }
        });
        // Inicialización inversa si la property ya tiene valor
        if (prop.get() != null) field.setText(prop.get().toString());
    }

    private void bindOptionalInteger(TextField field,
                                     javafx.beans.property.ObjectProperty<Integer> prop) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isBlank()) {
                prop.set(null);
            } else {
                try {
                    prop.set(Integer.parseInt(newVal));
                } catch (NumberFormatException ignored) {}
            }
        });
        if (prop.get() != null) field.setText(prop.get().toString());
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
    /**
     * Finaliza la sesión activa, persistiéndola en base de datos.
     *
     * El flujo varía según el tipo de sesión:
     *   STRENGTH: persiste cada ejercicio con sus series
     *   RUNNING:  persiste los datos de cardio
     *   MIXED:    primero ejercicios, después cardio
     *
     * Toda la persistencia ocurre dentro de un único Task para que
     * el usuario perciba "finalizar sesión" como una sola operación.
     */
    @FXML
    private void handleFinish() {
        // ── Validaciones previas ────────────────────────────────
        if (viewModel.startedAtProperty().get() == null) {
            showError("No hay sesión activa para finalizar.");
            return;
        }

        WorkoutType type = viewModel.getSessionType();
        boolean needsExercises = type == WorkoutType.STRENGTH
                || type == WorkoutType.MIXED;
        boolean needsRunning = type == WorkoutType.RUNNING;

        if (needsExercises && viewModel.isEmpty()) {
            showError("Añade al menos un ejercicio antes de finalizar.");
            return;
        }

        if (needsRunning && !runningVm.hasValidData()) {
            showError("Introduce al menos distancia y duración para finalizar.");
            return;
        }

        // En MIXED el running es opcional, pero si el usuario empezó a
        // rellenar datos parciales (distancia sin duración o viceversa)
        // conviene avisar para que no pierda esa información.
        if (type == WorkoutType.MIXED
                && (runningVm.distanceKmProperty().get() > 0
                || runningVm.getDurationSeconds() > 0)
                && !runningVm.hasValidData()) {
            showError("Los datos de cardio están incompletos: revisa distancia y duración.");
            return;
        }

        // ── Construcción del Task de persistencia ───────────────
        Task<Long> task = new Task<>() {
            @Override
            protected Long call() throws Exception {
                // Paso 1: crear la sesión en BD si no existe todavía.
                Long sessionId = viewModel.sessionIdProperty().get();
                if (sessionId == null) {
                    User user = userService.getCurrentUser().orElseThrow(
                            () -> new IllegalStateException("No hay perfil de usuario."));
                    WorkoutSession created = workoutService.startSession(
                            user.getId(), type);
                    sessionId = created.getId();
                }

                // Paso 2: añadir los ejercicios y series (si procede).
                if (needsExercises || type == WorkoutType.MIXED) {
                    for (EntryViewModel entryVm : viewModel.getEntries()) {
                        StrengthEntry entry = entryVm.toEntity();
                        workoutService.addStrengthExercise(sessionId, entry);
                    }
                }

                // Paso 3: añadir los datos de cardio (si procede).
                // En MIXED solo si hasValidData(); en RUNNING ya está validado.
                if (type == WorkoutType.RUNNING
                        || (type == WorkoutType.MIXED && runningVm.hasValidData())) {
                    RunningSession running = runningVm.toEntity();
                    workoutService.addRunningData(sessionId, running);
                }

                // Paso 4: marcar la sesión como completada.
                workoutService.completeSession(sessionId);

                return sessionId;
            }
        };

        task.setOnSucceeded(ev -> {
            log.info("Sesión {} finalizada y persistida", task.getValue());
            resetView();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Sesión guardada");
            alert.setHeaderText(null);
            alert.setContentText("Tu sesión se ha guardado correctamente.");
            alert.showAndWait();
        });

        task.setOnFailed(ev -> {
            Throwable ex = task.getException();
            log.error("Error finalizando sesión", ex);
            showError("Error al guardar la sesión: " + ex.getMessage());
        });

        Thread t = new Thread(task, "finish-session");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Actualiza la visibilidad de todas las secciones de la pantalla
     * en función del estado actual: hay sesión activa o no, y qué
     * tipo es.
     */
    private void updateUiForState() {
        boolean active = viewModel.startedAtProperty().get() != null;
        WorkoutType type = active ? viewModel.getSessionType() : null;

        // Panel de inicio: visible solo cuando NO hay sesión activa
        startPanel.setVisible(!active);
        startPanel.setManaged(!active);

        // Cabecera de sesión activa
        sessionHeader.setVisible(active);
        sessionHeader.setManaged(active);

        // Sección de ejercicios: en STRENGTH y MIXED
        boolean showExercises = type == WorkoutType.STRENGTH
                || type == WorkoutType.MIXED;
        exercisesSection.setVisible(showExercises);
        exercisesSection.setManaged(showExercises);

        // Sección de running: en RUNNING y MIXED
        boolean showRunning = type == WorkoutType.RUNNING
                || type == WorkoutType.MIXED;
        runningSection.setVisible(showRunning);
        runningSection.setManaged(showRunning);

        // Bloque "volumen" en la cabecera: solo si hay fuerza
        // (no tiene sentido mostrar volumen 0 kg en una sesión de running puro)
        if (lblTotalVolume != null && lblTotalVolume.getParent() != null) {
            lblTotalVolume.getParent().setVisible(showExercises);
            lblTotalVolume.getParent().setManaged(showExercises);
        }
    }

    /** Vuelve al estado "sin sesión" tras guardar correctamente. */
    private void resetView() {
        viewModel.startedAtProperty().set(null);
        viewModel.getEntries().clear();
        viewModel.recalculateVolume();
        runningVm.reset();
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
    /*
    private void showSuccess(String message) {
        lblFeedback.setText(message);
        lblFeedback.getStyleClass().removeAll("error", "success");
        lblFeedback.getStyleClass().add("success");
    }*/

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void clearFeedback() {
        lblFeedback.setText("");
        lblFeedback.getStyleClass().removeAll("error", "success");
    }
}