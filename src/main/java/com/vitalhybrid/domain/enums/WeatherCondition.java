package com.vitalhybrid.domain.enums;

/**
 * WeatherCondition — condiciones meteorológicas posibles
 * durante una sesión de cardio al aire libre.
 *
 * Cada valor lleva asociada una etiqueta en español para
 * presentación directa en la UI sin tener que mapear desde
 * un controlador.

 */
public enum WeatherCondition {

    SUNNY("Soleado"),
    CLOUDY("Nublado"),
    RAINY("Lluvia"),
    COLD("Frío"),
    HOT("Calor"),
    WINDY("Viento");

    private final String label;

    WeatherCondition(String label) {
        this.label = label;
    }

    /** Etiqueta legible en español para mostrar en la UI. */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}