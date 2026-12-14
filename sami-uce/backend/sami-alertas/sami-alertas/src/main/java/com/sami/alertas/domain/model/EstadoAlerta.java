package com.sami.alertas.domain.model;

/**
 * Estado del agregado Alerta. Una alerta nace PROGRAMADA, puede enviarse o
 * fallar; el fallo habilita hasta tres reintentos.
 */
public enum EstadoAlerta {

    PROGRAMADA("programada"),
    ENVIADA("enviada"),
    FALLIDA("fallida");

    private final String etiqueta;

    EstadoAlerta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public static EstadoAlerta desdeEtiqueta(String etiqueta) {
        for (EstadoAlerta estado : values()) {
            if (estado.etiqueta.equalsIgnoreCase(etiqueta)
                    || estado.name().equalsIgnoreCase(etiqueta)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("El estado de la alerta no es valido");
    }

    public boolean esFinal() {
        return this == ENVIADA;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
