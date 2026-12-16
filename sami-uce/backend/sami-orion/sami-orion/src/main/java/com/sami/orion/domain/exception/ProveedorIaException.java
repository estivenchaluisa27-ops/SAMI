package com.sami.orion.domain.exception;

/** El proveedor de IA fallo (timeout, 429, 5xx o respuesta inesperada). */
public class ProveedorIaException extends RuntimeException {

    public ProveedorIaException(String mensaje) {
        super(mensaje);
    }

    public ProveedorIaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
