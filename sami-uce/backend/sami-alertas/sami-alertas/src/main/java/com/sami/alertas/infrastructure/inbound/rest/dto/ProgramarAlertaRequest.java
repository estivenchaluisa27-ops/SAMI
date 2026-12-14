package com.sami.alertas.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/alertas. */
public record ProgramarAlertaRequest(
        @NotBlank(message = "La referencia al sismo es obligatoria")
        @Size(max = 100, message = "La referencia al sismo no puede superar 100 caracteres")
        String sismoReferencia,

        @NotNull(message = "La magnitud es obligatoria")
        Double magnitud,

        @Size(max = 100, message = "La region no puede superar 100 caracteres")
        String region
) {
}
