package com.vitalhybrid.controller;

import com.vitalhybrid.service.UserService;
import com.vitalhybrid.service.impl.UserServiceImpl;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * MainController — controlador de la vista principal.
 *
 * Responsabilidades:
 *   1. Inicializar la cabecera con el nombre del usuario (si existe).
 *   2. Gestionar la navegación: al pulsar un botón del sidebar,
 *      cargar la pantalla correspondiente en el área central.
 *   3. Marcar visualmente el botón activo (CSS .active).
 */
public class MainController {

    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    @FXML private Label lblUserName;
    @FXML private Label lblWelcome;
    @FXML private StackPane contentArea;

    @FXML private Button btnDashboard;
    @FXML private Button btnWorkout;
    @FXML private Button btnHistory;
    @FXML private Button btnStatistics;
    @FXML private Button btnExercises;
    @FXML private Button btnProfile;

    // ── Dependencias de servicios ───────────────────────────────
    private final UserService userService = new UserServiceImpl();

    @FXML
    public void initialize() {
        log.info("Inicializando MainController");

        // Carga el nombre del usuario si ya existe perfil
        loadUserName();

        // Marca Dashboard como pantalla inicial activa
        setActiveButton(btnDashboard);
    }

    /**
     * Recupera el usuario actual y muestra su nombre en la cabecera.
     * Si no hay perfil, por defecto aparece el texto "Sin perfil".
     */
    private void loadUserName() {
        userService.getCurrentUser().ifPresent(user ->
                lblUserName.setText("Hola, " + user.getName())
        );
    }

    @FXML
    private void showDashboard() {
        log.debug("Navegación → Dashboard");
        setActiveButton(btnDashboard);
        showPlaceholder("Dashboard");
    }

    @FXML
    private void showWorkout() {
        log.debug("Navegación → Entrenar");
        setActiveButton(btnWorkout);
        loadScreen("/fxml/workout-view.fxml");
        //showPlaceholder("Entrenar");
    }

    @FXML
    private void showHistory() {
        log.debug("Navegación → Historial");
        setActiveButton(btnHistory);
        loadScreen("/fxml/history-view.fxml");
    }

    @FXML
    private void showStatistics() {
        log.debug("Navegación → Estadísticas");
        setActiveButton(btnStatistics);
        showPlaceholder("Estadísticas");
    }

    @FXML
    private void showExercises() {
        log.debug("Navegación → Ejercicios");
        setActiveButton(btnExercises);
        loadScreen("/fxml/exercises-view.fxml");
    }

    @FXML
    private void showProfile() {
        log.debug("Navegación → Perfil");
        setActiveButton(btnProfile);
        loadScreen("/fxml/profile-view.fxml");
    }

    // ════════════════════════════════════════════════════════════
    // HELPERS PRIVADOS
    // ════════════════════════════════════════════════════════════

    /**
     * Carga un FXML en el área central del BorderPane.
     */
    private void loadScreen(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node screen = loader.load();
            contentArea.getChildren().setAll(screen);
        } catch (IOException e) {
            log.error("Error cargando pantalla {}: {}", fxmlPath, e.getMessage(), e);
            lblWelcome.setText("Error cargando la pantalla.");
            contentArea.getChildren().setAll(lblWelcome);
        }
    }

    /**
     * Quita la clase CSS "active" de todos los botones del sidebar
     * y la aplica al botón indicado.
     */
    private void setActiveButton(Button activeButton) {
        Button[] all = {btnDashboard, btnWorkout, btnHistory,
                btnStatistics, btnExercises, btnProfile};

        for (Button b : all) {
            b.getStyleClass().remove("active");
        }
        if (!activeButton.getStyleClass().contains("active")) {
            activeButton.getStyleClass().add("active");
        }
    }

    private void showPlaceholder(String screenName) {
        lblWelcome.setText("Pantalla: " + screenName);
    }
}