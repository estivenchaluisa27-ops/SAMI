package com.sami.orion.domain.exception;

/** El servicio de sismos no respondio o devolvio una respuesta invalida. */
public class SismosNoDisponiblesException extends RuntimeException {

    public SismosNoDisponiblesException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public SismosNoDisponiblesException(String mensaje) {
        super(mensaje);
    }
}
