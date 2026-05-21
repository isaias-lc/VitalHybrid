package com.vitalhybrid.controller;

import com.vitalhybrid.domain.enums.ExperienceLevel;
import com.vitalhybrid.domain.enums.Gender;
import com.vitalhybrid.domain.enums.PrimaryGoal;
import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.impl.UserServiceImpl;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.Optional;

/**
 * ProfileController — gestión del perfil de usuario.
 *
 * Pantalla con doble modo:
 *   - Sin perfil → modo CREAR (formulario vacío, botón "Crear perfil")
 *   - Con perfil → modo EDITAR (formulario relleno, botón "Guardar cambios")
 *
 * Patrón seguido:
 *   1. initialize() prepara la vista (combos, modo, datos)
 *   2. Las operaciones que tocan BD se ejecutan en un Task<T> de
 *      fondo para no bloquear el hilo de UI (riesgo Fase 0 mitigado).
 *   3. La actualización visual tras el Task ocurre en el hilo de UI
 *      mediante setOnSucceeded.
 */
public class ProfileController {

    private static final Logger log = LoggerFactory.getLogger(ProfileController.class);

    // ── Elementos del FXML ──────────────────────────────────────
    @FXML private Label lblTitle;
    @FXML private TextField txtName;
    @FXML private TextField txtEmail;
    @FXML private DatePicker dpBirthDate;
    @FXML private TextField txtWeight;
    @FXML private TextField txtHeight;
    @FXML private ComboBox<Gender> cbGender;
    @FXML private ComboBox<ExperienceLevel> cbExperience;
    @FXML private ComboBox<PrimaryGoal> cbGoal;
    @FXML private Spinner<Integer> spnFrequency;
    @FXML private Label lblFeedback;
    @FXML private Button btnSave;
    @FXML private Label lblBmi;
    @FXML private Label lblBmiCategory;
    @FXML private Label lblFrequencyTarget;

    // ── Dependencias ────────────────────────────────────────────
    private final UserService userService = new UserServiceImpl();

    // Mantiene el usuario actual entre modo editar y guardar
    private User currentUser;

    /**
     * Punto de entrada del controlador, invocado por JavaFX
     * tras inyectar los @FXML.
     */
    @FXML
    public void initialize() {
        log.info("Inicializando ProfileController");

        configureCombos();
        configureFrequencySpinner();
        loadCurrentProfile();
    }

    // ════════════════════════════════════════════════════════════
    // CONFIGURACIÓN INICIAL DE LA VISTA
    // ════════════════════════════════════════════════════════════

    /**
     * Puebla los ComboBox con los valores de los enums correspondientes.
     */
    private void configureCombos() {
        cbGender.getItems().setAll(Gender.values());
        cbExperience.getItems().setAll(ExperienceLevel.values());
        cbGoal.getItems().setAll(PrimaryGoal.values());
    }

    /**
     * Spinner de 1 a 7 días, valor inicial 3.
     */
    private void configureFrequencySpinner() {
        SpinnerValueFactory<Integer> factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 7, 3);
        spnFrequency.setValueFactory(factory);
    }

    /**
     * Carga el perfil actual (si existe) y configura modo crear/editar.
     * Esta consulta es ligera (1 SELECT), no requiere Task de fondo.
     */
    private void loadCurrentProfile() {
        Optional<User> existing = userService.getCurrentUser();

        if (existing.isPresent()) {
            currentUser = existing.get();
            lblTitle.setText("Editar perfil");
            btnSave.setText("Guardar cambios");
            populateForm(currentUser);
            refreshMetrics();
        } else {
            lblTitle.setText("Crear perfil");
            btnSave.setText("Crear perfil");
        }
    }

    /**
     * Vuelca los datos del usuario en los campos del formulario.
     */
    private void populateForm(User user) {
        txtName.setText(safe(user.getName()));
        txtEmail.setText(safe(user.getEmail()));
        dpBirthDate.setValue(user.getBirthDate());

        txtWeight.setText(user.getWeight() != null
                ? String.valueOf(user.getWeight()) : "");
        txtHeight.setText(user.getHeight() != null
                ? String.valueOf(user.getHeight()) : "");

        cbGender.setValue(user.getGender());
        cbExperience.setValue(user.getExperienceLevel());
        cbGoal.setValue(user.getPrimaryGoal());

        if (user.getWeeklyFrequency() != null) {
            spnFrequency.getValueFactory().setValue(user.getWeeklyFrequency());
        }
    }

    // ════════════════════════════════════════════════════════════
    // HANDLERS DE BOTONES (invocados por onAction del FXML)
    // ════════════════════════════════════════════════════════════

    /**
     * Guarda el perfil (crear o actualizar según corresponda).
     * La operación va en un Task de fondo para no bloquear la UI.
     */
    @FXML
    private void handleSave() {
        clearFeedback();

        User userToSave = currentUser != null ? currentUser : new User();
        try {
            bindFormToUser(userToSave);
        } catch (NumberFormatException e) {
            showError("El peso y la altura deben ser números válidos.");
            return;
        }

        // Operación de fondo: no bloquea el hilo de UI mientras Hibernate trabaja.
        Task<User> task = new Task<>() {
            @Override
            protected User call() {
                if (currentUser == null) {
                    return userService.createProfile(userToSave);
                } else {
                    return userService.updateProfile(userToSave);
                }
            }
        };

        task.setOnSucceeded(ev -> {
            currentUser = task.getValue();
            lblTitle.setText("Editar perfil");
            btnSave.setText("Guardar cambios");
            refreshMetrics();
            showSuccess("Perfil guardado correctamente.");
            log.info("Perfil guardado: {}", currentUser.getName());
        });

        task.setOnFailed(ev -> {
            Throwable error = task.getException();
            String msg = error.getMessage() != null
                    ? error.getMessage()
                    : "Error al guardar el perfil.";
            showError(msg);
            log.error("Error guardando perfil", error);
        });

        // Lanza el Task en un hilo de fondo.
        Thread t = new Thread(task, "save-profile");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Restablece el formulario al estado original
     * (perfil cargado o vacío si es nuevo).
     */
    @FXML
    private void handleReset() {
        clearFeedback();
        if (currentUser != null) {
            populateForm(currentUser);
        } else {
            clearForm();
        }
    }

    // ════════════════════════════════════════════════════════════
    // HELPERS PRIVADOS
    // ════════════════════════════════════════════════════════════

    /**
     * Lee los valores del formulario y los aplica al objeto User.
     * Lanza NumberFormatException si peso o altura no son numéricos.
     */
    private void bindFormToUser(User user) {
        user.setName(txtName.getText() != null ? txtName.getText().trim() : "");
        user.setEmail(emptyToNull(txtEmail.getText()));
        user.setBirthDate(dpBirthDate.getValue());

        user.setWeight(parseDoubleOrNull(txtWeight.getText()));
        user.setHeight(parseDoubleOrNull(txtHeight.getText()));

        user.setGender(cbGender.getValue());
        user.setExperienceLevel(cbExperience.getValue());
        user.setPrimaryGoal(cbGoal.getValue());
        user.setWeeklyFrequency(spnFrequency.getValue());
    }

    /**
     * Recalcula IMC, categoría y frecuencia objetivo, y los muestra.
     */
    private void refreshMetrics() {
        Optional<Double> bmiOpt = userService.calculateCurrentBmi();

        if (bmiOpt.isPresent()) {
            double bmi = bmiOpt.get();
            lblBmi.setText(String.format("%.1f", bmi));
            lblBmiCategory.setText(bmiCategory(bmi));
        } else {
            lblBmi.setText("—");
            lblBmiCategory.setText("Sin peso o altura");
        }

        if (currentUser != null && currentUser.getWeeklyFrequency() != null) {
            lblFrequencyTarget.setText(String.valueOf(currentUser.getWeeklyFrequency()));
        } else {
            lblFrequencyTarget.setText("—");
        }
    }

    /** Clasifica el IMC en categorías estándar OMS. */
    private String bmiCategory(double bmi) {
        if (bmi < 18.5) return "Bajo peso";
        if (bmi < 25) return "Peso saludable";
        if (bmi < 30) return "Sobrepeso";
        return "Obesidad";
    }

    private void clearForm() {
        txtName.clear();
        txtEmail.clear();
        dpBirthDate.setValue(null);
        txtWeight.clear();
        txtHeight.clear();
        cbGender.setValue(null);
        cbExperience.setValue(null);
        cbGoal.setValue(null);
        spnFrequency.getValueFactory().setValue(3);
    }

    private void showSuccess(String message) {
        lblFeedback.setText(message);
        lblFeedback.getStyleClass().removeAll("error", "success");
        lblFeedback.getStyleClass().add("success");
    }

    private void showError(String message) {
        // Garantiza ejecución en el hilo de UI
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

    private String safe(String s) { return s != null ? s : ""; }

    private String emptyToNull(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Double parseDoubleOrNull(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        // Acepta tanto "75.5" como "75,5"
        return Double.parseDouble(s.trim().replace(',', '.'));
    }
}