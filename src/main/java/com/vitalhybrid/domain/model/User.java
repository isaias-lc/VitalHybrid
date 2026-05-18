package com.vitalhybrid.domain.model;

import com.vitalhybrid.domain.enums.ExperienceLevel;
import com.vitalhybrid.domain.enums.Gender;
import com.vitalhybrid.domain.enums.PrimaryGoal;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * User — entidad raíz del sistema.
 *
 * Representa el perfil del usuario de la aplicación.
 * Al ser una app monousuario de escritorio, existirá
 * una única instancia de esta entidad en la BD.
 *
 * Las relaciones con WorkoutSession, Routine y BodyMetric
 * son LAZY para no cargar todo el historial al arrancar.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "email", unique = true, length = 150)
    private String email;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    // Peso base del perfil (kg).
    @Column(name = "weight")
    private Double weight;

    // Altura en centímetros
    @Column(name = "height")
    private Double height;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 20)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", length = 20)
    private ExperienceLevel experienceLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_goal", length = 20)
    private PrimaryGoal primaryGoal;

    // Días por semana que el usuario planea entrenar (1-7)
    @Column(name = "weekly_frequency")
    private Integer weeklyFrequency;

    @Column(name = "created_at", nullable = false)
    private LocalDate createdAt;

    // ── Relaciones ──────────────────────────────────────────────

    /*
     * Un User tiene N WorkoutSessions.
     */
    @OneToMany(mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<WorkoutSession> workoutSessions = new ArrayList<>();

    /*
     * Un User crea N Routines.
     */
    @OneToMany(mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<Routine> routines = new ArrayList<>();

    /*
     * Un User registra N BodyMetrics.
     */
    @OneToMany(mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<BodyMetric> bodyMetrics = new ArrayList<>();

    // ── Lifecycle ───────────────────────────────────────────────

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDate.now();
        }
    }

    // ── Constructores ────────────────────────────────────────────

    public User() {}

    public User(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() {return id; }

    public String getName() {return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }

    public Double getHeight() { return height; }
    public void setHeight(Double height) { this.height = height; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(ExperienceLevel experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public PrimaryGoal getPrimaryGoal() { return primaryGoal; }
    public void setPrimaryGoal(PrimaryGoal primaryGoal) { this.primaryGoal = primaryGoal; }

    public Integer getWeeklyFrequency() { return weeklyFrequency; }
    public void setWeeklyFrequency(Integer weeklyFrequency) {
        this.weeklyFrequency = weeklyFrequency;
    }

    public LocalDate getCreatedAt() { return createdAt; }

    public List<WorkoutSession> getWorkoutSessions() { return workoutSessions; }
    public List<Routine> getRoutines() { return routines; }
    public List<BodyMetric> getBodyMetrics() { return bodyMetrics; }

    // ── Métodos de conveniencia ──────────────────────────────────

    public void addWorkoutSession(WorkoutSession session) {
        workoutSessions.add(session);
        session.setUser(this);
    }

    public void addRoutine(Routine routine) {
        routines.add(routine);
        routine.setUser(this);
    }

    public void addBodyMetric(BodyMetric metric) {
        bodyMetrics.add(metric);
        metric.setUser(this);
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + name + "', email='" + email + "'}";
    }
}
