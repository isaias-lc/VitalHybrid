package com.vitalhybrid.viewmodel;

import com.vitalhybrid.domain.enums.WeatherCondition;
import com.vitalhybrid.domain.model.RunningSession;
import javafx.beans.property.*;

/**
 * RunningSessionViewModel — capa de presentación del panel de cardio.
 *
 * Envuelve {@link RunningSession} con properties observables de JavaFX,
 * habilitando binding directo desde el FXML.
 */
public class RunningSessionViewModel {

    // ── Properties esenciales (siempre visibles en la UI) ──────
    private final DoubleProperty distanceKm = new SimpleDoubleProperty(0.0);
    private final IntegerProperty hours = new SimpleIntegerProperty(0);
    private final IntegerProperty minutes = new SimpleIntegerProperty(0);
    private final IntegerProperty seconds = new SimpleIntegerProperty(0);

    // ── Properties opcionales (datos adicionales) ──────────────
    private final ObjectProperty<Double> avgHeartRate = new SimpleObjectProperty<>(null);
    private final ObjectProperty<Integer> elevationGainM = new SimpleObjectProperty<>(null);
    private final StringProperty routeName = new SimpleStringProperty("");
    private final ObjectProperty<WeatherCondition> weatherCondition =
            new SimpleObjectProperty<>(null);

    // ── Properties derivadas (solo lectura desde la UI) ────────
    private final ReadOnlyDoubleWrapper paceSeconds = new ReadOnlyDoubleWrapper(0.0);
    private final ReadOnlyStringWrapper paceLabel = new ReadOnlyStringWrapper("--:--");

    /**
     * Constructor por defecto. Inicializa los listeners que mantienen
     * actualizado el ritmo medio cuando cambian distancia o duración.
     */
    public RunningSessionViewModel() {
        // Listeners reactivos: cada vez que cambia distancia o cualquier
        // componente de la duración, se recalcula el ritmo automáticamente.
        distanceKm.addListener((obs, oldVal, newVal) -> recalculatePace());
        hours.addListener((obs, oldVal, newVal) -> recalculatePace());
        minutes.addListener((obs, oldVal, newVal) -> recalculatePace());
        seconds.addListener((obs, oldVal, newVal) -> recalculatePace());
    }

    /**
     * Suma las tres componentes de duración para obtener el total en segundos.
     */
    public int getDurationSeconds() {
        return hours.get() * 3600 + minutes.get() * 60 + seconds.get();
    }

    /**
     * Recalcula el ritmo medio. Se invoca automáticamente vía listeners
     * cuando cambian distancia o duración.
     */
    private void recalculatePace() {
        double dist = distanceKm.get();
        int totalSec = getDurationSeconds();

        if (dist <= 0 || totalSec <= 0) {
            paceSeconds.set(0.0);
            paceLabel.set("--:--");
            return;
        }

        double pacePerKm = totalSec / dist;
        paceSeconds.set(pacePerKm);

        int paceInt = (int) pacePerKm;
        paceLabel.set(String.format("%d:%02d min/km", paceInt / 60, paceInt % 60));
    }

    /**
     * Construye una entidad {@link RunningSession} a partir del estado
     * actual del ViewModel, lista para persistir.
     */
    public RunningSession toEntity() {
        RunningSession entity = new RunningSession();
        entity.setDistanceKm(distanceKm.get());
        entity.setDurationSeconds(getDurationSeconds());
        entity.setAvgHeartRate(avgHeartRate.get());
        entity.setElevationGainM(elevationGainM.get());

        // Convertimos cadena vacía a null para no guardar basura
        String route = routeName.get();
        entity.setRouteName(route == null || route.isBlank() ? null : route.trim());

        entity.setWeatherCondition(weatherCondition.get());
        entity.calculatePace();
        return entity;
    }

    /**
     * Resetea el ViewModel a su estado inicial. Se usa tras finalizar
     * una sesión para limpiar el formulario.
     */
    public void reset() {
        distanceKm.set(0.0);
        hours.set(0);
        minutes.set(0);
        seconds.set(0);
        avgHeartRate.set(null);
        elevationGainM.set(null);
        routeName.set("");
        weatherCondition.set(null);
    }

    /**
     * Indica si el ViewModel tiene los datos mínimos (distancia y
     * duración) para considerarse una sesión válida de cardio.
     */
    public boolean hasValidData() {
        return distanceKm.get() > 0 && getDurationSeconds() > 0;
    }

    public DoubleProperty distanceKmProperty() { return distanceKm; }
    public IntegerProperty hoursProperty() { return hours; }
    public IntegerProperty minutesProperty() { return minutes; }
    public IntegerProperty secondsProperty() { return seconds; }
    public ObjectProperty<Double> avgHeartRateProperty() { return avgHeartRate; }
    public ObjectProperty<Integer> elevationGainMProperty() { return elevationGainM; }
    public StringProperty routeNameProperty() { return routeName; }
    public ObjectProperty<WeatherCondition> weatherConditionProperty() {
        return weatherCondition;
    }
    public ReadOnlyDoubleProperty paceSecondsProperty() {
        return paceSeconds.getReadOnlyProperty();
    }
    public ReadOnlyStringProperty paceLabelProperty() {
        return paceLabel.getReadOnlyProperty();
    }
}