package com.vitalhybrid.controller;

import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.service.ExerciseService;
import com.vitalhybrid.service.StatisticsService;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;
import com.vitalhybrid.service.impl.ExerciseServiceImpl;
import com.vitalhybrid.service.impl.StatisticsServiceImpl;
import com.vitalhybrid.service.impl.UserServiceImpl;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * StatisticsController — pantalla de métricas y progresión.
 *
 * Tres bloques visuales:
 *   1. Tarjetas de métricas semanales (sesiones, volumen, distancia)
 *   2. Gráfico de progresión de un ejercicio seleccionable
 *   3. Récord personal del ejercicio seleccionado

 * Patrón de carga:
 *   - Las métricas semanales se cargan UNA vez al entrar
 *   - El gráfico y el récord se recargan cuando el usuario
 *     selecciona un ejercicio distinto en el combo
 */
public class StatisticsController {

    private static final Logger log = LoggerFactory.getLogger(StatisticsController.class);
    private static final DateTimeFormatter SHORT_DATE_FMT =
            DateTimeFormatter.ofPattern("d MMM");

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private Label lblWeekSessions;
    @FXML private Label lblWeekSessionsDetail;
    @FXML private Label lblWeekVolume;
    @FXML private Label lblWeekDistance;

    @FXML private ComboBox<Exercise> cbExercise;
    @FXML private LineChart<String, Number> progressChart;
    @FXML private Label lblChartEmpty;

    @FXML private Label lblPr;
    @FXML private Label lblPrDetail;
    @FXML private Label lblPrHint;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();
    private final ExerciseService exerciseService = new ExerciseServiceImpl();
    private final StatisticsService statsService = new StatisticsServiceImpl();

    // ── Estado ──────────────────────────────────────────────────
    private Long currentUserId;

    @FXML
    public void initialize() {
        log.info("Inicializando StatisticsController");

        // Comprobar que hay perfil; si no, mostrar valores vacíos
        Optional<User> userOpt = userService.getCurrentUser();
        if (userOpt.isEmpty()) {
            showNoProfileHint();
            return;
        }
        currentUserId = userOpt.get().getId();

        configureExerciseCombo();
        loadWeeklyStats();
        loadExercisesList();
    }

    // CONFIGURACIÓN

    private void configureExerciseCombo() {
        cbExercise.setConverter(new StringConverter<>() {
            @Override
            public String toString(Exercise ex) {
                return ex == null ? "" : ex.getName();
            }
            @Override
            public Exercise fromString(String s) { return null; }
        });

        // Cargar progresión cuando el usuario selecciona un ejercicio
        cbExercise.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadProgressFor(newVal);
                loadPersonalRecordFor(newVal);
            }
        });
    }

    // CARGAS DE DATOS

    /**
     * Carga las métricas de la semana en curso.
     * Operación en Task para no bloquear la UI.
     */
    private void loadWeeklyStats() {
        Task<WeeklyStatsDTO> task = new Task<>() {
            @Override
            protected WeeklyStatsDTO call() {
                return statsService.getCurrentWeekStats(currentUserId);
            }
        };

        task.setOnSucceeded(ev -> {
            WeeklyStatsDTO stats = task.getValue();
            updateWeeklyCards(stats);
            log.info("Métricas semanales cargadas: {} sesiones", stats.totalSessions());
        });

        task.setOnFailed(ev -> {
            log.error("Error cargando métricas semanales", task.getException());
            Platform.runLater(this::showWeeklyError);
        });

        Thread t = new Thread(task, "load-weekly-stats");
        t.setDaemon(true);
        t.start();
    }

    private void updateWeeklyCards(WeeklyStatsDTO stats) {
        lblWeekSessions.setText(String.valueOf(stats.totalSessions()));
        lblWeekSessionsDetail.setText(String.format(
                "%d de fuerza · %d de cardio",
                stats.strengthSessions(), stats.runningSessions()));

        lblWeekVolume.setText(String.format("%.0f", stats.totalVolume()));
        lblWeekDistance.setText(String.format("%.1f", stats.totalDistanceKm()));
    }

    private void showWeeklyError() {
        lblWeekSessions.setText("—");
        lblWeekVolume.setText("—");
        lblWeekDistance.setText("—");
        lblWeekSessionsDetail.setText("Error cargando datos");
    }

    /**
     * Carga la lista de ejercicios para poblar el combo.
     * Como ya está en Catálogo, aprovechamos el mismo servicio.
     */
    private void loadExercisesList() {
        Task<ObservableList<Exercise>> task = new Task<>() {
            @Override
            protected ObservableList<Exercise> call() {
                return FXCollections.observableArrayList(exerciseService.getAll());
            }
        };

        task.setOnSucceeded(ev -> cbExercise.setItems(task.getValue()));

        Thread t = new Thread(task, "load-exercises-for-stats");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Carga la progresión del ejercicio seleccionado y la dibuja.
     */
    private void loadProgressFor(Exercise exercise) {
        Task<ExerciseProgressDTO> task = new Task<>() {
            @Override
            protected ExerciseProgressDTO call() {
                return statsService.getExerciseProgress(exercise.getId(), currentUserId);
            }
        };

        task.setOnSucceeded(ev -> {
            ExerciseProgressDTO progress = task.getValue();
            updateChart(progress);
        });

        task.setOnFailed(ev -> log.error("Error cargando progresión",
                task.getException()));

        Thread t = new Thread(task, "load-progress");
        t.setDaemon(true);
        t.start();
    }

    private void updateChart(ExerciseProgressDTO progress) {
        progressChart.getData().clear();

        if (progress.points().isEmpty()) {
            lblChartEmpty.setText("Aún no hay datos de '"
                    + progress.exerciseName()
                    + "'. Registra una sesión con este ejercicio.");
            lblChartEmpty.setVisible(true);
            progressChart.setVisible(false);
            return;
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(progress.exerciseName());

        for (ExerciseProgressDTO.ProgressPoint point : progress.points()) {
            String dateLabel = point.date().format(SHORT_DATE_FMT);
            series.getData().add(new XYChart.Data<>(dateLabel,
                    point.estimatedOneRepMax()));
        }

        progressChart.getData().add(series);
        progressChart.setVisible(true);
        lblChartEmpty.setVisible(false);
    }

    /**
     * Carga y muestra el récord personal del ejercicio seleccionado.
     */
    private void loadPersonalRecordFor(Exercise exercise) {
        Task<Double> task = new Task<>() {
            @Override
            protected Double call() {
                return statsService.getPersonalRecord(exercise.getId(), currentUserId);
            }
        };

        task.setOnSucceeded(ev -> {
            double pr = task.getValue();
            if (pr <= 0) {
                lblPr.setText("—");
                lblPrDetail.setText("Sin datos suficientes");
            } else {
                lblPr.setText(String.format("%.1f kg", pr));
                lblPrDetail.setText("en " + exercise.getName());
            }
            lblPrHint.setVisible(false);
            lblPrHint.setManaged(false);
        });

        task.setOnFailed(ev -> log.error("Error cargando récord personal",
                task.getException()));

        Thread t = new Thread(task, "load-pr");
        t.setDaemon(true);
        t.start();
    }

    // ESTADOS DE EXCEPCIÓN

    /**
     * Si no hay perfil creado, mostrar mensaje informativo en todas
     * las áreas en lugar de intentar cargar datos.
     */
    private void showNoProfileHint() {
        lblWeekSessions.setText("—");
        lblWeekVolume.setText("—");
        lblWeekDistance.setText("—");
        lblWeekSessionsDetail.setText("Crea tu perfil primero");
        lblPr.setText("—");
        lblPrDetail.setText("Sin perfil");
        lblPrHint.setText("Crea tu perfil para empezar a registrar sesiones.");
        lblChartEmpty.setText("Crea tu perfil para empezar a ver tus estadísticas.");
        cbExercise.setDisable(true);
    }
}