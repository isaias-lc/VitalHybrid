package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import org.hibernate.Session;
import java.time.LocalDate;
import java.util.List;

public class WorkoutSessionRepositoryImpl
        extends AbstractHibernateRepository<WorkoutSession, Long>
        implements WorkoutSessionRepository {

    public WorkoutSessionRepositoryImpl() {
        super(WorkoutSession.class);
    }

    @Override
    public List<WorkoutSession> findByUserOrderByDateDesc(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from WorkoutSession where user.id = :uid " +
                                    "order by sessionDate desc", WorkoutSession.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findByUserOrderByDateDesc: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando historial", e);
        }
    }

    @Override
    public List<WorkoutSession> findByDateRange(Long userId,
                                                LocalDate from, LocalDate to) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from WorkoutSession where user.id = :uid " +
                                    "and sessionDate between :from and :to " +
                                    "order by sessionDate asc", WorkoutSession.class)
                    .setParameter("uid", userId)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .list();
        } catch (Exception e) {
            log.error("Error findByDateRange: {}", e.getMessage(), e);
            throw new RuntimeException("Error filtrando por fechas", e);
        }
    }

    @Override
    public WorkoutSession findByIdWithDetails(Long sessionId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "select distinct ws from WorkoutSession ws " +
                                    "left join fetch ws.strengthEntries se " +
                                    "left join fetch se.sets " +
                                    "left join fetch ws.runningSession " +
                                    "where ws.id = :sid", WorkoutSession.class)
                    .setParameter("sid", sessionId)
                    .uniqueResult();
        } catch (Exception e) {
            log.error("Error findByIdWithDetails: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando detalle de sesión", e);
        }
    }

    @Override
    public WorkoutSession findLastSession(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<WorkoutSession> result = session.createQuery(
                            "from WorkoutSession where user.id = :uid " +
                                    "order by sessionDate desc", WorkoutSession.class)
                    .setParameter("uid", userId)
                    .setMaxResults(1)
                    .list();
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            log.error("Error findLastSession: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando última sesión", e);
        }
    }
}