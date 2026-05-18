package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.Routine;
import com.vitalhybrid.repository.RoutineRepository;
import org.hibernate.Session;
import java.util.List;

public class RoutineRepositoryImpl
        extends AbstractHibernateRepository<Routine, Long>
        implements RoutineRepository {

    public RoutineRepositoryImpl() {
        super(Routine.class);
    }

    @Override
    public List<Routine> findByUser(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Routine where user.id = :uid order by createdAt desc",
                            Routine.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findByUser: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando rutinas", e);
        }
    }

    @Override
    public List<Routine> findActiveByUser(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Routine where user.id = :uid and active = true " +
                                    "order by createdAt desc", Routine.class)
                    .setParameter("uid", userId)
                    .list();
        } catch (Exception e) {
            log.error("Error findActiveByUser: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando rutinas activas", e);
        }
    }

    @Override
    public Routine findByIdWithExercises(Long routineId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "select distinct r from Routine r " +
                                    "left join fetch r.routineExercises re " +
                                    "left join fetch re.exercise " +
                                    "where r.id = :rid", Routine.class)
                    .setParameter("rid", routineId)
                    .uniqueResult();
        } catch (Exception e) {
            log.error("Error findByIdWithExercises: {}", e.getMessage(), e);
            throw new RuntimeException("Error cargando rutina con ejercicios", e);
        }
    }
}
