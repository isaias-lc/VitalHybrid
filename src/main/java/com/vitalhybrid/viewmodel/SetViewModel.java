package com.vitalhybrid.viewmodel;

import com.vitalhybrid.domain.model.StrengthSet;
import javafx.beans.property.*;

/**
 * SetViewModel — estado observable de una serie individual.
 */
public class SetViewModel {

    private final IntegerProperty setNumber = new SimpleIntegerProperty();
    private final IntegerProperty reps = new SimpleIntegerProperty(0);
    private final DoubleProperty weight = new SimpleDoubleProperty(0.0);
    private final BooleanProperty warmup = new SimpleBooleanProperty(false);
    private final BooleanProperty completed = new SimpleBooleanProperty(false);

    public SetViewModel(int setNumber) {
        this.setNumber.set(setNumber);
    }

    /**
     * Vuelca el estado actual en una entidad StrengthSet
     * lista para persistir.
     */
    public StrengthSet toEntity() {
        StrengthSet set = new StrengthSet(setNumber.get(), reps.get(), weight.get());
        set.setWarmup(warmup.get());
        set.setCompleted(completed.get());
        return set;
    }

    /**
     * Volumen efectivo de esta serie.
     * Devuelve 0 si es calentamiento o no está completada
     */
    public double effectiveVolume() {
        if (warmup.get() || !completed.get()) return 0.0;
        return weight.get() * reps.get();
    }

    // ── Properties (acceso para bindings desde el FXML) ─────────
    public IntegerProperty setNumberProperty() { return setNumber; }
    public IntegerProperty repsProperty() { return reps; }
    public DoubleProperty weightProperty() { return weight; }
    public BooleanProperty warmupProperty() { return warmup; }
    public BooleanProperty completedProperty() { return completed; }

    // ── Getters convencionales para uso desde Java puro ─────────
    public int getSetNumber() { return setNumber.get(); }
    public int getReps() { return reps.get(); }
    public double getWeight() { return weight.get(); }
    public boolean isWarmup() { return warmup.get(); }
    public boolean isCompleted() { return completed.get(); }
}
