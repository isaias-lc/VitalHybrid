package com.vitalhybrid.main;

import com.vitalhybrid.config.DataSeeder;
import com.vitalhybrid.config.HibernateUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MainApp — punto de entrada de VitalHybrid.
 *
 * Responsabilidades:
 * 1. Inicializar el SessionFactory de Hibernate al arrancar.
 * 2. Lanzar la ventana principal de JavaFX.
 * 3. Cerrar el SessionFactory al salir (Application.stop()).
 */
public class MainApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    @Override
    public void init() throws Exception {
        // init() se ejecuta antes de start() y fuera del hilo JavaFX.
        log.info("Inicializando VitalHybrid...");
        HibernateUtil.getSessionFactory(); // dispara la inicialización
        log.info("Hibernate inicializado correctamente.");

        // Poblar el catálogo base de ejercicios si la BD está vacía.
        new DataSeeder().seedIfEmpty();
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("VitalHybrid");
        primaryStage.setWidth(1200);
        primaryStage.setHeight(800);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);

        // TODO: Cargar dashboard.fxml cuando esté disponible
        // FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
        // primaryStage.setScene(new Scene(loader.load()));
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/main-view.fxml"));
        Scene scene = new Scene(loader.load());
        primaryStage.setScene(scene);

        primaryStage.show();
        log.info("VitalHybrid iniciado.");
    }

    @Override
    public void stop() throws Exception {
        // stop() se llama cuando el usuario cierra la ventana.
        // Aquí cerramos Hibernate ordenadamente.
        log.info("Cerrando VitalHybrid...");
        HibernateUtil.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
