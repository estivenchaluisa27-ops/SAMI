package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de POST /api/sos. Primer paso del flujo anti-disparo. */
public record ActivarSosRequest(
        @NotBlank(message = "El id de la familia es obligatorio")
        String familiaId,

        @NotBlank(message = "El email del ciudadano es obligatorio")
        @Email(message = "El email del ciudadano no es valido")
        String ciudadano,

        @NotNull(message = "La latitud es obligatoria")
        Double latitud,

        @NotNull(message = "La longitud es obligatoria")
        Double longitud,

        @NotBlank(message = "La prioridad es obligatoria")
        String prioridad
) {
}
