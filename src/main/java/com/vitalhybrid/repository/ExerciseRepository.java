package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.domain.enums.MuscleGroup;
import java.util.List;

public interface ExerciseRepository extends GenericRepository<Exercise, Long> {

    /** Ejercicios filtrados por grupo muscular. */
    List<Exercise> findByMuscleGroup(MuscleGroup muscleGroup);

    /** Solo ejercicios del catálogo base. */
    List<Exercise> findCatalogExercises();

    /** Solo ejercicios creados por el usuario. */
    List<Exercise> findCustomExercises();

    /** Búsqueda por nombre. */
    List<Exercise> searchByName(String partialName);
}