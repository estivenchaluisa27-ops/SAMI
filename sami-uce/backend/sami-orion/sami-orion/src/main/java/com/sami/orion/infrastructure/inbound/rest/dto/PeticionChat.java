package com.sami.orion.infrastructure.inbound.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Contrato de POST /api/orion/chat.
 * El historial es opcional y nunca supera 6 turnos.
 */
public record PeticionChat(
        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 500, message = "El mensaje admite como maximo 500 caracteres")
        String mensaje,

        @Size(max = 6, message = "El historial admite como maximo 6 turnos")
        List<@Valid TurnoChatRequest> historial,

        String ambito) {
}
