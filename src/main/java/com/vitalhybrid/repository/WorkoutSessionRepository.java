package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.WorkoutSession;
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
}