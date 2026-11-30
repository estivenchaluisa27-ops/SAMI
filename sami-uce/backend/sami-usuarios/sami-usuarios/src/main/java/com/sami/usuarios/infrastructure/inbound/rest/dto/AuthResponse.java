package com.sami.usuarios.infrastructure.inbound.rest.dto;

public record AuthResponse(
        String token,
        String tipo,
        UsuarioDTO usuario
) {
}
