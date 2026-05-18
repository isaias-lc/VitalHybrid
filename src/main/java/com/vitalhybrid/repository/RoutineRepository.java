package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.Routine;
import java.util.List;

public interface RoutineRepository extends GenericRepository<Routine, Long> {

    /** Rutinas de un usuario. */
    List<Routine> findByUser(Long userId);

    /** Solo rutinas activas del usuario. */
    List<Routine> findActiveByUser(Long userId);

    /** Carga una rutina con sus ejercicios */
    Routine findByIdWithExercises(Long routineId);
}