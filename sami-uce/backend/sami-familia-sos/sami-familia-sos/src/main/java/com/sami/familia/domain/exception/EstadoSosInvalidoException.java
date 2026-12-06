package com.sami.familia.domain.exception;

/** La transicion solicitada no es valida para el estado actual del SOS. */
public class EstadoSosInvalidoException extends RuntimeException {

    public EstadoSosInvalidoException(String mensaje) {
        super(mensaje);
    }
}
