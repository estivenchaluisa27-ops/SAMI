package com.sami.familia.domain.exception;

/** La familia solicitada no existe. */
public class FamiliaNoEncontradaException extends RuntimeException {

    public FamiliaNoEncontradaException(String mensaje) {
        super(mensaje);
    }
}
