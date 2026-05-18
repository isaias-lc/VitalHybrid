package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.BodyMetric;
import java.util.List;

public interface BodyMetricRepository
        extends GenericRepository<BodyMetric, Long> {

    /** Métricas de un usuario ordenadas por fecha (para gráficos de evolución). */
    List<BodyMetric> findByUserOrderByDate(Long userId);

    /** Última métrica registrada */
    BodyMetric findLatest(Long userId);
}