package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.RunningSession;
import com.vitalhybrid.repository.RunningSessionRepository;
import org.hibernate.Session;
import java.util.List;

public class RunningSessionRepositoryImpl
        extends AbstractHibernateRepository<RunningSession, Long>
        implements RunningSessionRepository {

    public RunningSessionRepositoryImpl() {
        super(RunningSession.class);
    }

    @Override
    public List<RunningSession> findByUserOrderByDate(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "select rs from RunningSession rs " +
                                    "join rs.workoutSession ws " +
                                    "where ws.user.id = :uid " +
                                    "order by ws.sessionDate asc", RunningSession.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findByUserOrderByDate: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando sesiones de running", e);
        }
    }
}
