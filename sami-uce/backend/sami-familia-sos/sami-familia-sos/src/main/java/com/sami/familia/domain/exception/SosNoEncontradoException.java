package com.sami.familia.domain.exception;

/** El SOS solicitado no existe. */
public class SosNoEncontradoException extends RuntimeException {

    public SosNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
