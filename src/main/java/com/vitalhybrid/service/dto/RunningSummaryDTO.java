package com.vitalhybrid.service.dto;

import java.time.LocalDate;

/**
 * RunningSummaryDTO — resumen de una sesión de running.
 *
 * Transporta los datos de cardio ya calculados (ritmo formateado,
 * velocidad)
 */
public record RunningSummaryDTO(
        Long sessionId,
        LocalDate date,
        double distanceKm,
        int durationSeconds,
        double avgPaceSecPerKm,
        String paceFormatted,
        double speedKmh,
        Double avgHeartRate
) {}

