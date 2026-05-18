package com.vitalhybrid.domain.model;

import jakarta.persistence.*;
import java.time.LocalDate;


@Entity
@Table(name = "body_metrics")
public class BodyMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "measure_date", nullable = false)
    private LocalDate measureDate;

    // Peso en kg en esta medición concreta
    @Column(name = "weight")
    private Double weight;

    // Porcentaje de grasa corporal (opcional)
    @Column(name = "body_fat_percent")
    private Double bodyFatPercent;

    // Masa muscular en kg (opcional)
    @Column(name = "muscle_mass_kg")
    private Double muscleMassKg;

    // Frecuencia cardíaca en reposo (ppm) — indicador cardiovascular
    @Column(name = "resting_heart_rate")
    private Integer restingHeartRate;

    @Column(name = "notes", length = 300)
    private String notes;

    // ── Relación ────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ── Lifecycle ───────────────────────────────────────────────

    @PrePersist
    protected void onCreate() {
        if (this.measureDate == null) {
            this.measureDate = LocalDate.now();
        }
    }

    // ── Constructores ────────────────────────────────────────────

    public BodyMetric() {}

    public BodyMetric(User user, Double weight) {
        this.user = user;
        this.weight = weight;
        this.measureDate = LocalDate.now();
    }

    // ── Métodos de negocio ───────────────────────────────────────

    /** Calcula la masa libre de grasa si se conocen ambos valores */
    public Double getLeanMassKg() {
        if (weight != null && bodyFatPercent != null) {
            return weight * (1 - bodyFatPercent / 100.0);
        }
        return muscleMassKg;
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public LocalDate getMeasureDate() { return measureDate; }
    public void setMeasureDate(LocalDate measureDate) { this.measureDate = measureDate; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public Double getBodyFatPercent() { return bodyFatPercent; }
    public void setBodyFatPercent(Double bodyFatPercent) { this.bodyFatPercent = bodyFatPercent; }
    public Double getMuscleMassKg() { return muscleMassKg; }
    public void setMuscleMassKg(Double muscleMassKg) { this.muscleMassKg = muscleMassKg; }
    public Integer getRestingHeartRate() { return restingHeartRate; }
    public void setRestingHeartRate(Integer restingHeartRate) { this.restingHeartRate = restingHeartRate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    @Override
    public String toString() {
        return "BodyMetric{id=" + id + ", date=" + measureDate +
                ", weight=" + weight + "kg}";
    }
}