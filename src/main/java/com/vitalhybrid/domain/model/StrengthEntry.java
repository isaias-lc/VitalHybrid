package com.vitalhybrid.domain.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * StrengthEntry — tabla pivote entre WorkoutSession y Exercise.
 * Representa "el ejercicio X realizado en la sesión Y".
 * De ella cuelgan las series concretas (StrengthSet).
 */
@Entity
@Table(name = "strength_entries")
public class StrengthEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Posición del ejercicio dentro de la sesión (1 = primero)
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "notes", length = 500)
    private String notes;

    // ── Relaciones ──────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_session_id", nullable = false)
    private WorkoutSession workoutSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    /*
     * Una StrengthEntry tiene N StrengthSets.
     * Ordenados por setNumber para mostrarlos correctamente en la UI.
     */
    @OneToMany(mappedBy = "strengthEntry",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @OrderBy("setNumber ASC")
    private List<StrengthSet> sets = new ArrayList<>();

    // ── Constructores ────────────────────────────────────────────

    public StrengthEntry() {}

    public StrengthEntry(WorkoutSession session, Exercise exercise, int orderIndex) {
        this.workoutSession = session;
        this.exercise = exercise;
        this.orderIndex = orderIndex;
    }

    // ── Métodos de conveniencia ──────────────────────────────────

    public void addSet(StrengthSet set) {
        sets.add(set);
        set.setStrengthEntry(this);
    }

    /** Calcula el volumen total de esta entrada (kg × reps, excluyendo calentamientos) */
    public double calculateVolume() {
        return sets.stream()
                .filter(s -> !s.isWarmup() && s.isCompleted())
                .mapToDouble(s -> s.getWeight() * s.getReps())
                .sum();
    }

    /** Devuelve el set de trabajo con mayor peso (para calcular 1RM) */
    public StrengthSet getTopSet() {
        return sets.stream()
                .filter(s -> !s.isWarmup() && s.isCompleted())
                .max(java.util.Comparator.comparingDouble(StrengthSet::getWeight))
                .orElse(null);
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public WorkoutSession getWorkoutSession() { return workoutSession; }
    public void setWorkoutSession(WorkoutSession workoutSession) { this.workoutSession = workoutSession; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }
    public List<StrengthSet> getSets() { return sets; }
}
