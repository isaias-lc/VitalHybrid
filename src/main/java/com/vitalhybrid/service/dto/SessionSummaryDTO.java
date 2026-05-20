package com.vitalhybrid.service.dto;

import com.vitalhybrid.domain.enums.WorkoutType;
import java.time.LocalDate;

/**
 * SessionSummaryDTO — resumen de una sesión para la lista de historial.
 * Se usa record porque un DTO es: un conjunto inmutable de valores. El record genera
 * constructor, getters, equals, hashCode y toString solo.
 */
public record SessionSummaryDTO(
        Long sessionId,
        LocalDate date,
        WorkoutType type,
        int exerciseCount,
        double totalVolume,
        Integer durationMinutes,
        boolean hasRunning
) {
    /** Texto listo para mostrar en la UI  */
    public String displayLabel() {
        if (type == WorkoutType.RUNNING) {
            return "Sesión de running";
        }
        return String.format("%d ejercicios · %.0f kg", exerciseCount, totalVolume);
    }
}
