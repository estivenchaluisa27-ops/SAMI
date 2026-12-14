package com.sami.familia.domain.exception;

/** Una familia no puede superar el maximo de tres miembros. */
public class MaximoMiembrosExcedidoException extends RuntimeException {

    public MaximoMiembrosExcedidoException(String mensaje) {
        super(mensaje);
    }
}
