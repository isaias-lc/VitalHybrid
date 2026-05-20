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
    @DisplayName("getWeeklyStats agrega correctamente volumen y conteos")
    void getWeeklyStats_aggregatesCorrectly() {
        WorkoutSession s1 = buildStrengthSession(LocalDate.now(), 80, 8, 80, 8); // 1280
        WorkoutSession s2 = buildStrengthSession(LocalDate.now(), 100, 5, 100, 5); // 1000

        when(sessionRepository.findByDateRange(eq(1L), any(), any()))
                .thenReturn(List.of(s1, s2));

        WeeklyStatsDTO stats = statsService.getWeeklyStats(1L, LocalDate.now());

        assertEquals(2, stats.totalSessions());
        assertEquals(2, stats.strengthSessions());
        assertEquals(0, stats.runningSessions());
        assertEquals(2280.0, stats.totalVolume(), 0.01);
    }

    @Test
    @DisplayName("getWeeklyStats con sesiones vacías devuelve ceros")
    void getWeeklyStats_emptyWeek_returnsZeros() {
        when(sessionRepository.findByDateRange(eq(1L), any(), any()))
                .thenReturn(List.of());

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
    @DisplayName("getExerciseProgress construye curva ordenada cronológicamente")
    void getExerciseProgress_ordersChronologically() {
        WorkoutSession s1 = buildStrengthSession(LocalDate.of(2026, 1, 10), 80, 8);
        WorkoutSession s2 = buildStrengthSession(LocalDate.of(2026, 1, 20), 85, 6);
        WorkoutSession s3 = buildStrengthSession(LocalDate.of(2026, 1, 15), 82, 7);

        when(exerciseRepository.findById(100L)).thenReturn(Optional.of(sentadilla));
        when(sessionRepository.findByUserOrderByDateDesc(1L))
                .thenReturn(List.of(s2, s3, s1)); // desordenadas

        ExerciseProgressDTO progress =
                statsService.getExerciseProgress(100L, 1L);

        assertEquals(3, progress.points().size());
        assertEquals(LocalDate.of(2026, 1, 10), progress.points().get(0).date());
        assertEquals(LocalDate.of(2026, 1, 15), progress.points().get(1).date());
        assertEquals(LocalDate.of(2026, 1, 20), progress.points().get(2).date());
    }

    @Test
    @DisplayName("getExerciseProgress con ejercicio inexistente lanza excepción")
    void getExerciseProgress_unknownExercise_throws() {
        when(exerciseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> statsService.getExerciseProgress(999L, 1L));
    }

    @Test
    @DisplayName("getPersonalRecord devuelve el mayor 1RM estimado")
    void getPersonalRecord_returnsHighest() {
        WorkoutSession s1 = buildStrengthSession(LocalDate.of(2026, 1, 1), 80, 8);
        WorkoutSession s2 = buildStrengthSession(LocalDate.of(2026, 2, 1), 100, 5);
        WorkoutSession s3 = buildStrengthSession(LocalDate.of(2026, 3, 1), 90, 6);

        when(exerciseRepository.findById(100L)).thenReturn(Optional.of(sentadilla));
        when(sessionRepository.findByUserOrderByDateDesc(1L))
                .thenReturn(List.of(s1, s2, s3));

        double pr = statsService.getPersonalRecord(100L, 1L);

        assertEquals(116.67, pr, 0.01);
    }

    @Test
    @DisplayName("getTotalVolumeInRange suma todas las sesiones del rango")
    void getTotalVolumeInRange_sumsAll() {
        WorkoutSession s1 = buildStrengthSession(LocalDate.now(), 80, 8, 80, 8); // 1280
        WorkoutSession s2 = buildStrengthSession(LocalDate.now(), 100, 5);       // 500

        when(sessionRepository.findByDateRange(eq(1L), any(), any()))
                .thenReturn(List.of(s1, s2));

        double total = statsService.getTotalVolumeInRange(
                1L, LocalDate.now().minusDays(7), LocalDate.now());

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
