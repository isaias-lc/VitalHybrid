package com.vitalhybrid.viewmodel;

import com.vitalhybrid.domain.enums.SessionStatus;
import com.vitalhybrid.domain.enums.WorkoutType;
import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.domain.model.WorkoutSession;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * WorkoutSessionViewModel — estado completo de una sesión en curso.

 * El controlador no manipula directamente lo que se ve: cambia este
 * ViewModel, y la UI atada por binding se actualiza sola.
 */
public class WorkoutSessionViewModel {

    // ── Identidad y metadatos ───────────────────────────────────
    private final ObjectProperty<Long> sessionId = new SimpleObjectProperty<>();
    private final ObjectProperty<WorkoutType> sessionType = new SimpleObjectProperty<>();
    private final ObjectProperty<SessionStatus> status =
            new SimpleObjectProperty<>(SessionStatus.IN_PROGRESS);
    private final ObjectProperty<LocalDateTime> startedAt = new SimpleObjectProperty<>();

    // ── Contenido ───────────────────────────────────────────────
    private final ObservableList<EntryViewModel> entries =
            FXCollections.observableArrayList();

    // ── Métricas derivadas ─────────
    private final DoubleProperty totalVolume = new SimpleDoubleProperty(0.0);

    /**
     * Inicia una sesión nueva con el tipo indicado.
     */
    public void startNew(WorkoutType type) {
        sessionId.set(null);
        sessionType.set(type);
        status.set(SessionStatus.IN_PROGRESS);
        startedAt.set(LocalDateTime.now());
        entries.clear();
        recalculateVolume();
    }

    /**
     * Carga el estado desde una entidad existente (por ejemplo,
     * al reanudar una sesión IN_PROGRESS).
     */
    public void loadFrom(WorkoutSession session) {
        sessionId.set(session.getId());
        sessionType.set(session.getSessionType());
        status.set(session.getStatus());
        startedAt.set(session.getStartedAt());
        entries.clear();
        recalculateVolume();
    }

    /**
     * Añade un ejercicio al final de la sesión.
     */
    public EntryViewModel addExercise(Exercise exercise) {
        int nextOrder = entries.size() + 1;
        EntryViewModel entry = new EntryViewModel(exercise, nextOrder);
        entries.add(entry);
        recalculateVolume();
        return entry;
    }

    public void removeEntry(EntryViewModel entry) {
        entries.remove(entry);
        renumberEntries();
        recalculateVolume();
    }

    private void renumberEntries() {
        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).orderIndexProperty().set(i + 1);
        }
    }

    /**
     * Recalcula el volumen total sumando los volúmenes de cada ejercicio.
     */
    public void recalculateVolume() {
        double total = entries.stream()
                .mapToDouble(EntryViewModel::calculateVolume)
                .sum();
        totalVolume.set(total);
    }

    /**
     * Duración transcurrida desde el inicio, en minutos.
     */
    public long elapsedMinutes() {
        if (startedAt.get() == null) return 0;
        return Duration.between(startedAt.get(), LocalDateTime.now()).toMinutes();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    // ── Properties ────
    public ObjectProperty<Long> sessionIdProperty() { return sessionId; }
    public ObjectProperty<WorkoutType> sessionTypeProperty() { return sessionType; }
    public ObjectProperty<SessionStatus> statusProperty() { return status; }
    public ObjectProperty<LocalDateTime> startedAtProperty() { return startedAt; }
    public ObservableList<EntryViewModel> getEntries() { return entries; }
    public DoubleProperty totalVolumeProperty() { return totalVolume; }

    // ── Getters  ──────────────────────────────────
    public WorkoutType getSessionType() { return sessionType.get(); }
    public SessionStatus getStatus() { return status.get(); }
    public LocalDateTime getStartedAt() { return startedAt.get(); }
    public double getTotalVolume() { return totalVolume.get(); }
}