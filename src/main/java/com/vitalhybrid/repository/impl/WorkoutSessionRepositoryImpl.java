package com.vitalhybrid.repository.impl;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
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

    @Override
    public List<SessionSummaryDTO> findHistoryAsDtos(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // JPQL con constructor de DTO.
            String hql = """
                select new com.vitalhybrid.service.dto.SessionSummaryDTO(
                    ws.id,
                    ws.sessionDate,
                    ws.sessionType,
                    cast(count(distinct se.id) as integer),
                    coalesce(sum(case
                        when set.warmup = false and set.completed = true
                        then set.weight * set.reps
                        else 0.0
                    end), 0.0),
                    ws.durationMinutes,
                    case when ws.runningSession is not null then true else false end
                )
                from WorkoutSession ws
                left join ws.strengthEntries se
                left join se.sets set
                where ws.user.id = :uid
                group by ws.id, ws.sessionDate, ws.sessionType,
                         ws.durationMinutes, ws.runningSession
                order by ws.sessionDate desc, ws.id desc
                """;

            return session.createQuery(hql, SessionSummaryDTO.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findHistoryAsDtos: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando historial", e);
        }
    }
}
