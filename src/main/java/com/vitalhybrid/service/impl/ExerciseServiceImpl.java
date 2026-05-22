package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.repository.ExerciseRepository;
import com.vitalhybrid.repository.impl.ExerciseRepositoryImpl;
import com.vitalhybrid.service.ExerciseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;

public class ExerciseServiceImpl implements ExerciseService {

    private static final Logger log = LoggerFactory.getLogger(ExerciseServiceImpl.class);

    private final ExerciseRepository repository;

    public ExerciseServiceImpl() {
        this.repository = new ExerciseRepositoryImpl();
    }

    public ExerciseServiceImpl(ExerciseRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Exercise> getAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Exercise::getName))
                .toList();
    }

    @Override
    public List<Exercise> getCatalogExercises() {
        return repository.findCatalogExercises();
    }

    @Override
    public List<Exercise> getCustomExercises() {
        return repository.findCustomExercises();
    }

    @Override
    public List<Exercise> getByMuscleGroup(MuscleGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("El grupo muscular es obligatorio.");
        }
        return repository.findByMuscleGroup(group);
    }

    @Override
    public Exercise createCustom(String name, MuscleGroup group,
                                 ExerciseType type, String description,
                                 String secondaryMuscles) {
        validate(name, group, type);

        // Evitar duplicados por nombre — la entidad tiene @Column(unique=true)
        boolean exists = repository.findAll().stream()
                .anyMatch(e -> e.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            throw new IllegalArgumentException(
                    "Ya existe un ejercicio con el nombre '" + name.trim() + "'.");
        }

        Exercise ex = new Exercise(name.trim(), group, type);
        ex.setDescription(description);
        ex.setSecondaryMuscles(secondaryMuscles);
        ex.setCustom(true);

        log.info("Creando ejercicio personalizado: {}", name);
        return repository.save(ex);
    }

    private void validate(String name, MuscleGroup group, ExerciseType type) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("El nombre no puede superar los 100 caracteres.");
        }
        if (group == null) {
            throw new IllegalArgumentException("Debes seleccionar un grupo muscular.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Debes seleccionar un tipo de ejercicio.");
        }
    }
}
