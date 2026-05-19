package com.vitalhybrid.service.dto;

import java.time.LocalDate;

/**
 * WeeklyStatsDTO — métricas agregadas de una semana.
 */
public record WeeklyStatsDTO(
        LocalDate weekStart,
        LocalDate weekEnd,
        int totalSessions,
        int strengthSessions,
        int runningSessions,
        double totalVolume,
        double totalDistanceKm,
        int totalDurationMinutes
) {
    /** Media de sesiones esperada vs realizada, para feedback al usuario. */
    public boolean meetsFrequency(int weeklyTarget) {
        return totalSessions >= weeklyTarget;
    }

    public String summaryLabel() {
        return String.format("%d sesiones · %.0f kg · %.1f km",
                totalSessions, totalVolume, totalDistanceKm);
    }
}
