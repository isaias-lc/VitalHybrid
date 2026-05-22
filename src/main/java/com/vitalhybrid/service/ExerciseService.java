package com.vitalhybrid.service;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.model.Exercise;

import java.util.List;

/**
 * ExerciseService — gestión del catálogo de ejercicios.
 */
public interface ExerciseService {

    /** Devuelve todos los ejercicios ordenados por nombre. */
    List<Exercise> getAll();

    /** Solo los del catálogo base */
    List<Exercise> getCatalogExercises();

    /** Solo los creados por el usuario. */
    List<Exercise> getCustomExercises();

    /** Filtrados por grupo muscular. */
    List<Exercise> getByMuscleGroup(MuscleGroup group);

    /**Crea un ejercicio personalizado. */
    Exercise createCustom(String name, MuscleGroup group,
                          ExerciseType type, String description,
                          String secondaryMuscles);
}