package com.sami.alertas.domain.exception;

/** La alerta solicitada no existe. */
public class AlertaNoEncontradaException extends RuntimeException {

    public AlertaNoEncontradaException(String mensaje) {
        super(mensaje);
    }
}
