package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.model.*;
import com.vitalhybrid.repository.ExerciseRepository;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.repository.impl.ExerciseRepositoryImpl;
import com.vitalhybrid.repository.impl.WorkoutSessionRepositoryImpl;
import com.vitalhybrid.service.MetricsCalculator;
import com.vitalhybrid.service.StatisticsService;
import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.ExerciseProgressDTO.ProgressPoint;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * StatisticsServiceImpl — implementación del servicio de estadísticas.

 * Para no duplicar lógica, los cálculos repetidos se delegan a helpers

 */
public class StatisticsServiceImpl implements StatisticsService {

    private static final Logger log =
            LoggerFactory.getLogger(StatisticsServiceImpl.class);

    private final WorkoutSessionRepository sessionRepository;
    private final ExerciseRepository exerciseRepository;

    public StatisticsServiceImpl() {
        this.sessionRepository = new WorkoutSessionRepositoryImpl();
        this.exerciseRepository = new ExerciseRepositoryImpl();
    }

    // Constructor para tests (inyección de mocks)
    public StatisticsServiceImpl(WorkoutSessionRepository sessionRepository,
                                 ExerciseRepository exerciseRepository) {
        this.sessionRepository = sessionRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    public WeeklyStatsDTO getWeeklyStats(Long userId, LocalDate weekStart) {
        if (weekStart == null) {
            throw new IllegalArgumentException("La fecha de inicio es obligatoria.");
        }

        LocalDate weekEnd = weekStart.plusDays(6);
        List<WorkoutSession> sessions =
                sessionRepository.findByDateRange(userId, weekStart, weekEnd);

        int strengthCount = 0;
        int runningCount = 0;
        double totalVolume = 0.0;
        double totalDistance = 0.0;
        int totalDuration = 0;

        for (WorkoutSession s : sessions) {
            if (s.hasStrength()) strengthCount++;
            if (s.hasRunning()) {
                runningCount++;
                totalDistance += s.getRunningSession().getDistanceKm();
            }

            totalVolume += sessionVolume(s);

            if (s.getDurationMinutes() != null) {
                totalDuration += s.getDurationMinutes();
            }
        }

        return new WeeklyStatsDTO(
                weekStart,
                weekEnd,
                sessions.size(),
                strengthCount,
                runningCount,
                MetricsCalculator.round(totalVolume, 2),
                MetricsCalculator.round(totalDistance, 2),
                totalDuration
        );
    }

    @Override
    public WeeklyStatsDTO getCurrentWeekStats(Long userId) {
        LocalDate monday = LocalDate.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return getWeeklyStats(userId, monday);
    }

    @Override
    public ExerciseProgressDTO getExerciseProgress(Long exerciseId, Long userId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new IllegalStateException(
                        "El ejercicio con ID " + exerciseId + " no existe."));

        List<WorkoutSession> sessions =
                sessionRepository.findByUserOrderByDateDesc(userId);

        // Por cada sesión, busca la entrada de este ejercicio (si existe)
        // y construye un punto de la curva: fecha, 1RM estimado, volumen.
        List<ProgressPoint> points = sessions.stream()
                .map(s -> buildProgressPoint(s, exerciseId))
                .filter(p -> p != null) // sesiones sin este ejercicio se descartan
                .sorted(Comparator.comparing(ProgressPoint::date))
                .collect(Collectors.toList());

        log.info("Progresión de '{}' calculada: {} puntos",
                exercise.getName(), points.size());

        return new ExerciseProgressDTO(
                exercise.getId(),
                exercise.getName(),
                points
        );
    }

    @Override
    public double getPersonalRecord(Long exerciseId, Long userId) {
        ExerciseProgressDTO progress = getExerciseProgress(exerciseId, userId);
        return MetricsCalculator.round(progress.peakOneRepMax(), 2);
    }

    @Override
    public double getTotalVolumeInRange(Long userId, LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Las fechas son obligatorias.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "La fecha de inicio debe ser anterior a la de fin.");
        }

        List<WorkoutSession> sessions =
                sessionRepository.findByDateRange(userId, from, to);

        double total = sessions.stream()
                .mapToDouble(this::sessionVolume)
                .sum();

        return MetricsCalculator.round(total, 2);
    }

    // ── Helpers ─────────────────────────────────────────

    /**
     * Calcula el volumen total de una sesión sumando los volúmenes
     * efectivos de todas sus entradas (excluyendo calentamientos y fallos).
     */
    private double sessionVolume(WorkoutSession session) {
        return session.getStrengthEntries().stream()
                .flatMap(e -> e.getSets().stream())
                .filter(set -> !set.isWarmup() && set.isCompleted())
                .mapToDouble(set -> set.getWeight() * set.getReps())
                .sum();
    }

    /**
     * Busca la entry de un ejercicio concreto en una sesión y construye
     * un ProgressPoint con su 1RM estimado y volumen.
     * Devuelve null si la sesión no contiene ese ejercicio.
     */
    private ProgressPoint buildProgressPoint(WorkoutSession session, Long exerciseId) {
        StrengthEntry entry = session.getStrengthEntries().stream()
                .filter(e -> e.getExercise().getId().equals(exerciseId))
                .findFirst()
                .orElse(null);

        if (entry == null) {
            return null;
        }

        StrengthSet topSet = entry.getTopSet();
        if (topSet == null) {
            return null; // entradas sin series efectivas (solo calentamientos)
        }

        double oneRm = MetricsCalculator.epleyOneRepMax(
                topSet.getWeight(), topSet.getReps());
        double volume = entry.calculateVolume();

        return new ProgressPoint(
                session.getSessionDate(),
                MetricsCalculator.round(oneRm, 2),
                MetricsCalculator.round(volume, 2)
        );
    }
}
