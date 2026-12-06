package com.sami.alertas.domain.exception;

/** El umbral de magnitud de una configuracion esta fuera de [0, 10]. */
public class UmbralInvalidoException extends RuntimeException {

    public UmbralInvalidoException(String mensaje) {
        super(mensaje);
    }
}
