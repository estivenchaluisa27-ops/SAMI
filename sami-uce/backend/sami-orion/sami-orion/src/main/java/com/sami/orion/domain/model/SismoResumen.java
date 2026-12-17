package com.sami.orion.domain.model;

import java.time.Instant;

/**
 * Vista minima de un sismo para el contexto de ORION. El lugar se sanea:
 * sin saltos de linea, sin tabuladores y con longitud acotada, porque se
 * inserta en el texto que se envia al proveedor de IA.
 */
public record SismoResumen(String id,
                           double magnitud,
                           String lugar,
                           Instant tiempo,
                           double profundidad) {

    private static final int MAX_LUGAR = 160;
    private static final int MAX_ID = 80;

    public SismoResumen {
        id = id == null || id.isBlank() ? "sin-id" : id.trim();
        if (id.length() > MAX_ID) {
            id = id.substring(0, MAX_ID);
        }
        if (!Double.isFinite(magnitud)) {
            throw new IllegalArgumentException("La magnitud debe ser un numero finito");
        }
        lugar = lugar == null ? "" : lugar.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (lugar.isEmpty()) {
            lugar = "Ubicacion no disponible";
        }
        if (lugar.length() > MAX_LUGAR) {
            lugar = lugar.substring(0, MAX_LUGAR);
        }
        if (tiempo == null) {
            throw new IllegalArgumentException("La hora del sismo es obligatoria");
        }
        if (!Double.isFinite(profundidad)) {
            profundidad = 0.0;
        }
    }
}
