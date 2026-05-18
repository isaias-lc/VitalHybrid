package com.vitalhybrid.domain.model;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Exercise — catálogo de ejercicios.
 *
 * Actúa como plantilla reutilizable. Define QUÉ es un ejercicio,
 * no cómo se ejecutó en una sesión concreta. Eso lo hace StrengthEntry.
 */
@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "muscle_group", nullable = false, length = 30)
    private MuscleGroup muscleGroup;

    // Músculos secundarios almacenados como texto CSV.
    // Ejemplo: "BICEPS,FOREARMS"
    // Se evita una tabla extra para mantener el modelo simple.
    @Column(name = "secondary_muscles", length = 200)
    private String secondaryMuscles;

    @Enumerated(EnumType.STRING)
    @Column(name = "exercise_type", nullable = false, length = 20)
    private ExerciseType exerciseType;

    // false = ejercicio del catálogo base (DataSeeder)
    // true  = creado por el usuario
    @Column(name = "is_custom", nullable = false)
    private boolean isCustom = false;

    // URL opcional a vídeo de referencia de técnica
    @Column(name = "video_url", length = 300)
    private String videoUrl;

    // ── Relaciones ──────────────────────────────────────────────

    /*
     * Un Exercise puede ser referenciado por N StrengthEntries.
     * No se cascade aquí: si se elimina un ejercicio del catálogo,
     * NO queremos borrar el historial.
     */
    @OneToMany(mappedBy = "exercise", fetch = FetchType.LAZY)
    private List<StrengthEntry> strengthEntries = new ArrayList<>();

    /*
     * Un Exercise puede aparecer en N RoutineExercises.
     * Sin cascade
     */
    @OneToMany(mappedBy = "exercise", fetch = FetchType.LAZY)
    private List<RoutineExercise> routineExercises = new ArrayList<>();

    // ── Constructores ────────────────────────────────────────────

    public Exercise() {}

    public Exercise(String name, MuscleGroup muscleGroup, ExerciseType exerciseType) {
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.exerciseType = exerciseType;
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }

    public String getSecondaryMuscles() { return secondaryMuscles; }
    public void setSecondaryMuscles(String secondaryMuscles) {
        this.secondaryMuscles = secondaryMuscles;
    }

    public ExerciseType getExerciseType() { return exerciseType; }
    public void setExerciseType(ExerciseType exerciseType) { this.exerciseType = exerciseType; }

    public boolean isCustom() { return isCustom; }
    public void setCustom(boolean custom) { isCustom = custom; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }

    public List<StrengthEntry> getStrengthEntries() { return strengthEntries; }
    public List<RoutineExercise> getRoutineExercises() { return routineExercises; }

    @Override
    public String toString() {
        return "Exercise{id=" + id + ", name='" + name + "', group=" + muscleGroup + "}";
    }
}
