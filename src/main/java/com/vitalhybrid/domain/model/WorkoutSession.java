package com.vitalhybrid.domain.model;

import com.vitalhybrid.domain.enums.SessionStatus;
import com.vitalhybrid.domain.enums.WorkoutType;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * WorkoutSession — contenedor raíz de un entrenamiento.
 *
 * Representa un día de entrenamiento completo. Es el nodo central
 * desde el que cuelgan todos los datos de una sesión:
 * - Si tiene datos de cardio → RunningSession (0..1)
 * - Si tiene ejercicios de fuerza → StrengthEntry (0..N)
 * - Puede tener ambos si el tipo es MIXED
 *
 * La Routine es opcional: la sesión puede ser libre (sin rutina base)
 * o puede estar basada en una rutina predefinida.
 */
@Entity
@Table(name = "workout_sessions")
public class WorkoutSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 20)
    private WorkoutType sessionType;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status = SessionStatus.IN_PROGRESS;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    // ── Relaciones ──────────────────────────────────────────────

    /*
     * N sesiones pertenecen a 1 usuario.
     * FK: workout_sessions.user_id → users.id
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /*
     * Una sesión puede estar basada en una rutina (opcional).
     * No cascade: borrar una sesión no debe borrar la plantilla.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_id")
    private Routine routine;

    /*
     * Una sesión tiene como máximo 1 RunningSession (0..1).
     * CascadeType.ALL: si se borra la sesión, se borra su running data.
     */
    @OneToOne(mappedBy = "workoutSession",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private RunningSession runningSession;

    /*
     * Una sesión incluye N StrengthEntries.
     */
    @OneToMany(mappedBy = "workoutSession",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<StrengthEntry> strengthEntries = new ArrayList<>();

    // ── Lifecycle ───────────────────────────────────────────────

    @PrePersist
    protected void onCreate() {
        if (this.sessionDate == null) {
            this.sessionDate = LocalDate.now();
        }
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
    }

    // ── Constructores ────────────────────────────────────────────

    public WorkoutSession() {}

    public WorkoutSession(User user, WorkoutType sessionType) {
        this.user = user;
        this.sessionType = sessionType;
        this.sessionDate = LocalDate.now();
        this.startedAt = LocalDateTime.now();
    }

    // ── Métodos de conveniencia ──────────────────────────────────

    public void addStrengthEntry(StrengthEntry entry) {
        strengthEntries.add(entry);
        entry.setWorkoutSession(this);
    }

    public void setRunningSession(RunningSession runningSession) {
        this.runningSession = runningSession;
        if (runningSession != null) {
            runningSession.setWorkoutSession(this);
        }
    }

    public void complete() {
        this.status = SessionStatus.COMPLETED;
        this.finishedAt = LocalDateTime.now();
        if (this.startedAt != null) {
            long minutes = java.time.Duration.between(startedAt, finishedAt).toMinutes();
            this.durationMinutes = (int) minutes;
        }
    }

    public boolean hasRunning() {
        return this.runningSession != null;
    }

    public boolean hasStrength() {
        return !this.strengthEntries.isEmpty();
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }

    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }

    public WorkoutType getSessionType() { return sessionType; }
    public void setSessionType(WorkoutType sessionType) { this.sessionType = sessionType; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Routine getRoutine() { return routine; }
    public void setRoutine(Routine routine) { this.routine = routine; }

    public RunningSession getRunningSession() { return runningSession; }

    public List<StrengthEntry> getStrengthEntries() { return strengthEntries; }

    @Override
    public String toString() {
        return "WorkoutSession{id=" + id + ", date=" + sessionDate +
                ", type=" + sessionType + ", status=" + status + "}";
    }
}
