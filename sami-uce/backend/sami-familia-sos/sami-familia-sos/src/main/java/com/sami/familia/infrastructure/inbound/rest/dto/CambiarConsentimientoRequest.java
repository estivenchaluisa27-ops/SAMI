package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/familias/{id}/miembros/{miembroId}/consentimiento. */
public record CambiarConsentimientoRequest(
        @NotNull(message = "El estado del consentimiento es obligatorio")
        Boolean otorgado
) {
}
