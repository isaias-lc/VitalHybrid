package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.RunningSession;
import java.util.List;

public interface RunningSessionRepository
        extends GenericRepository<RunningSession, Long> {

    /** Todas las sesiones de running de un usuario, por fecha. */
    List<RunningSession> findByUserOrderByDate(Long userId);
}
