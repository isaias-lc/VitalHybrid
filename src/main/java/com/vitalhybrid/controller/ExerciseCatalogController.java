package com.vitalhybrid.controller;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.service.ExerciseService;
import com.vitalhybrid.service.impl.ExerciseServiceImpl;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * ExerciseCatalogController — listado y creación de ejercicios.
 *
 * Estructura:
 *   - Lista lateral con todos los ejercicios
 *   - Filtros: grupo muscular y búsqueda por texto
 *   - Formulario lateral para crear ejercicios personalizados
 */
public class ExerciseCatalogController {

    private static final Logger log =
            LoggerFactory.getLogger(ExerciseCatalogController.class);

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private ListView<Exercise> lstExercises;
    @FXML private ComboBox<MuscleGroup> cbFilterGroup;
    @FXML private TextField txtSearch;
    @FXML private Label lblCount;

    @FXML private TextField txtName;
    @FXML private ComboBox<MuscleGroup> cbGroup;
    @FXML private ComboBox<ExerciseType> cbType;
    @FXML private TextField txtSecondary;
    @FXML private TextArea txtDescription;
    @FXML private Label lblFeedback;

    // ── Dependencias y estado ───────────────────────────────────
    private final ExerciseService exerciseService = new ExerciseServiceImpl();

    /** Lista de todos los ejercicios cargados de BD. */
    private final ObservableList<Exercise> masterList =
            FXCollections.observableArrayList();

    /** Lista filtrada que se muestra en el ListView. */
    private FilteredList<Exercise> filteredList;

    private static final MuscleGroup ALL_GROUPS = null;

    @FXML
    public void initialize() {
        log.info("Inicializando ExerciseCatalogController");

        configureFilterCombo();
        configureFormCombos();
        configureListCells();
        bindFilters();
        loadExercises();
    }

    /**
     * El combo de filtro contiene "Todos" + todos los grupos del enum. Selecciona "Todos" por defecto.
     */
    private void configureFilterCombo() {
        cbFilterGroup.getItems().add(ALL_GROUPS);
        cbFilterGroup.getItems().addAll(MuscleGroup.values());

        // Mostrar "Todos" cuando el valor seleccionado es null
        cbFilterGroup.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(MuscleGroup group) {
                return group == null ? "Todos" : group.name();
            }
            @Override
            public MuscleGroup fromString(String s) {
                return s == null || s.equals("Todos") ? null : MuscleGroup.valueOf(s);
            }
        });

        cbFilterGroup.setValue(ALL_GROUPS);
    }

    private void configureFormCombos() {
        cbGroup.getItems().setAll(MuscleGroup.values());
        cbType.getItems().setAll(ExerciseType.values());
    }

    /**
     * Configura cómo se pinta cada celda del ListView.
     */
    private void configureListCells() {
        lstExercises.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Exercise exercise, boolean empty) {
                super.updateItem(exercise, empty);

                if (empty || exercise == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                // Layout personalizado: nombre arriba, meta + badge abajo
                Label nameLabel = new Label(exercise.getName());
                nameLabel.getStyleClass().add("exercise-cell-name");

                Label metaLabel = new Label(
                        exercise.getMuscleGroup().name()
                                + "  ·  " + exercise.getExerciseType().name());
                metaLabel.getStyleClass().add("exercise-cell-meta");

                VBox textBlock = new VBox(2, nameLabel, metaLabel);
                HBox.setHgrow(textBlock, Priority.ALWAYS);

                Label badge = new Label(exercise.isCustom() ? "PROPIO" : "BASE");
                badge.getStyleClass().add("exercise-cell-badge");
                if (exercise.isCustom()) {
                    badge.getStyleClass().add("exercise-cell-badge-custom");
                }

                HBox row = new HBox(12, textBlock, badge);
                row.setAlignment(Pos.CENTER_LEFT);

                setText(null);
                setGraphic(row);
            }
        });
    }

    /**
     * Cada vez que cambia el combo o el texto, el ListView se refresca solo.
     */
    private void bindFilters() {
        filteredList = new FilteredList<>(masterList, ex -> true);
        lstExercises.setItems(filteredList);

        // Cambios en el combo de grupo
        cbFilterGroup.valueProperty().addListener(
                (obs, oldVal, newVal) -> applyFilters());

        // Cambios en el texto de búsqueda
        txtSearch.textProperty().addListener(
                (obs, oldVal, newVal) -> applyFilters());
    }

    private void applyFilters() {
        MuscleGroup selectedGroup = cbFilterGroup.getValue();
        String searchText = txtSearch.getText() == null
                ? "" : txtSearch.getText().trim().toLowerCase();

        filteredList.setPredicate(exercise -> {
            // Filtro por grupo (si hay alguno seleccionado distinto de "Todos")
            boolean groupMatch = selectedGroup == ALL_GROUPS
                    || exercise.getMuscleGroup() == selectedGroup;

            // Filtro por texto (si hay texto introducido)
            boolean textMatch = searchText.isEmpty()
                    || exercise.getName().toLowerCase().contains(searchText);

            return groupMatch && textMatch;
        });

        updateCountLabel();
    }

    private void updateCountLabel() {
        int shown = filteredList.size();
        int total = masterList.size();
        if (shown == total) {
            lblCount.setText(total + " ejercicios");
        } else {
            lblCount.setText(shown + " de " + total + " ejercicios");
        }
    }

    // ════════════════════════════════════════════════════════════
    // CARGA DE DATOS
    // ════════════════════════════════════════════════════════════

    /**
     * Carga todos los ejercicios desde BD en un hilo de fondo.
     */
    private void loadExercises() {
        Task<List<Exercise>> task = new Task<>() {
            @Override
            protected List<Exercise> call() {
                return exerciseService.getAll();
            }
        };

        task.setOnSucceeded(ev -> {
            masterList.setAll(task.getValue());
            updateCountLabel();
            log.info("Cargados {} ejercicios", task.getValue().size());
        });

        task.setOnFailed(ev -> {
            log.error("Error cargando ejercicios", task.getException());
            showError("No se pudo cargar el catálogo.");
        });

        Thread t = new Thread(task, "load-exercises");
        t.setDaemon(true);
        t.start();
    }

    // ════════════════════════════════════════════════════════════
    // HANDLERS DE BOTONES
    // ════════════════════════════════════════════════════════════

    @FXML
    private void handleClearFilters() {
        cbFilterGroup.setValue(ALL_GROUPS);
        txtSearch.clear();
    }

    @FXML
    private void handleCreate() {
        clearFeedback();

        String name = txtName.getText();
        MuscleGroup group = cbGroup.getValue();
        ExerciseType type = cbType.getValue();
        String description = txtDescription.getText();
        String secondary = txtSecondary.getText();

        Task<Exercise> task = new Task<>() {
            @Override
            protected Exercise call() {
                return exerciseService.createCustom(
                        name, group, type, description, secondary);
            }
        };

        task.setOnSucceeded(ev -> {
            Exercise created = task.getValue();
            masterList.add(created);
            // Re-ordenar la lista por nombre tras añadir
            masterList.sort(java.util.Comparator.comparing(Exercise::getName));
            updateCountLabel();
            clearForm();
            showSuccess("Ejercicio '" + created.getName() + "' creado.");
            log.info("Ejercicio creado: {}", created.getName());
        });

        task.setOnFailed(ev -> {
            Throwable error = task.getException();
            String msg = error.getMessage() != null
                    ? error.getMessage()
                    : "Error al crear el ejercicio.";
            showError(msg);
        });

        Thread t = new Thread(task, "create-exercise");
        t.setDaemon(true);
        t.start();
    }

    // ════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════

    private void clearForm() {
        txtName.clear();
        cbGroup.setValue(null);
        cbType.setValue(null);
        txtSecondary.clear();
        txtDescription.clear();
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
