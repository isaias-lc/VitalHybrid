package com.vitalhybrid.service.dto;

import com.vitalhybrid.domain.enums.WorkoutType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * SessionSummaryDTO — resumen de una sesión para la lista de historial.
 *
 * Es un 'record' sin lógica, solo datos.
 * La UI lo recibe ya calculado y solo lo muestra.
 *
 * Incluye varios métodos de presentación:
 * formatean la fecha y los detalles para que la UI los pinte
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

    private static final DateTimeFormatter LONG_DATE_FMT =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", new Locale("es", "ES"));

    /** Texto listo para mostrar en la UI */
    public String displayLabel() {
        if (type == WorkoutType.RUNNING) {
            return "Sesión de running";
        }
        return String.format("%d ejercicios · %.0f kg", exerciseCount, totalVolume);
    }

    /**
     * Fecha en formato amigable: "Hoy", "Ayer" o nombre del día.
     */
    public String dateLabel() {
        LocalDate today = LocalDate.now();
        if (date.equals(today)) return "Hoy";
        if (date.equals(today.minusDays(1))) return "Ayer";

        long daysAgo = today.toEpochDay() - date.toEpochDay();
        if (daysAgo > 0 && daysAgo <= 6) {
            String dayName = date.getDayOfWeek()
                    .getDisplayName(TextStyle.FULL, new Locale("es", "ES"));
            return Character.toUpperCase(dayName.charAt(0)) + dayName.substring(1);
        }
        return date.format(DateTimeFormatter.ofPattern("d MMM yyyy",
                new Locale("es", "ES")));
    }

    /** Fecha en formato largo y completo */
    public String fullDateLabel() {
        return date.format(LONG_DATE_FMT);
    }

    /**
     * Detalles secundarios:
     *   "3 ejercicios · 1.280 kg · 45 min"
     *   "Running · 8 km · 42 min"
     *   "Mixta · 3 ejercicios · 850 kg · con cardio · 60 min"
     */
    public String detailsLabel() {
        StringBuilder sb = new StringBuilder();
        if (exerciseCount > 0) {
            sb.append(exerciseCount).append(" ejercicios");
        }
        if (totalVolume > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(String.format("%.0f kg", totalVolume));
        }
        if (hasRunning) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("con cardio");
        }
        if (durationMinutes != null && durationMinutes > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(durationMinutes).append(" min");
        }
        if (sb.length() == 0) return "Sin datos";
        return sb.toString();
    }
}
