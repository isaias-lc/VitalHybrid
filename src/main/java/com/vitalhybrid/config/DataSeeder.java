package com.vitalhybrid.config;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.repository.ExerciseRepository;
import com.vitalhybrid.repository.impl.ExerciseRepositoryImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * DataSeeder — poblado inicial del catálogo de ejercicios.
 *
 * Se ejecuta una sola vez al arrancar la aplicación. Comprueba si
 * el catálogo ya tiene datos; si está vacío, inserta el conjunto
 * base de ejercicios fundamentales.
 * Estos ejercicios se marcan con isCustom = false para distinguirlos
 * de los que el usuario cree manualmente.
 */
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ExerciseRepository exerciseRepository;

    public DataSeeder() {
        this.exerciseRepository = new ExerciseRepositoryImpl();
    }

    // Constructor para inyección en tests (permite mock del repositorio)
    public DataSeeder(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = exerciseRepository;
    }

    /**
     * Punto de entrada. Llamar desde MainApp.init() tras inicializar
     * Hibernate y antes de mostrar la UI.
     */
    public void seedIfEmpty() {
        long existing = exerciseRepository.count();
        if (existing > 0) {
            log.info("Catálogo ya poblado ({} ejercicios). Seeder omitido.", existing);
            return;
        }

        log.info("Catálogo vacío. Poblando ejercicios base...");
        seedExercises();
        log.info("Catálogo poblado correctamente.");
    }

    private void seedExercises() {
        List<Exercise> base = List.of(
                // ── PECHO ──────────────────────────────────────────
                build("Press de banca", MuscleGroup.CHEST, ExerciseType.COMPOUND,
                        "Ejercicio básico de empuje horizontal con barra", "TRICEPS,SHOULDERS"),
                build("Press inclinado con mancuernas", MuscleGroup.CHEST, ExerciseType.COMPOUND,
                        "Empuje en banco inclinado, énfasis en pecho superior", "TRICEPS,SHOULDERS"),
                build("Aperturas con mancuernas", MuscleGroup.CHEST, ExerciseType.ISOLATION,
                        "Aislamiento de pectoral mediante apertura", null),
                build("Fondos en paralelas", MuscleGroup.CHEST, ExerciseType.COMPOUND,
                        "Empuje vertical con peso corporal", "TRICEPS,SHOULDERS"),

                // ── ESPALDA ────────────────────────────────────────
                build("Dominadas", MuscleGroup.BACK, ExerciseType.COMPOUND,
                        "Tracción vertical con peso corporal", "BICEPS,FOREARMS"),
                build("Remo con barra", MuscleGroup.BACK, ExerciseType.COMPOUND,
                        "Tracción horizontal con barra", "BICEPS"),
                build("Peso muerto", MuscleGroup.BACK, ExerciseType.COMPOUND,
                        "Levantamiento desde el suelo, cadena posterior completa", "LEGS,GLUTES"),
                build("Jalón al pecho", MuscleGroup.BACK, ExerciseType.COMPOUND,
                        "Tracción vertical en polea", "BICEPS"),

                // ── PIERNAS ────────────────────────────────────────
                build("Sentadilla", MuscleGroup.LEGS, ExerciseType.COMPOUND,
                        "Ejercicio rey de tren inferior con barra", "GLUTES,CORE"),
                build("Prensa de piernas", MuscleGroup.LEGS, ExerciseType.COMPOUND,
                        "Empuje de piernas en máquina", "GLUTES"),
                build("Zancadas", MuscleGroup.LEGS, ExerciseType.COMPOUND,
                        "Trabajo unilateral de pierna", "GLUTES,CORE"),
                build("Curl femoral", MuscleGroup.LEGS, ExerciseType.ISOLATION,
                        "Aislamiento de isquiotibiales", null),
                build("Extensión de cuádriceps", MuscleGroup.LEGS, ExerciseType.ISOLATION,
                        "Aislamiento de cuádriceps en máquina", null),

                // ── HOMBROS ────────────────────────────────────────
                build("Press militar", MuscleGroup.SHOULDERS, ExerciseType.COMPOUND,
                        "Empuje vertical de hombro con barra", "TRICEPS"),
                build("Elevaciones laterales", MuscleGroup.SHOULDERS, ExerciseType.ISOLATION,
                        "Aislamiento de deltoides lateral", null),
                build("Pájaros", MuscleGroup.SHOULDERS, ExerciseType.ISOLATION,
                        "Aislamiento de deltoides posterior", null),

                // ── BRAZOS ─────────────────────────────────────────
                build("Curl de bíceps con barra", MuscleGroup.ARMS, ExerciseType.ISOLATION,
                        "Flexión de codo con barra", null),
                build("Extensión de tríceps en polea", MuscleGroup.ARMS, ExerciseType.ISOLATION,
                        "Extensión de codo en polea alta", null),
                build("Curl martillo", MuscleGroup.ARMS, ExerciseType.ISOLATION,
                        "Flexión de codo agarre neutro", "FOREARMS"),

                // ── CORE ───────────────────────────────────────────
                build("Plancha abdominal", MuscleGroup.CORE, ExerciseType.ISOLATION,
                        "Isométrico de estabilización del core", null),
                build("Elevación de piernas colgado", MuscleGroup.CORE, ExerciseType.ISOLATION,
                        "Flexión de cadera para abdomen inferior", null),
                build("Rueda abdominal", MuscleGroup.CORE, ExerciseType.COMPOUND,
                        "Extensión y estabilización del core", null),

                // ── CARDIO ─────────────────────────────────────────
                build("Carrera continua", MuscleGroup.FULL_BODY, ExerciseType.CARDIO,
                        "Running a ritmo constante", null),
                build("Remo en máquina", MuscleGroup.FULL_BODY, ExerciseType.CARDIO,
                        "Cardio de cuerpo completo en remoergómetro", null),
                build("Bicicleta estática", MuscleGroup.LEGS, ExerciseType.CARDIO,
                        "Cardio de bajo impacto", null),

                // ── MOVILIDAD ──────────────────────────────────────
                build("Movilidad de cadera", MuscleGroup.LEGS, ExerciseType.MOBILITY,
                        "Rutina de movilidad articular de cadera", null),
                build("Estiramiento de isquiotibiales", MuscleGroup.LEGS, ExerciseType.MOBILITY,
                        "Estiramiento estático de cadena posterior", null)
        );

        for (Exercise ex : base) {
            exerciseRepository.save(ex);
        }
        log.info("{} ejercicios base insertados.", base.size());
    }

    /**
     * Helper para construir un Exercise base de forma compacta.
     * isCustom queda en false (valor por defecto de la entidad).
     */
    private Exercise build(String name, MuscleGroup group,
                           ExerciseType type, String description,
                           String secondaryMuscles) {
        Exercise ex = new Exercise(name, group, type);
        ex.setDescription(description);
        ex.setSecondaryMuscles(secondaryMuscles);
        ex.setCustom(false);
        return ex;
    }
}