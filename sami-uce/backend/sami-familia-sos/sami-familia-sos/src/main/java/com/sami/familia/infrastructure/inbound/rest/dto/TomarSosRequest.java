package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de PUT /api/sos/{id}/tomar. */
public record TomarSosRequest(
        @NotBlank(message = "El id del rescatista es obligatorio")
        String rescatistaId
) {
}
