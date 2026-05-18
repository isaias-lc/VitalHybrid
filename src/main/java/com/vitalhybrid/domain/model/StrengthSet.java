package com.vitalhybrid.domain.model;

import jakarta.persistence.*;

/**
 * StrengthSet — una serie concreta dentro de un ejercicio.
 *
 * Almacena los datos reales de rendimiento: reps, peso, esfuerzo percibido.
 * Es la fuente para todos los cálculos de fuerza:
 * volumen, 1RM estimado, progresión.
 */
@Entity
@Table(name = "strength_sets")
public class StrengthSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Número de serie dentro del ejercicio (1, 2, 3...)
    @Column(name = "set_number", nullable = false)
    private Integer setNumber;

    @Column(name = "reps", nullable = false)
    private Integer reps;

    // Peso en kg (permite decimales: 22.5 kg)
    @Column(name = "weight", nullable = false)
    private Double weight;

    // Serie de calentamiento → excluida de métricas de rendimiento
    @Column(name = "is_warmup", nullable = false)
    private boolean warmup = false;

    // El usuario pudo no completar la serie (fallo en el último rep)
    @Column(name = "is_completed", nullable = false)
    private boolean completed = true;

    // RPE (Tasa de esfuerzo percibido) del 1 al 10
    @Column(name = "perceived_effort")
    private Integer perceivedEffort;

    // ── Relación ────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "strength_entry_id", nullable = false)
    private StrengthEntry strengthEntry;

    // ── Constructores ────────────────────────────────────────────

    public StrengthSet() {}

    public StrengthSet(int setNumber, int reps, double weight) {
        this.setNumber = setNumber;
        this.reps = reps;
        this.weight = weight;
    }

    // ── Métodos de negocio ───────────────────────────────────────

    /**
     * Calcula el 1RM estimado usando la fórmula de Epley:
     * 1RM = weight × (1 + reps / 30)
     * Solo válido para series de 1-10 repeticiones.
     */
    public double estimateOneRepMax() {
        if (reps == 1) return weight;
        return weight * (1 + reps / 30.0);
    }

    /** Volumen de esta serie: peso × repeticiones */
    public double getVolume() {
        return weight * reps;
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public Integer getSetNumber() { return setNumber; }
    public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    public Integer getReps() { return reps; }
    public void setReps(Integer reps) { this.reps = reps; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public boolean isWarmup() { return warmup; }
    public void setWarmup(boolean warmup) { this.warmup = warmup; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    public Integer getPerceivedEffort() { return perceivedEffort; }
    public void setPerceivedEffort(Integer perceivedEffort) { this.perceivedEffort = perceivedEffort; }
    public StrengthEntry getStrengthEntry() { return strengthEntry; }
    public void setStrengthEntry(StrengthEntry strengthEntry) { this.strengthEntry = strengthEntry; }

    @Override
    public String toString() {
        return "StrengthSet{set=" + setNumber + ", reps=" + reps +
                ", weight=" + weight + "kg, warmup=" + warmup + "}";
    }
}