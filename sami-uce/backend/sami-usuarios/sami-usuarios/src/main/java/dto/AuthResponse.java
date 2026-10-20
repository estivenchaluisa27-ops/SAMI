package com.sami.usuarios.dto;

public record AuthResponse(
        String token,
        String tipo,
        UsuarioDTO usuario
) {
}