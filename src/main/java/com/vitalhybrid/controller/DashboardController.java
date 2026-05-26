package com.vitalhybrid.controller;

import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import com.vitalhybrid.service.impl.UserServiceImpl;
import com.vitalhybrid.service.impl.WorkoutServiceImpl;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * DashboardController — pantalla de bienvenida al arrancar la aplicación.
 *
 * Muestra:
 *   - Saludo personalizado con el nombre del usuario y la fecha actual
 *   - Resumen de la última sesión registrada
 *
 * Gestiona cuatro estados alternativos según el contexto:
 *   1. Sin perfil          → bloque de bienvenida
 *   2. Sin sesiones        → mensaje invitando a entrenar
 *   3. Con sesiones        → tarjeta con la última sesión
 */
public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private static final Locale ES = new Locale("es", "ES");
    private static final DateTimeFormatter LONG_DATE_FMT =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ES);

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private VBox greetingBox;
    @FXML private Label lblGreeting;
    @FXML private Label lblDate;

    @FXML private VBox welcomeBox;

    @FXML private VBox lastSessionBox;
    @FXML private Label lblLastSessionRelative;
    @FXML private Label lblLastSessionDate;
    @FXML private Label lblLastSessionDetails;

    @FXML private VBox noSessionsBox;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();
    private final WorkoutService workoutService = new WorkoutServiceImpl();

    @FXML
    public void initialize() {
        log.info("Inicializando DashboardController");

        Optional<User> userOpt = userService.getCurrentUser();
        if (userOpt.isEmpty()) {
            showNoProfile();
            return;
        }

        // Saludo personalizado y fecha
        User user = userOpt.get();
        showGreeting(user);

        // Carga de la última sesión en segundo plano
        loadLastSession(user.getId());
    }

    // ════════════════════════════════════════════════════════════
    // ESTADO 1 — SIN PERFIL
    // ════════════════════════════════════════════════════════════

    /**
     * Configura la UI cuando no existe perfil de usuario:
     * oculta saludo y sesión, muestra solo bienvenida.
     */
    private void showNoProfile() {
        greetingBox.setVisible(false);
        greetingBox.setManaged(false);

        welcomeBox.setVisible(true);
        welcomeBox.setManaged(true);

        lastSessionBox.setVisible(false);
        lastSessionBox.setManaged(false);

        noSessionsBox.setVisible(false);
        noSessionsBox.setManaged(false);
    }

    // ════════════════════════════════════════════════════════════
    // SALUDO PERSONALIZADO
    // ════════════════════════════════════════════════════════════

    /**
     * Construye y muestra el saludo personalizado con la fecha actual.
     * El saludo cambia según la hora del día.
     */
    private void showGreeting(User user) {
        String timeBasedGreeting = buildTimeBasedGreeting();
        lblGreeting.setText(timeBasedGreeting + ", " + user.getName());

        // Fecha en formato amigable: "Hoy es lunes, 25 de mayo de 2026"
        LocalDate today = LocalDate.now();
        String dayName = today.getDayOfWeek().getDisplayName(TextStyle.FULL, ES);
        String dateFormatted = today.format(LONG_DATE_FMT);
        lblDate.setText("Hoy es " + dayName + ", " + dateFormatted);
    }

    /**
     * Devuelve el saludo según la hora del día.
     */
    private String buildTimeBasedGreeting() {
        int hour = LocalDateTime.now().getHour();
        if (hour >= 6 && hour < 13) return "Buenos días";
        if (hour >= 13 && hour < 21) return "Buenas tardes";
        return "Buenas noches";
    }

    // ════════════════════════════════════════════════════════════
    // CARGA DE LA ÚLTIMA SESIÓN
    // ════════════════════════════════════════════════════════════

    /**
     * Carga la lista completa de sesiones del usuario y muestra
     * la primera (la más reciente, ya que vienen ordenadas desc).
     */
    private void loadLastSession(Long userId) {
        Task<List<SessionSummaryDTO>> task = new Task<>() {
            @Override
            protected List<SessionSummaryDTO> call() {
                return workoutService.getHistory(userId);
            }
        };

        task.setOnSucceeded(ev -> {
            List<SessionSummaryDTO> sessions = task.getValue();
            if (sessions.isEmpty()) {
                showNoSessions();
            } else {
                showLastSession(sessions.get(0));
            }
        });

        task.setOnFailed(ev -> {
            log.error("Error cargando última sesión", task.getException());
            Platform.runLater(this::showNoSessions);
        });

        Thread t = new Thread(task, "load-last-session");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Configura la UI cuando hay perfil pero no hay sesiones todavía.
     */
    private void showNoSessions() {
        lastSessionBox.setVisible(false);
        lastSessionBox.setManaged(false);

        noSessionsBox.setVisible(true);
        noSessionsBox.setManaged(true);
    }

    /**
     * Pinta los datos de la última sesión en la tarjeta correspondiente.
     */
    private void showLastSession(SessionSummaryDTO last) {
        // Texto relativo: "Hoy", "Ayer", "Hace 3 días"...
        lblLastSessionRelative.setText(buildRelativeLabel(last.date()));

        // Fecha absoluta como subtítulo: usamos los helpers del DTO
        lblLastSessionDate.setText(last.fullDateLabel());

        // Detalles: ya viene formateado por el propio DTO
        // "Fuerza · 4 ejercicios · 1.250 kg · 45 min"
        String details = last.detailsLabel();
        if (last.type() == com.vitalhybrid.domain.enums.WorkoutType.RUNNING) {
            details = details.replace(" · con cardio", "").replace("con cardio", "").trim();
        }
        lblLastSessionDetails.setText(translateType(last) + " · " + details);

        lastSessionBox.setVisible(true);
        lastSessionBox.setManaged(true);

        noSessionsBox.setVisible(false);
        noSessionsBox.setManaged(false);

        log.info("Última sesión cargada: {} ({})", last.date(), last.type());
    }

    /**
     * Devuelve una etiqueta según cuánto hace de la sesión.
     */
    private String buildRelativeLabel(LocalDate date) {
        LocalDate today = LocalDate.now();
        long daysAgo = today.toEpochDay() - date.toEpochDay();

        if (daysAgo == 0) return "Hoy";
        if (daysAgo == 1) return "Ayer";
        if (daysAgo <= 6) return "Hace " + daysAgo + " días";
        if (daysAgo <= 13) return "Hace una semana";
        if (daysAgo <= 30) return "Hace " + (daysAgo / 7) + " semanas";
        return "Hace más de un mes";
    }

    /**
     * Traduce el WorkoutType a un texto presentable en español.
     */
    private String translateType(SessionSummaryDTO dto) {
        return switch (dto.type()) {
            case STRENGTH -> "Fuerza";
            case RUNNING -> "Running";
            case MIXED -> "Mixta";
        };
    }
}
