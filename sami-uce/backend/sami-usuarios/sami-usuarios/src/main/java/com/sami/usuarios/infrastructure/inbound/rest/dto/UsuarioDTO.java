package com.sami.usuarios.infrastructure.inbound.rest.dto;

import com.sami.usuarios.domain.model.Usuario;

import java.time.Instant;

public record UsuarioDTO(
        Long id,
        String nombre,
        String email,
        String rol,
        Instant fechaRegistro
) {
    public static UsuarioDTO de(Usuario u) {
        return new UsuarioDTO(
                u.getId(),
                u.getNombre(),
                u.getEmail(),
                u.getRol() == null ? null : u.getRol().name(),
                u.getFechaRegistro()
        );
    }
}
