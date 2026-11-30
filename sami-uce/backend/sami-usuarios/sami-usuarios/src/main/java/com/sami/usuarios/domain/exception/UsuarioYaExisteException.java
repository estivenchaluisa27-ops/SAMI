package com.sami.usuarios.domain.exception;

/** El email ya esta registrado. */
public class UsuarioYaExisteException extends RuntimeException {

    public UsuarioYaExisteException(String mensaje) {
        super(mensaje);
    }
}
