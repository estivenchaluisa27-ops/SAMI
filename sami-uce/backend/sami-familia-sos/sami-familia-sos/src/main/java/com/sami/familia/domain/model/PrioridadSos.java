package com.sami.familia.domain.model;

/**
 * Prioridad declarada por el ciudadano al activar el SOS. Ecuador es un pais
 * sismico: ALTA se reserva para riesgo inmediato sobre personas.
 */
public enum PrioridadSos {

    ALTA("alta", 3),
    MEDIA("media", 2),
    BAJA("baja", 1);

    private final String etiqueta;
    private final int peso;

    PrioridadSos(String etiqueta, int peso) {
        this.etiqueta = etiqueta;
        this.peso = peso;
    }

    public static PrioridadSos desdeEtiqueta(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            throw new IllegalArgumentException("La prioridad del SOS es obligatoria");
        }
        for (PrioridadSos prioridad : values()) {
            if (prioridad.etiqueta.equalsIgnoreCase(etiqueta)
                    || prioridad.name().equalsIgnoreCase(etiqueta)) {
                return prioridad;
            }
        }
        throw new IllegalArgumentException("La prioridad debe ser alta, media o baja");
    }

    public String etiqueta() {
        return etiqueta;
    }

    public int peso() {
        return peso;
    }
}
