package com.sami.alertas.domain.exception;

/** La transicion solicitada no es valida para el estado actual de la alerta. */
public class EstadoAlertaInvalidoException extends RuntimeException {

    public EstadoAlertaInvalidoException(String mensaje) {
        super(mensaje);
    }
}
