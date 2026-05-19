import com.vitalhybrid.domain.model.StrengthSet;
import com.vitalhybrid.service.MetricsCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de MetricsCalculator.
 *
 * Demuestran la ventaja de los cálculos puros: cada test es
 * entrada → salida esperada, sin base de datos ni mocks.
 * Tolerancia (delta) en los assert de double por la naturaleza
 * de la aritmética de coma flotante.
 */
@DisplayName("MetricsCalculator - cálculos de rendimiento")
class MetricsCalculatorTest {

    private static final double DELTA = 0.01;

    // ── 1RM Epley ────────────────────────────────────────────────

    @Test
    @DisplayName("Epley: 100kg x 1 rep = 100kg (es el 1RM real)")
    void epley_singleRep_returnsWeight() {
        assertEquals(100.0, MetricsCalculator.epleyOneRepMax(100, 1), DELTA);
    }

    @Test
    @DisplayName("Epley: 100kg x 10 reps = 133.33kg")
    void epley_tenReps_correct() {
        // 100 * (1 + 10/30) = 100 * 1.3333 = 133.33
        assertEquals(133.33, MetricsCalculator.epleyOneRepMax(100, 10), DELTA);
    }

    @Test
    @DisplayName("Epley: 0 reps lanza excepción")
    void epley_zeroReps_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> MetricsCalculator.epleyOneRepMax(100, 0));
    }

    @Test
    @DisplayName("Epley: peso negativo lanza excepción")
    void epley_negativeWeight_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> MetricsCalculator.epleyOneRepMax(-50, 5));
    }

    // ── 1RM Brzycki ──────────────────────────────────────────────

    @Test
    @DisplayName("Brzycki: 100kg x 10 reps = 133.33kg")
    void brzycki_tenReps_correct() {
        // 100 * 36 / (37 - 10) = 3600 / 27 = 133.33
        assertEquals(133.33, MetricsCalculator.brzyckiOneRepMax(100, 10), DELTA);
    }

    @Test
    @DisplayName("Brzycki: 37 reps lanza excepción (división inválida)")
    void brzycki_37reps_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> MetricsCalculator.brzyckiOneRepMax(100, 37));
    }

    // ── Volumen ──────────────────────────────────────────────────

    @Test
    @DisplayName("Volumen de serie: 80kg x 8 reps = 640")
    void setVolume_correct() {
        assertEquals(640.0, MetricsCalculator.setVolume(80, 8), DELTA);
    }

    @Test
    @DisplayName("Volumen total excluye calentamientos y series fallidas")
    void totalVolume_excludesWarmupAndIncomplete() {
        StrengthSet warmup = new StrengthSet(1, 10, 40);
        warmup.setWarmup(true);

        StrengthSet work1 = new StrengthSet(2, 8, 80);   // 640
        StrengthSet work2 = new StrengthSet(3, 8, 80);   // 640

        StrengthSet failed = new StrengthSet(4, 5, 85);
        failed.setCompleted(false);                       // excluida

        double volume = MetricsCalculator.totalVolume(
                List.of(warmup, work1, work2, failed));

        // Solo work1 + work2 = 640 + 640 = 1280
        assertEquals(1280.0, volume, DELTA);
    }

    @Test
    @DisplayName("Volumen total de lista vacía = 0")
    void totalVolume_emptyList_returnsZero() {
        assertEquals(0.0, MetricsCalculator.totalVolume(List.of()), DELTA);
    }

    @Test
    @DisplayName("Volumen total de null = 0 (defensivo)")
    void totalVolume_null_returnsZero() {
        assertEquals(0.0, MetricsCalculator.totalVolume(null), DELTA);
    }

    // ── Intensidad relativa ──────────────────────────────────────

    @Test
    @DisplayName("Intensidad: 85kg sobre 1RM de 100kg = 85%")
    void relativeIntensity_correct() {
        assertEquals(85.0,
                MetricsCalculator.relativeIntensity(85, 100), DELTA);
    }

    // ── Running ──────────────────────────────────────────────────

    @Test
    @DisplayName("Ritmo: 1500s en 5km = 300 seg/km")
    void pace_correct() {
        assertEquals(300.0,
                MetricsCalculator.paceSecondsPerKm(1500, 5.0), DELTA);
    }

    @Test
    @DisplayName("Formato ritmo: 312 seg/km = '5:12'")
    void formatPace_correct() {
        assertEquals("5:12", MetricsCalculator.formatPace(312));
    }

    @Test
    @DisplayName("Formato ritmo: 0 o negativo = '--:--'")
    void formatPace_invalid_returnsPlaceholder() {
        assertEquals("--:--", MetricsCalculator.formatPace(0));
    }

    @Test
    @DisplayName("Velocidad: 10km en 1800s = 20 km/h")
    void speed_correct() {
        assertEquals(20.0,
                MetricsCalculator.speedKmh(10, 1800), DELTA);
    }

    // ── Composición corporal ─────────────────────────────────────

    @Test
    @DisplayName("IMC: 80kg, 180cm = 24.69")
    void bmi_correct() {
        // 80 / (1.8)^2 = 80 / 3.24 = 24.69
        assertEquals(24.69, MetricsCalculator.bmi(80, 180), DELTA);
    }

    @Test
    @DisplayName("Masa libre de grasa: 80kg al 15% = 68kg")
    void leanBodyMass_correct() {
        assertEquals(68.0,
                MetricsCalculator.leanBodyMass(80, 15), DELTA);
    }

    @Test
    @DisplayName("Masa libre de grasa: % inválido lanza excepción")
    void leanBodyMass_invalidPercent_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> MetricsCalculator.leanBodyMass(80, 150));
    }

    // ── Redondeo ─────────────────────────────────────────────────

    @Test
    @DisplayName("Redondeo: 133.3333 a 2 decimales = 133.33")
    void round_correct() {
        assertEquals(133.33, MetricsCalculator.round(133.3333, 2), DELTA);
    }
}
