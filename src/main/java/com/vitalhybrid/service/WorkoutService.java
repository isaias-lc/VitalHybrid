package com.vitalhybrid.service;

import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.RunningSession;
import com.vitalhybrid.domain.model.StrengthEntry;
import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.service.dto.SessionSummaryDTO;

import java.util.List;
import java.util.Optional;

/**
 * WorkoutService — lógica de negocio del registro de entrenamientos.
 *
 * Es el servicio central de la aplicación. Crea el ciclo de vida
 * completo de una sesión: creación, adición de ejercicios/cardio,
 * finalización, consulta e historial.

 */
public interface WorkoutService {

    /**
     * Inicia una nueva sesión de entrenamiento en estado IN_PROGRESS.
     */
    WorkoutSession startSession(Long userId, WorkoutType type);

    /**
     * Añade un ejercicio de fuerza a una sesión.
     */
    WorkoutSession addStrengthExercise(Long sessionId, StrengthEntry entry);

    /**
     * Añade datos de running a una sesión.
     */
    WorkoutSession addRunningData(Long sessionId, RunningSession running);

    /**
     * Finaliza una sesión: estado COMPLETED y cálculo de duración.
     */
    WorkoutSession completeSession(Long sessionId);

    /**
     * Recupera una sesión con TODAS sus relaciones cargadas (entries, sets, running).
     */
    Optional<WorkoutSession> getSessionDetail(Long sessionId);

    /**
     * Devuelve el historial del usuario como DTOs.
     */
    List<SessionSummaryDTO> getHistory(Long userId);

    /**
     * Elimina una sesión y, en cascada sus entradas y sets.
     */
    void deleteSession(Long sessionId);
}
