package com.vitalhybrid.viewmodel;

import com.vitalhybrid.domain.model.Exercise;
import com.vitalhybrid.domain.model.StrengthEntry;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * EntryViewModel — estado observable de un ejercicio dentro de la sesión.
 *
 * Cada ejercicio añadido a la sesión genera uno de estos.
 *
 * El volumen total de la entrada se calcula sumando los volúmenes efectivos
 * de sus series.
 */
public class EntryViewModel {

    private final Exercise exercise;
    private final IntegerProperty orderIndex = new SimpleIntegerProperty();
    private final ObservableList<SetViewModel> sets = FXCollections.observableArrayList();

    public EntryViewModel(Exercise exercise, int orderIndex) {
        this.exercise = exercise;
        this.orderIndex.set(orderIndex);
        // Toda entrada nace con una serie vacía para que el usuario
        // tenga dónde escribir directamente.
        addSet();
    }

    /** Añade una serie nueva al final */
    public SetViewModel addSet() {
        int nextNumber = sets.size() + 1;
        SetViewModel set = new SetViewModel(nextNumber);
        sets.add(set);
        return set;
    }

    /** Elimina una serie y renumera las restantes. */
    public void removeSet(SetViewModel set) {
        sets.remove(set);
        renumberSets();
    }

    private void renumberSets() {
        for (int i = 0; i < sets.size(); i++) {
            sets.get(i).setNumberProperty().set(i + 1);
        }
    }

    /**
     * Suma los volúmenes efectivos de todas las series de este ejercicio.
     */
    public double calculateVolume() {
        return sets.stream()
                .mapToDouble(SetViewModel::effectiveVolume)
                .sum();
    }

    /**
     * Convierte este ViewModel en una entidad StrengthEntry para persistir,
     * con todas sus series ya cargadas.
     */
    public StrengthEntry toEntity() {
        StrengthEntry entry = new StrengthEntry();
        entry.setExercise(exercise);
        entry.setOrderIndex(orderIndex.get());
        for (SetViewModel sv : sets) {
            entry.addSet(sv.toEntity());
        }
        return entry;
    }

    // ── Acceso ──────────────────────────────────────────────────
    public Exercise getExercise() { return exercise; }
    public IntegerProperty orderIndexProperty() { return orderIndex; }
    public ObservableList<SetViewModel> getSets() { return sets; }
    public int getOrderIndex() { return orderIndex.get(); }
}