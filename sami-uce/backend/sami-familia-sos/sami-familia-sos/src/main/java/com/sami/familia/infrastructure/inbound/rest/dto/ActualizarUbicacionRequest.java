package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotNull;

/** Cuerpo de PUT /api/familias/{id}/miembros/{miembroId}/ubicacion. */
public record ActualizarUbicacionRequest(
        @NotNull(message = "La latitud es obligatoria")
        Double latitud,

        @NotNull(message = "La longitud es obligatoria")
        Double longitud
) {
}
