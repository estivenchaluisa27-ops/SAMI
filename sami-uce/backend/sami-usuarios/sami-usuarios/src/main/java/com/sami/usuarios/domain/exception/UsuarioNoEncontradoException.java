package com.sami.usuarios.domain.exception;

/** El usuario solicitado no existe. */
public class UsuarioNoEncontradoException extends RuntimeException {

    public UsuarioNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
