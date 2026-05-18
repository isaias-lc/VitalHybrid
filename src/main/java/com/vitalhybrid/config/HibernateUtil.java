package com.vitalhybrid.config;

import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * HibernateUtil
 *
 * Singleton que gestiona el ciclo de vida del SessionFactory.
 * El SessionFactory es thread-safe y debe existir una única instancia
 * durante toda la vida de la aplicación.
 */
public class HibernateUtil {

    private static final Logger log = LoggerFactory.getLogger(HibernateUtil.class);

    // Constructor privado — no se puede instanciar
    private HibernateUtil() {}

    // Holder interno: la JVM garantiza que se inicializa una sola vez
    private static final class SessionFactoryHolder {
        static final SessionFactory INSTANCE = buildSessionFactory();
    }

    /**
     * Construye el SessionFactory leyendo hibernate.cfg.xml del classpath.
     * Crea el directorio de la BD si no existe.
     */
    private static SessionFactory buildSessionFactory() {
        try {
            File dbDir = new File(System.getProperty("user.home"), "vitalhybrid");
            if (!dbDir.exists()) {
                boolean created = dbDir.mkdirs();
                if (created) {
                    log.info("Directorio de BD creado: {}", dbDir.getAbsolutePath());
                }
            }
            StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                    .configure("hibernate.cfg.xml")
                    .build();

            SessionFactory factory = new MetadataSources(registry)
                    .buildMetadata()
                    .buildSessionFactory();

            log.info("SessionFactory inicializado correctamente.");
            return factory;

        } catch (Exception e) {
            log.error("Error fatal al inicializar Hibernate: {}", e.getMessage(), e);
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Punto de acceso global al SessionFactory.
     */
    public static SessionFactory getSessionFactory() {
        return SessionFactoryHolder.INSTANCE;
    }

    /**
     * Cierra el SessionFactory al apagar la aplicación.
     */
    public static void shutdown() {
        if (SessionFactoryHolder.INSTANCE != null && SessionFactoryHolder.INSTANCE.isOpen()) {
            SessionFactoryHolder.INSTANCE.close();
            log.info("SessionFactory cerrado correctamente.");
        }
    }
}
