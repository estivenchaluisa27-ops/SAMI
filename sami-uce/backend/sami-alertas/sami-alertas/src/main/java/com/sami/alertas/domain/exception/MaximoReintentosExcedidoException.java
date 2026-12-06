package com.sami.alertas.domain.exception;

/** La alerta agoto sus tres reintentos permitidos. */
public class MaximoReintentosExcedidoException extends RuntimeException {

    public MaximoReintentosExcedidoException(String mensaje) {
        super(mensaje);
    }
}
