package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;

import java.time.LocalDate;
import java.util.List;

public interface WorkoutSessionRepository
        extends GenericRepository<WorkoutSession, Long> {

    /** Sesiones de un usuario ordenadas por fecha descendente */
    List<WorkoutSession> findByUserOrderByDateDesc(Long userId);

    /** Sesiones dentro de un rango de fechas. */
    List<WorkoutSession> findByDateRange(Long userId, LocalDate from, LocalDate to);

    /**
     * Carga una sesión con todas sus relaciones (entries, sets, running)
     */
    WorkoutSession findByIdWithDetails(Long sessionId);

    /** Última sesión registrada por el usuario. */
    WorkoutSession findLastSession(Long userId);

    /**
     * Devuelve el historial como DTOs construidos en una sola consulta SQL.
     * Evita LazyInitializationException
     */
    List<SessionSummaryDTO> findHistoryAsDtos(Long userId);

    /**
     * Estadísticas agregadas para una semana, calculadas en SQL.
     */
    WeeklyStatsDTO findWeeklyStatsAsDto(Long userId, LocalDate weekStart);

    /**
     * Puntos de progresión de un ejercicio, calculados en SQL.
     * Para cada sesión donde aparece el ejercicio, calcula el 1RM estimado y el volumen.
     */
    List<ExerciseProgressDTO.ProgressPoint> findProgressPointsAsDtos(Long userId, Long exerciseId);
}
