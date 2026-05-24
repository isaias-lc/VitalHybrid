package com.vitalhybrid.repository.impl;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;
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

    @Override
    public WeeklyStatsDTO findWeeklyStatsAsDto(Long userId, LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            String hql = """
                select new com.vitalhybrid.service.dto.WeeklyStatsDTO(
                    :weekStart,
                    :weekEnd,
                    cast(count(distinct ws.id) as integer),
                    cast(count(distinct case
                        when ws.sessionType = com.vitalhybrid.domain.enums.WorkoutType.STRENGTH
                          or ws.sessionType = com.vitalhybrid.domain.enums.WorkoutType.MIXED
                        then ws.id else null end) as integer),
                    cast(count(distinct case
                        when ws.sessionType = com.vitalhybrid.domain.enums.WorkoutType.RUNNING
                          or ws.sessionType = com.vitalhybrid.domain.enums.WorkoutType.MIXED
                        then ws.id else null end) as integer),
                    coalesce(sum(case
                        when st.warmup = false and st.completed = true
                        then st.weight * st.reps
                        else 0.0
                    end), 0.0),
                    coalesce(sum(distinct case
                        when rs.id is not null then rs.distanceKm
                        else 0.0
                    end), 0.0),
                    cast(coalesce(sum(distinct
                        case when ws.durationMinutes is not null
                             then ws.durationMinutes else 0 end), 0) as integer)
                )
                from WorkoutSession ws
                left join ws.strengthEntries se
                left join se.sets st
                left join ws.runningSession rs
                where ws.user.id = :uid
                  and ws.sessionDate between :weekStart and :weekEnd
                """;

            WeeklyStatsDTO result = session.createQuery(hql, WeeklyStatsDTO.class)
                    .setParameter("uid", userId)
                    .setParameter("weekStart", weekStart)
                    .setParameter("weekEnd", weekEnd)
                    .uniqueResult();

            // Si no hay sesiones, la query devuelve un DTO con todos los
            // campos a cero, lo cual ya es correcto para mostrar.
            return result != null ? result :
                    new WeeklyStatsDTO(weekStart, weekEnd, 0, 0, 0, 0.0, 0.0, 0);

        } catch (Exception e) {
            log.error("Error findWeeklyStatsAsDto: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando estadísticas semanales", e);
        }
    }

    @Override
    public List<ExerciseProgressDTO.ProgressPoint> findProgressPointsAsDtos(
            Long userId, Long exerciseId) {

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Por cada sesión donde aparece el ejercicio, calcula:
            //   - El peso máximo levantado en serie efectiva (top set)
            //   - Las reps de esa serie
            //   - El volumen total del ejercicio en esa sesión
            // El 1RM lo calculamos en Java a partir del top set
            // porque la fórmula Epley es compleja de expresar en JPQL.
            String hql = """
                select ws.sessionDate,
                       max(case
                           when st.warmup = false and st.completed = true
                           then st.weight else 0.0 end),
                       coalesce(sum(case
                           when st.warmup = false and st.completed = true
                           then st.weight * st.reps else 0.0 end), 0.0)
                from WorkoutSession ws
                join ws.strengthEntries se
                join se.sets st
                where ws.user.id = :uid
                  and se.exercise.id = :eid
                group by ws.sessionDate, ws.id
                order by ws.sessionDate asc
                """;

            @SuppressWarnings("unchecked")
            List<Object[]> rows = session.createQuery(hql)
                    .setParameter("uid", userId)
                    .setParameter("eid", exerciseId)
                    .list();

            return rows.stream()
                    .map(row -> {
                        LocalDate date = (LocalDate) row[0];
                        Double topWeight = (Double) row[1];
                        Double volume = (Double) row[2];

                        if (topWeight == null || topWeight == 0.0) return null;

                        double oneRm = topWeight * (1 + 5.0 / 30.0);

                        return new ExerciseProgressDTO.ProgressPoint(
                                date,
                                Math.round(oneRm * 100.0) / 100.0,
                                volume != null ? volume : 0.0);
                    })
                    .filter(p -> p != null)
                    .toList();

        } catch (Exception e) {
            log.error("Error findProgressPointsAsDtos: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando progresión", e);
        }
    }


}
