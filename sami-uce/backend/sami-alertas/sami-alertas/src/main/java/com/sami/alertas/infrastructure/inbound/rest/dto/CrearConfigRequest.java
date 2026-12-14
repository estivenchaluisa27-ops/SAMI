package com.sami.alertas.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/alertas/config. */
public record CrearConfigRequest(
        @NotNull(message = "El umbral de magnitud es obligatorio")
        Double umbralMagnitud,

        @Size(max = 100, message = "La region no puede superar 100 caracteres")
        String region,

        @NotNull(message = "El estado activo es obligatorio")
        Boolean activo
) {
}
