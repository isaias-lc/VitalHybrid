package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.repository.ExerciseRepository;
import org.hibernate.Session;
import java.util.List;

public class ExerciseRepositoryImpl
        extends AbstractHibernateRepository<Exercise, Long>
        implements ExerciseRepository {

    public ExerciseRepositoryImpl() {
        super(Exercise.class);
    }

    @Override
    public List<Exercise> findByMuscleGroup(MuscleGroup muscleGroup) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Exercise where muscleGroup = :mg order by name",
                            Exercise.class)
                    .setParameter("mg", muscleGroup)
                    .list();
        } catch (Exception e) {
            log.error("Error findByMuscleGroup: {}", e.getMessage(), e);
            throw new RuntimeException("Error filtrando ejercicios", e);
        }
    }

    @Override
    public List<Exercise> findCatalogExercises() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Exercise where isCustom = false order by name",
                            Exercise.class)
                    .list();
        } catch (Exception e) {
            log.error("Error findCatalogExercises: {}", e.getMessage(), e);
            throw new RuntimeException("Error listando catálogo", e);
        }
    }

    @Override
    public List<Exercise> findCustomExercises() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Exercise where isCustom = true order by name",
                            Exercise.class)
                    .list();
        } catch (Exception e) {
            log.error("Error findCustomExercises: {}", e.getMessage(), e);
            throw new RuntimeException("Error listando ejercicios propios", e);
        }
    }

    @Override
    public List<Exercise> searchByName(String partialName) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Exercise where lower(name) like :term order by name",
                            Exercise.class)
                    .setParameter("term", "%" + partialName.toLowerCase() + "%")
                    .list();
        } catch (Exception e) {
            log.error("Error searchByName: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando ejercicios", e);
        }
    }
}