package com.vitalhybrid.service.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * ExerciseProgressDTO — evolución de un ejercicio en el tiempo.
 *
 * Alimenta el gráfico de progresión de fuerza. Contiene una serie
 * de puntos (fecha → 1RM estimado)
 */
public record ExerciseProgressDTO(
        Long exerciseId,
        String exerciseName,
        List<ProgressPoint> points
) {
    /**
     * Punto individual de la curva de progreso.
     */
    public record ProgressPoint(
            LocalDate date,
            double estimatedOneRepMax,
            double volume
    ) {}

    /** 1RM más alto alcanzado en todo el histórico (récord personal). */
    public double peakOneRepMax() {
        return points.stream()
                .mapToDouble(ProgressPoint::estimatedOneRepMax)
                .max()
                .orElse(0.0);
    }

    public boolean hasTrend() {
        return points.size() >= 2;
    }
}
