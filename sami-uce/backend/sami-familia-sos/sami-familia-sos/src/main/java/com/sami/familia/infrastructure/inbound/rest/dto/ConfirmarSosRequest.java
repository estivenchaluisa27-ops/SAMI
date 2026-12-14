package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/sos/{id}/confirmar. Segundo paso anti-disparo. */
public record ConfirmarSosRequest(
        @NotBlank(message = "El token de confirmacion es obligatorio")
        String tokenConfirmacion
) {
}
