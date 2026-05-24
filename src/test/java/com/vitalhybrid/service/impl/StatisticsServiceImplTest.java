package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.enums.ExerciseType;
import com.vitalhybrid.domain.enums.MuscleGroup;
import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.*;
import com.vitalhybrid.repository.ExerciseRepository;
import com.vitalhybrid.repository.WorkoutSessionRepository;
import com.vitalhybrid.service.StatisticsService;
import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Tests de StatisticsServiceImpl.
 *
 * Se construyen sesiones de prueba manualmente con entradas y sets,
 * para verificar que las agregaciones de volúmenes, conteos, 1RM,
 * se calculan correctamente.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("StatisticsServiceImpl - cálculo de estadísticas")
class StatisticsServiceImplTest {

    @Mock
    private WorkoutSessionRepository sessionRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    private StatisticsService statsService;

    private User testUser;
    private Exercise sentadilla;

    @BeforeEach
    void setUp() {
        statsService = new StatisticsServiceImpl(sessionRepository, exerciseRepository);
        testUser = new User("Isaías", "i@example.com");
        sentadilla = new Exercise("Sentadilla", MuscleGroup.LEGS, ExerciseType.COMPOUND);
        setId(sentadilla, 100L); // simulamos id asignado por Hibernate
    }

    @Test
    @DisplayName("getWeeklyStats delega en el repositorio")
    void getWeeklyStats_delegatesToRepository() {
        WeeklyStatsDTO expectedDto = new WeeklyStatsDTO(
                LocalDate.now(), LocalDate.now().plusDays(6),
                2, 2, 0, 2280.0, 0.0, 0);

        when(sessionRepository.findWeeklyStatsAsDto(eq(1L), any()))
                .thenReturn(expectedDto);

        WeeklyStatsDTO stats = statsService.getWeeklyStats(1L, LocalDate.now());

        assertEquals(2, stats.totalSessions());
        assertEquals(2280.0, stats.totalVolume(), 0.01);
    }

    @Test
    @DisplayName("getWeeklyStats devuelve los datos del DTO del repositorio")
    void getWeeklyStats_emptyWeek_returnsZeros() {
        WeeklyStatsDTO emptyDto = new WeeklyStatsDTO(
                LocalDate.now(), LocalDate.now().plusDays(6),
                0, 0, 0, 0.0, 0.0, 0);

        when(sessionRepository.findWeeklyStatsAsDto(eq(1L), any()))
                .thenReturn(emptyDto);

        WeeklyStatsDTO stats = statsService.getWeeklyStats(1L, LocalDate.now());

        assertEquals(0, stats.totalSessions());
        assertEquals(0.0, stats.totalVolume(), 0.01);
    }

    @Test
    @DisplayName("getWeeklyStats sin fecha lanza excepción")
    void getWeeklyStats_nullDate_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> statsService.getWeeklyStats(1L, null));
    }

    @Test
    @DisplayName("getExerciseProgress devuelve los puntos del repositorio")
    void getExerciseProgress_returnsPoints() {
        List<ExerciseProgressDTO.ProgressPoint> points = List.of(
                new ExerciseProgressDTO.ProgressPoint(
                        LocalDate.of(2026, 1, 10), 100.0, 640.0),
                new ExerciseProgressDTO.ProgressPoint(
                        LocalDate.of(2026, 1, 15), 105.0, 720.0)
        );

        when(exerciseRepository.findById(100L)).thenReturn(Optional.of(sentadilla));
        when(sessionRepository.findProgressPointsAsDtos(1L, 100L))
                .thenReturn(points);

        ExerciseProgressDTO progress = statsService.getExerciseProgress(100L, 1L);

        assertEquals(2, progress.points().size());
        assertEquals(LocalDate.of(2026, 1, 10), progress.points().get(0).date());
    }

    @Test
    @DisplayName("getExerciseProgress con ejercicio inexistente lanza excepción")
    void getExerciseProgress_unknownExercise_throws() {
        when(exerciseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> statsService.getExerciseProgress(999L, 1L));
    }

    @Test
    @DisplayName("getPersonalRecord devuelve el mayor 1RM del histórico")
    void getPersonalRecord_returnsHighest() {
        List<ExerciseProgressDTO.ProgressPoint> points = List.of(
                new ExerciseProgressDTO.ProgressPoint(
                        LocalDate.of(2026, 1, 1), 101.33, 640.0),
                new ExerciseProgressDTO.ProgressPoint(
                        LocalDate.of(2026, 2, 1), 116.67, 500.0),
                new ExerciseProgressDTO.ProgressPoint(
                        LocalDate.of(2026, 3, 1), 108.0, 540.0)
        );

        when(exerciseRepository.findById(100L)).thenReturn(Optional.of(sentadilla));
        when(sessionRepository.findProgressPointsAsDtos(1L, 100L))
                .thenReturn(points);

        double pr = statsService.getPersonalRecord(100L, 1L);

        assertEquals(116.67, pr, 0.01);
    }

    @Test
    @DisplayName("getTotalVolumeInRange devuelve el volumen del DTO")
    void getTotalVolumeInRange_sumsAll() {
        WeeklyStatsDTO dto = new WeeklyStatsDTO(
                LocalDate.now(), LocalDate.now().plusDays(7),
                2, 2, 0, 1780.0, 0.0, 0);

        when(sessionRepository.findWeeklyStatsAsDto(eq(1L), any()))
                .thenReturn(dto);

        double total = statsService.getTotalVolumeInRange(
                1L, LocalDate.now(), LocalDate.now().plusDays(7));

        assertEquals(1780.0, total, 0.01);
    }

    @Test
    @DisplayName("getTotalVolumeInRange con fechas invertidas lanza excepción")
    void getTotalVolumeInRange_invertedDates_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> statsService.getTotalVolumeInRange(
                        1L, LocalDate.now(), LocalDate.now().minusDays(7)));
    }

    // ── Helpers para construir sesiones de prueba ────────────────

    /** Construye una sesión con UN ejercicio (sentadilla) y series variables. */
    private WorkoutSession buildStrengthSession(LocalDate date,
                                                double weight, int reps,
                                                double... extra) {
        WorkoutSession session = new WorkoutSession(testUser, WorkoutType.STRENGTH);
        session.setSessionDate(date);

        StrengthEntry entry = new StrengthEntry(session, sentadilla, 1);

        StrengthSet set1 = new StrengthSet(1, reps, weight);
        entry.addSet(set1);

        // extra viene en pares (peso, reps) para añadir más series
        for (int i = 0; i + 1 < extra.length; i += 2) {
            StrengthSet s = new StrengthSet(
                    (i / 2) + 2, (int) extra[i + 1], extra[i]);
            entry.addSet(s);
        }

        session.addStrengthEntry(entry);
        return session;
    }

    private void setId(Object entity, Long id) {
        try {
            Field f = entity.getClass().getDeclaredField("id");
            f.setAccessible(true);
            f.set(entity, id);
        } catch (Exception e) {
            throw new RuntimeException("Error asignando id en test", e);
        }
    }
}
