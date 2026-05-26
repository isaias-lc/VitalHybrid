package com.vitalhybrid.domain.model;

import com.vitalhybrid.domain.enums.WeatherCondition;
import jakarta.persistence.*;

/**
 * RunningSession — datos específicos de una sesión de cardio.
 *
 * Existe en relación 1:1 con WorkoutSession. No puede existir
 * de forma independiente. WorkoutSession es el lado inverso;
 * RunningSession es el propietario de la FK (tiene la columna
 * workout_session_id en su tabla).
 */
@Entity
@Table(name = "running_sessions")
public class RunningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "distance_km")
    private Double distanceKm;

    // Duración en segundos para precisión en cálculos
    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    // Ritmo medio en segundos por km (calculado y persistido)
    // Fórmula: durationSeconds / distanceKm
    @Column(name = "avg_pace_sec_per_km")
    private Double avgPaceSecPerKm;

    @Column(name = "avg_heart_rate")
    private Double avgHeartRate;

    @Column(name = "elevation_gain_m")
    private Integer elevationGainM;

    @Column(name = "route_name", length = 150)
    private String routeName;

    @Enumerated(EnumType.STRING)
    @Column(name = "weather_condition", length = 50)
    private WeatherCondition weatherCondition;

    // ── Relación ────────────────────────────────────────────────

    /*
     * Lado propietario de la relación 1:1.
     * La FK workout_session_id vive en esta tabla.
     */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_session_id", nullable = false, unique = true)
    private WorkoutSession workoutSession;

    // ── Constructores ────────────────────────────────────────────

    public RunningSession() {}

    public RunningSession(Double distanceKm, Integer durationSeconds) {
        this.distanceKm = distanceKm;
        this.durationSeconds = durationSeconds;
        calculatePace();
    }

    // ── Métodos de negocio ───────────────────────────────────────

    public void calculatePace() {
        if (distanceKm != null && distanceKm > 0 && durationSeconds != null) {
            this.avgPaceSecPerKm = durationSeconds / distanceKm;
        }
    }

    /** Devuelve el ritmo en formato mm:ss por km */
    public String getPaceFormatted() {
        if (avgPaceSecPerKm == null) return "--:--";
        int totalSec = avgPaceSecPerKm.intValue();
        return String.format("%d:%02d", totalSec / 60, totalSec % 60);
    }

    // ── Getters y Setters ────────────────────────────────────────

    public Long getId() { return id; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public Double getAvgPaceSecPerKm() { return avgPaceSecPerKm; }
    public void setAvgPaceSecPerKm(Double avgPaceSecPerKm) { this.avgPaceSecPerKm = avgPaceSecPerKm; }
    public Double getAvgHeartRate() { return avgHeartRate; }
    public void setAvgHeartRate(Double avgHeartRate) { this.avgHeartRate = avgHeartRate; }
    public Integer getElevationGainM() { return elevationGainM; }
    public void setElevationGainM(Integer elevationGainM) { this.elevationGainM = elevationGainM; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public WeatherCondition getWeatherCondition() { return weatherCondition; }
    public void setWeatherCondition(WeatherCondition weatherCondition) { this.weatherCondition = weatherCondition; }
    public WorkoutSession getWorkoutSession() { return workoutSession; }
    public void setWorkoutSession(WorkoutSession workoutSession) { this.workoutSession = workoutSession; }
}