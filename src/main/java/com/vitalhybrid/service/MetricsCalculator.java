package com.vitalhybrid.service;

import com.vitalhybrid.domain.model.StrengthSet;

import java.util.List;

/**
 * MetricsCalculator — cálculos de rendimiento deportivo.
 * Centraliza todas las fórmulas del proyecto en un único lugar.
 * Si una fórmula cambia o se mejora, se cambia aquí y se propaga
 * automáticamente a toda la aplicación.
 */
public final class MetricsCalculator {

    // Constructor privado: clase de utilidad, no se instancia.
    private MetricsCalculator() {}

    // ════════════════════════════════════════════════════════════
    // FUERZA
    // ════════════════════════════════════════════════════════════

    /**
     * 1RM estimado mediante la fórmula de Epley.
     *   1RM = peso × (1 + reps / 30)
     * @param weight peso levantado (kg)
     * @param reps   repeticiones realizadas
     * @return 1RM estimado en kg
     */
    public static double epleyOneRepMax(double weight, int reps) {
        if (reps <= 0) {
            throw new IllegalArgumentException("Las repeticiones deben ser > 0");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("El peso no puede ser negativo");
        }
        if (reps == 1) {
            return weight; // 1 rep ya ES el 1RM real
        }
        return weight * (1 + reps / 30.0);
    }

    /**
     * 1RM estimado mediante la fórmula de Brzycki.
     *   1RM = peso × 36 / (37 − reps)
     *
     * Alternativa a Epley. Valores un poco más
     * conservadores en rangos medios. Útil para contrastar.
     */
    public static double brzyckiOneRepMax(double weight, int reps) {
        if (reps <= 0) {
            throw new IllegalArgumentException("Las repeticiones deben ser > 0");
        }
        if (reps >= 37) {
            throw new IllegalArgumentException("Brzycki no es válida para reps >= 37");
        }
        if (reps == 1) {
            return weight;
        }
        return weight * 36.0 / (37.0 - reps);
    }

    /**
     * Volumen de una serie individual: peso × repeticiones.
     */
    public static double setVolume(double weight, int reps) {
        return weight * reps;
    }

    /**
     * Volumen total de una lista de series.
     * Excluye calentamientos y series no completadas
     *
     * @param sets lista de series a sumar
     * @return volumen efectivo total (kg)
     */
    public static double totalVolume(List<StrengthSet> sets) {
        if (sets == null || sets.isEmpty()) {
            return 0.0;
        }
        return sets.stream()
                .filter(s -> !s.isWarmup() && s.isCompleted())
                .mapToDouble(s -> s.getWeight() * s.getReps())
                .sum();
    }

    /**
     * Intensidad relativa: qué porcentaje del 1RM representa el peso usado.
     * intensidad = (peso / 1RM) × 100
     *
     * Métrica clave para periodización: permite saber si se está
     * entrenando en zona de fuerza (>85%), hipertrofia (65-85%)
     * o resistencia (<65%).
     */
    public static double relativeIntensity(double weightUsed, double oneRepMax) {
        if (oneRepMax <= 0) {
            throw new IllegalArgumentException("El 1RM debe ser > 0");
        }
        return (weightUsed / oneRepMax) * 100.0;
    }

    // ════════════════════════════════════════════════════════════
    // RUNNING
    // ════════════════════════════════════════════════════════════

    /**
     * Ritmo medio en segundos por kilómetro.
     *   ritmo = duración_segundos / distancia_km
     *
     * El ritmo (no la velocidad) es la unidad estándar en running.
     */
    public static double paceSecondsPerKm(int durationSeconds, double distanceKm) {
        if (distanceKm <= 0) {
            throw new IllegalArgumentException("La distancia debe ser > 0");
        }
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("La duración debe ser > 0");
        }
        return durationSeconds / distanceKm;
    }

    /**
     * Formatea un ritmo en seg/km al formato legible "mm:ss".
     * Ejempol.: 312.0 seg/km → "5:12"
     */
    public static String formatPace(double paceSecPerKm) {
        if (paceSecPerKm <= 0) {
            return "--:--";
        }
        int total = (int) Math.round(paceSecPerKm);
        return String.format("%d:%02d", total / 60, total % 60);
    }

    /**
     * Velocidad media en km/h a partir de distancia y tiempo.
     *   velocidad = distancia_km / (duración_segundos / 3600)
     */
    public static double speedKmh(double distanceKm, int durationSeconds) {
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("La duración debe ser > 0");
        }
        return distanceKm / (durationSeconds / 3600.0);
    }

    // ════════════════════════════════════════════════════════════
    // COMPOSICIÓN CORPORAL
    // ════════════════════════════════════════════════════════════

    /**
     * Índice de Masa Corporal (IMC / BMI).
     *   IMC = peso_kg / (altura_m)²
     *
     * Indicador orientativo, no distingue
     * masa muscular de grasa (un atleta puede tener IMC "alto"
     * con poca grasa). Se incluye por ser estándar.
     */
    public static double bmi(double weightKg, double heightCm) {
        if (heightCm <= 0) {
            throw new IllegalArgumentException("La altura debe ser > 0");
        }
        double heightM = heightCm / 100.0;
        return weightKg / (heightM * heightM);
    }

    /**
     * Masa libre de grasa.
     * MLG = peso × (1 − %grasa/100)
     */
    public static double leanBodyMass(double weightKg, double bodyFatPercent) {
        if (bodyFatPercent < 0 || bodyFatPercent > 100) {
            throw new IllegalArgumentException("El % de grasa debe estar entre 0 y 100");
        }
        return weightKg * (1 - bodyFatPercent / 100.0);
    }

    /**
     * Redondea a N decimales. Útil para presentar métricas en la UI
     * sin arrastrar imprecisiones de coma flotante.
     */
    public static double round(double value, int decimals) {
        if (decimals < 0) {
            throw new IllegalArgumentException("Los decimales no pueden ser negativos");
        }
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}