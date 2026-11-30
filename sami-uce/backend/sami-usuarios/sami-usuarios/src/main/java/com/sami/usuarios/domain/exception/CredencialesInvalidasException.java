package com.sami.usuarios.domain.exception;

/** Email o contrasena incorrectos. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
