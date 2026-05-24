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
        return sessionRepository.findWeeklyStatsAsDto(userId, weekStart);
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

        List<ExerciseProgressDTO.ProgressPoint> points =
                sessionRepository.findProgressPointsAsDtos(userId, exerciseId);

        log.info("Progresión de '{}' calculada: {} puntos",
                exercise.getName(), points.size());

        return new ExerciseProgressDTO(exercise.getId(), exercise.getName(), points);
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

        WeeklyStatsDTO stats = sessionRepository.findWeeklyStatsAsDto(userId, from);
        return stats.totalVolume();
    }
}
