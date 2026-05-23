package com.vitalhybrid.controller;

import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import com.vitalhybrid.service.impl.UserServiceImpl;
import com.vitalhybrid.service.impl.WorkoutServiceImpl;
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
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * HistoryController — listado del historial de sesiones.
 *
 * Pantalla de pura lectura. Carga las sesiones del usuario actual
 * a través de WorkoutService que devuelve DTOs listos para mostrar.
 *
 * Vuelve a usarse MVC clásico ya que la pantalla no tiene complejidad, solo muestra información.
 */
public class HistoryController {

    private static final Logger log = LoggerFactory.getLogger(HistoryController.class);

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private ListView<SessionSummaryDTO> lstSessions;
    @FXML private ComboBox<WorkoutType> cbFilterType;
    @FXML private Label lblCount;
    @FXML private Label lblEmpty;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();
    private final WorkoutService workoutService = new WorkoutServiceImpl();

    /** Lista maestra: todas las sesiones traídas de BD. */
    private final ObservableList<SessionSummaryDTO> masterList =
            FXCollections.observableArrayList();

    /** Lista filtrada que ve el usuario. */
    private FilteredList<SessionSummaryDTO> filteredList;

    /** Para representar "Todos los tipos". */
    private static final WorkoutType ALL_TYPES = null;

    @FXML
    public void initialize() {
        log.info("Inicializando HistoryController");

        configureFilterCombo();
        configureCells();
        bindFilters();
        loadHistory();
    }

    // CONFIGURACIÓN INICIAL
    private void configureFilterCombo() {
        cbFilterType.getItems().add(ALL_TYPES);
        cbFilterType.getItems().addAll(WorkoutType.values());

        cbFilterType.setConverter(new StringConverter<>() {
            @Override
            public String toString(WorkoutType type) {
                if (type == null) return "Todos los tipos";
                return switch (type) {
                    case STRENGTH -> "Fuerza";
                    case RUNNING -> "Running";
                    case MIXED -> "Mixta";
                };
            }
            @Override
            public WorkoutType fromString(String s) { return null; }
        });

        cbFilterType.setValue(ALL_TYPES);
    }

    private void configureCells() {
        lstSessions.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(SessionSummaryDTO dto, boolean empty) {
                super.updateItem(dto, empty);

                if (empty || dto == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                // ── Bloque de texto principal ──
                Label dateLabel = new Label(dto.dateLabel());
                dateLabel.getStyleClass().add("history-cell-date");

                Label fullDateLabel = new Label(dto.fullDateLabel());
                fullDateLabel.getStyleClass().add("history-cell-fulldate");

                Label detailsLabel = new Label(dto.detailsLabel());
                detailsLabel.getStyleClass().add("history-cell-details");

                VBox textBlock = new VBox(2, dateLabel, fullDateLabel, detailsLabel);
                HBox.setHgrow(textBlock, Priority.ALWAYS);

                Label badge = new Label(translateType(dto.type()));
                badge.getStyleClass().add("session-badge");
                switch (dto.type()) {
                    case STRENGTH -> badge.getStyleClass().add("session-badge-strength");
                    case RUNNING -> badge.getStyleClass().add("session-badge-running");
                    case MIXED -> badge.getStyleClass().add("session-badge-mixed");
                }

                HBox row = new HBox(16, textBlock, badge);
                row.setAlignment(Pos.CENTER_LEFT);

                setText(null);
                setGraphic(row);
            }
        });
    }

    private void bindFilters() {
        filteredList = new FilteredList<>(masterList, dto -> true);
        lstSessions.setItems(filteredList);

        cbFilterType.valueProperty().addListener(
                (obs, oldVal, newVal) -> applyFilters());
    }

    private void applyFilters() {
        WorkoutType selectedType = cbFilterType.getValue();

        filteredList.setPredicate(dto ->
                selectedType == ALL_TYPES || dto.type() == selectedType);

        updateCountLabel();
    }

    private void updateCountLabel() {
        int shown = filteredList.size();
        int total = masterList.size();
        if (shown == total) {
            lblCount.setText(total + (total == 1 ? " sesión" : " sesiones"));
        } else {
            lblCount.setText(shown + " de " + total + " sesiones");
        }
    }

    // CARGA DE DATOS

    /**
     * Uso de task: El historial puede crecer mucho (cientos de sesiones a largo plazo),
     * esto es la justificación del Task.
     */
    private void loadHistory() {
        Task<List<SessionSummaryDTO>> task = new Task<>() {
            @Override
            protected List<SessionSummaryDTO> call() {
                Optional<User> userOpt = userService.getCurrentUser();
                if (userOpt.isEmpty()) {
                    return List.of();
                }
                return workoutService.getHistory(userOpt.get().getId());
            }
        };

        task.setOnSucceeded(ev -> {
            List<SessionSummaryDTO> sessions = task.getValue();
            masterList.setAll(sessions);
            updateEmptyHint();
            updateCountLabel();
            log.info("Historial cargado: {} sesiones", sessions.size());
        });

        task.setOnFailed(ev -> {
            log.error("Error cargando historial", task.getException());
            Platform.runLater(() -> lblCount.setText("Error cargando el historial."));
        });

        Thread t = new Thread(task, "load-history");
        t.setDaemon(true);
        t.start();
    }

    private void updateEmptyHint() {
        boolean empty = masterList.isEmpty();
        lblEmpty.setVisible(empty);
        lblEmpty.setManaged(empty);
        lstSessions.setVisible(!empty);
        lstSessions.setManaged(!empty);
    }

    // HANDLERS

    @FXML
    private void handleRefresh() {
        log.debug("Refrescando historial");
        loadHistory();
    }

    // HELPERS

    private String translateType(WorkoutType type) {
        return switch (type) {
            case STRENGTH -> "FUERZA";
            case RUNNING -> "RUNNING";
            case MIXED -> "MIXTA";
        };
    }
}