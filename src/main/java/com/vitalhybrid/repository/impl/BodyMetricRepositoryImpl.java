package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.BodyMetric;
import com.vitalhybrid.repository.BodyMetricRepository;
import org.hibernate.Session;
import java.util.List;

public class BodyMetricRepositoryImpl
        extends AbstractHibernateRepository<BodyMetric, Long>
        implements BodyMetricRepository {

    public BodyMetricRepositoryImpl() {
        super(BodyMetric.class);
    }

    @Override
    public List<BodyMetric> findByUserOrderByDate(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from BodyMetric where user.id = :uid " +
                                    "order by measureDate asc", BodyMetric.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findByUserOrderByDate: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando métricas", e);
        }
    }

    @Override
    public BodyMetric findLatest(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<BodyMetric> result = session.createQuery(
                            "from BodyMetric where user.id = :uid " +
                                    "order by measureDate desc", BodyMetric.class)
                    .setParameter("uid", userId)
                    .setMaxResults(1)
                    .list();
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            log.error("Error findLatest: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando última métrica", e);
        }
    }
}
