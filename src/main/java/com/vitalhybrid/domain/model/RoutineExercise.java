package com.vitalhybrid.domain.model;

import jakarta.persistence.*;

/**
 * RoutineExercise — asociación entre Routine y Exercise.
 *
 * Tabla de asociación.
 * Representa "el ejercicio X, en la posición Y de la rutina Z,
 * con estas series/reps/peso recomendados".
 */
@Entity
@Table(name = "routine_exercises")
public class RoutineExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Posición del ejercicio dentro de la rutina
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "recommended_sets")
    private Integer recommendedSets;

    @Column(name = "recommended_reps")
    private Integer recommendedReps;

    @Column(name = "recommended_weight")
    private Double recommendedWeight;

    @Column(name = "notes", length = 300)
    private String notes;

    // ── Relaciones ──────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "routine_id", nullable = false)
    private Routine routine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    // ── Constructores ────────────────────────────────────────────

    public RoutineExercise() {}

    public RoutineExercise(Routine routine, Exercise exercise, int orderIndex) {
        this.routine = routine;
        this.exercise = exercise;
        this.orderIndex = orderIndex;
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    public Integer getRecommendedSets() { return recommendedSets; }
    public void setRecommendedSets(Integer recommendedSets) { this.recommendedSets = recommendedSets; }
    public Integer getRecommendedReps() { return recommendedReps; }
    public void setRecommendedReps(Integer recommendedReps) { this.recommendedReps = recommendedReps; }
    public Double getRecommendedWeight() { return recommendedWeight; }
    public void setRecommendedWeight(Double recommendedWeight) { this.recommendedWeight = recommendedWeight; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Routine getRoutine() { return routine; }
    public void setRoutine(Routine routine) { this.routine = routine; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }
}
