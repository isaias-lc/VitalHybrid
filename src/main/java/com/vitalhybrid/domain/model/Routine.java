package com.vitalhybrid.domain.model;

import com.vitalhybrid.domain.enums.DifficultyLevel;
import com.vitalhybrid.domain.enums.RoutineGoal;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Routine — plantilla de entrenamiento.
 *
 * Define un programa de ejercicios. NO es una sesión real:
 * es el plan de entrenamiento. Cuando el usuario ejecuta una rutina, se crea una
 * WorkoutSession que referencia a esta plantilla.
 *
 * La lista de ejercicios se gestiona a través de RoutineExercise,
 * que almacena el orden y los parámetros recomendados.
 */
@Entity
@Table(name = "routines")
public class Routine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal", length = 20)
    private RoutineGoal goal;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", length = 20)
    private DifficultyLevel difficultyLevel;

    // true = rutina activa actualmente / false = archivada
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private LocalDate createdAt;

    // ── Relaciones ──────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToMany(mappedBy = "routine",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<RoutineExercise> routineExercises = new ArrayList<>();

    // ── Lifecycle ───────────────────────────────────────────────

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDate.now();
        }
    }

    // ── Constructores ────────────────────────────────────────────

    public Routine() {}

    public Routine(String name, User user) {
        this.name = name;
        this.user = user;
    }

    // ── Métodos de conveniencia ──────────────────────────────────

    public void addExercise(RoutineExercise routineExercise) {
        routineExercises.add(routineExercise);
        routineExercise.setRoutine(this);
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public RoutineGoal getGoal() { return goal; }
    public void setGoal(RoutineGoal goal) { this.goal = goal; }
    public DifficultyLevel getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(DifficultyLevel difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDate getCreatedAt() { return createdAt; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public List<RoutineExercise> getRoutineExercises() { return routineExercises; }

    @Override
    public String toString() {
        return "Routine{id=" + id + ", name='" + name + "', active=" + active + "}";
    }
}
