package com.sami.usuarios.domain.port;

/** Puerto para emitir y validar tokens de sesion (JWT en esta version). */
public interface TokenPort {

    String generar(String email, String rol);

    boolean esValido(String token);

    String extraerEmail(String token);
}
