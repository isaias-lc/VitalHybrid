package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.RunningSession;
import com.vitalhybrid.domain.model.StrengthEntry;
import com.vitalhybrid.domain.model.WorkoutSession;
import com.vitalhybrid.domain.enums.SessionStatus;
import com.vitalhybrid.repository.UserRepository;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.repository.impl.UserRepositoryImpl;
import com.vitalhybrid.repository.impl.WorkoutSessionRepositoryImpl;
import com.vitalhybrid.service.MetricsCalculator;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * WorkoutServiceImpl — implementación del servicio central.
 *
 * Sigue el mismo patrón de implementación: validar → delegar en repositorios → calcular → devolver.
 */
public class WorkoutServiceImpl implements WorkoutService {

    private static final Logger log =
            LoggerFactory.getLogger(WorkoutServiceImpl.class);

    private final WorkoutSessionRepository sessionRepository;
    private final UserRepository userRepository;

    // Constructor de producción
    public WorkoutServiceImpl() {
        this.sessionRepository = new WorkoutSessionRepositoryImpl();
        this.userRepository = new UserRepositoryImpl();
    }

    // Constructor para tests
    public WorkoutServiceImpl(WorkoutSessionRepository sessionRepository,
                              UserRepository userRepository) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    @Override
    public WorkoutSession startSession(Long userId, WorkoutType type) {
        if (type == null) {
            throw new IllegalArgumentException("El tipo de sesión es obligatorio.");
        }

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "El usuario con ID " + userId + " no existe."));

        WorkoutSession session = new WorkoutSession(user, type);
        log.info("Iniciando sesión {} para usuario {}", type, userId);
        return sessionRepository.save(session);
    }

    @Override
    public WorkoutSession addStrengthExercise(Long sessionId, StrengthEntry entry) {
        WorkoutSession session = loadOpenSession(sessionId);

        if (entry == null || entry.getExercise() == null) {
            throw new IllegalArgumentException(
                    "La entrada de ejercicio o su ejercicio son nulos.");
        }
        if (entry.getOrderIndex() == null) {
            throw new IllegalArgumentException(
                    "La entrada debe traer su orderIndex asignado por el cliente.");
        }

        // Establecer la relación con la sesión
        entry.setWorkoutSession(session);

        // Persistir el entry directamente. El CascadeType.ALL
        try (org.hibernate.Session hibSession =
                     com.vitalhybrid.config.HibernateUtil.getSessionFactory().openSession()) {
            org.hibernate.Transaction tx = hibSession.beginTransaction();
            try {
                hibSession.persist(entry);
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }

        log.info("Añadido ejercicio {} (orden {}) a sesión {}",
                entry.getExercise().getName(), entry.getOrderIndex(), sessionId);
        return session;
    }

    @Override
    public WorkoutSession addRunningData(Long sessionId, RunningSession running) {
        WorkoutSession session = loadOpenSession(sessionId);

        if (running == null) {
            throw new IllegalArgumentException("Los datos de running son nulos.");
        }
        if (session.hasRunning()) {
            throw new IllegalStateException(
                    "La sesión ya tiene datos de running registrados.");
        }

        // Calcula el ritmo medio antes de persistir
        running.calculatePace();

        running.setWorkoutSession(session);

        // Persistimos el RunningSession directamente, igual que con addStrengthExercise.
        try (org.hibernate.Session hibSession =
                     com.vitalhybrid.config.HibernateUtil.getSessionFactory().openSession()) {
            org.hibernate.Transaction tx = hibSession.beginTransaction();
            try {
                hibSession.persist(running);
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        }

        log.info("Añadidos datos de running ({} km) a sesión {}",
                running.getDistanceKm(), sessionId);
        return session;
    }

    @Override
    public WorkoutSession completeSession(Long sessionId) {
        WorkoutSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalStateException(
                        "La sesión con ID " + sessionId + " no existe."));

        session.complete(); // cambia estado y calcula duración
        log.info("Sesión {} completada. Duración: {} min",
                sessionId, session.getDurationMinutes());
        return sessionRepository.save(session);
    }

    @Override
    public Optional<WorkoutSession> getSessionDetail(Long sessionId) {
        WorkoutSession session = sessionRepository.findByIdWithDetails(sessionId);
        return Optional.ofNullable(session);
    }

    @Override
    public List<SessionSummaryDTO> getHistory(Long userId) {
        return sessionRepository.findHistoryAsDtos(userId);
    }

    @Override
    public void deleteSession(Long sessionId) {
        WorkoutSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalStateException(
                        "La sesión con ID " + sessionId + " no existe."));

        sessionRepository.delete(session);
        log.info("Sesión {} eliminada.", sessionId);
    }

    // ── Helpers privados ─────────────────────────────────────────

    /**
     * Carga una sesión y verifica que está abierta (IN_PROGRESS).
     * No se pueden añadir ejercicios a una sesión ya finalizada.
     */
    private WorkoutSession loadOpenSession(Long sessionId) {
        //WorkoutSession session = sessionRepository.findByIdWithDetails(sessionId);
          WorkoutSession session = sessionRepository.findById(sessionId).orElseThrow();

        if (session == null) {
            throw new IllegalStateException(
                    "La sesión con ID " + sessionId + " no existe.");
        }
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "No se puede modificar una sesión que no está en progreso.");
        }
        return session;
    }

    /**
     * Convierte una WorkoutSession en su DTO de resumen,
     * calculando el volumen total con MetricsCalculator.
     */
    /*private SessionSummaryDTO toSummaryDTO(WorkoutSession s) {
        double totalVolume = s.getStrengthEntries().stream()
                .flatMap(e -> e.getSets().stream())
                .filter(set -> !set.isWarmup() && set.isCompleted())
                .mapToDouble(set -> set.getWeight() * set.getReps())
                .sum();

        return new SessionSummaryDTO(
                s.getId(),
                s.getSessionDate(),
                s.getSessionType(),
                s.getStrengthEntries().size(),
                MetricsCalculator.round(totalVolume, 2),
                s.getDurationMinutes(),
                s.hasRunning()
        );
    }*/
}
