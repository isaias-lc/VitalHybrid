package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.enums.SessionStatus;
import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.*;
import com.vitalhybrid.repository.UserRepository;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.service.WorkoutService;
import com.vitalhybrid.service.dto.SessionSummaryDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests de WorkoutServiceImpl.
 *
 * Dos repositorios mockeados (sesión y usuario). Se verifica
 * la lógica de gestión sin tocar la base de datos.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WorkoutServiceImpl - registro de entrenamientos")
class WorkoutServiceImplTest {

    @Mock
    private WorkoutSessionRepository sessionRepository;

    @Mock
    private UserRepository userRepository;

    private WorkoutService workoutService;

    private User testUser;

    @BeforeEach
    void setUp() {
        workoutService = new WorkoutServiceImpl(sessionRepository, userRepository);
        testUser = new User("Isaías", "i@example.com");
    }

    @Test
    @DisplayName("startSession crea una sesión para un usuario existente")
    void startSession_validUser_creates() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(sessionRepository.save(any(WorkoutSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        WorkoutSession result =
                workoutService.startSession(1L, WorkoutType.STRENGTH);

        assertNotNull(result);
        assertEquals(WorkoutType.STRENGTH, result.getSessionType());
        assertEquals(SessionStatus.IN_PROGRESS, result.getStatus());
        verify(sessionRepository).save(any(WorkoutSession.class));
    }

    @Test
    @DisplayName("startSession con usuario inexistente lanza excepción")
    void startSession_noUser_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> workoutService.startSession(99L, WorkoutType.STRENGTH));

        verify(sessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("startSession sin tipo lanza excepción")
    void startSession_nullType_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> workoutService.startSession(1L, null));
    }

    @Test
    @DisplayName("addStrengthExercise requiere orderIndex asignado")
    void addStrengthExercise_assignsOrder() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        session.setStatus(SessionStatus.IN_PROGRESS);

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(WorkoutSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Exercise ex = new Exercise("Sentadilla", MuscleGroup.LEGS, ExerciseType.COMPOUND);
        StrengthEntry entry = new StrengthEntry();
        entry.setExercise(ex);
        entry.setOrderIndex(1);  // el cliente debe asignarlo

        workoutService.addStrengthExercise(1L, entry);

        assertEquals(1, entry.getOrderIndex());
        assertEquals(session, entry.getWorkoutSession());
    }

    @Test
    @DisplayName("addStrengthExercise sin orderIndex lanza excepción")
    void addStrengthExercise_noOrderIndex_throws() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        session.setStatus(SessionStatus.IN_PROGRESS);

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        Exercise ex = new Exercise("Sentadilla", MuscleGroup.LEGS, ExerciseType.COMPOUND);
        StrengthEntry entry = new StrengthEntry();
        entry.setExercise(ex);
        // sin setOrderIndex

        assertThrows(IllegalArgumentException.class,
                () -> workoutService.addStrengthExercise(1L, entry));
    }

    @Test
    @DisplayName("addStrengthExercise sobre sesión cerrada lanza excepción")
    void addStrengthExercise_closedSession_throws() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        session.setStatus(SessionStatus.COMPLETED);

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        Exercise ex = new Exercise("Press", MuscleGroup.CHEST, ExerciseType.COMPOUND);
        StrengthEntry entry = new StrengthEntry();
        entry.setExercise(ex);
        entry.setOrderIndex(1);

        assertThrows(IllegalStateException.class,
                () -> workoutService.addStrengthExercise(1L, entry));
    }

    @Test
    @DisplayName("addRunningData rechaza duplicar running en la sesión")
    void addRunningData_alreadyHasRunning_throws() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.MIXED);
        session.setStatus(SessionStatus.IN_PROGRESS);
        session.setRunningSession(new RunningSession(5.0, 1500));

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        RunningSession otra = new RunningSession(10.0, 3000);

        assertThrows(IllegalStateException.class,
                () -> workoutService.addRunningData(1L, otra));
    }

    @Test
    @DisplayName("completeSession marca COMPLETED y calcula duración")
    void completeSession_marksCompleted() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(WorkoutSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        WorkoutSession result = workoutService.completeSession(1L);

        assertEquals(SessionStatus.COMPLETED, result.getStatus());
    }

    @Test
    @DisplayName("getHistory devuelve DTOs con volumen calculado")
    void getHistory_returnsDtosWithVolume() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        session.setSessionDate(LocalDate.now());

        Exercise ex = new Exercise("Sentadilla", MuscleGroup.LEGS, ExerciseType.COMPOUND);
        StrengthEntry entry = new StrengthEntry(session, ex, 1);
        StrengthSet set1 = new StrengthSet(1, 8, 80); // 640
        StrengthSet set2 = new StrengthSet(2, 8, 80); // 640
        entry.addSet(set1);
        entry.addSet(set2);
        session.addStrengthEntry(entry);

        when(sessionRepository.findByUserOrderByDateDesc(1L))
                .thenReturn(List.of(session));

        List<SessionSummaryDTO> history = workoutService.getHistory(1L);

        assertEquals(1, history.size());
        assertEquals(1280.0, history.get(0).totalVolume(), 0.01);
        assertEquals(1, history.get(0).exerciseCount());
    }

    @Test
    @DisplayName("deleteSession inexistente lanza excepción")
    void deleteSession_notFound_throws() {
        when(sessionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> workoutService.deleteSession(99L));

        verify(sessionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("getSessionDetail devuelve la sesión con detalles")
    void getSessionDetail_returnsSession() {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        when(sessionRepository.findByIdWithDetails(1L)).thenReturn(session);

        Optional<WorkoutSession> result = workoutService.getSessionDetail(1L);

        assertTrue(result.isPresent());
    }
}
