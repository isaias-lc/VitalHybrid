package com.vitalhybrid.service;

import com.vitalhybrid.service.dto.ExerciseProgressDTO;
import com.vitalhybrid.service.dto.WeeklyStatsDTO;

import java.time.LocalDate;

/**
 * StatisticsService — generación de métricas y análisis de progreso.
 *
 * Servicio de solo consulta: no persiste ni modifica nada.
 * Su función es combinar los datos del histórico con el
 * MetricsCalculator para producir DTOs listos para la UI.
 */
public interface StatisticsService {

    /**
     * Estadísticas agregadas para una semana concreta.
     *
     * @param userId     usuario a consultar
     * @param weekStart  inicio de la semana (típicamente lunes)
     * @return DTO con totales de sesiones, volumen, distancia y duración
     */
    WeeklyStatsDTO getWeeklyStats(Long userId, LocalDate weekStart);

    /**
     * Estadísticas de la semana actual (lunes a domingo).
     */
    WeeklyStatsDTO getCurrentWeekStats(Long userId);

    /**
     * Curva de progresión de un ejercicio: fecha → 1RM estimado.
     * @param exerciseId ejercicio a analizar
     * @param userId     usuario propietario del histórico
     * @return DTO con la serie de puntos (fecha, 1RM, volumen)
     */
    ExerciseProgressDTO getExerciseProgress(Long exerciseId, Long userId);

    /**
     * Récord personal: mayor 1RM estimado alcanzado en un ejercicio.
     */
    double getPersonalRecord(Long exerciseId, Long userId);

    /**
     * Volumen total de entrenamiento en un rango de fechas.
     */
    double getTotalVolumeInRange(Long userId, LocalDate from, LocalDate to);
}