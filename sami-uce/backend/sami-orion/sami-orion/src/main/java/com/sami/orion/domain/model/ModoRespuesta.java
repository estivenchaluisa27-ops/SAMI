package com.sami.orion.domain.model;

/** Como se construyo la respuesta de ORION. */
public enum ModoRespuesta {

    DATOS("datos"),
    IA("ia");

    private final String etiqueta;

    ModoRespuesta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
