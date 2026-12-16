package com.sami.orion.infrastructure.inbound.rest.dto;

import com.sami.orion.domain.model.RolMensaje;
import com.sami.orion.domain.model.TurnoChat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Un turno del historial que envia el navegador (maximo 500 caracteres). */
public record TurnoChatRequest(
        @NotBlank(message = "El rol del turno es obligatorio")
        @Pattern(regexp = "usuario|asistente", message = "El rol debe ser usuario o asistente")
        String rol,

        @NotBlank(message = "El contenido del turno es obligatorio")
        @Size(max = 500, message = "Cada turno admite como maximo 500 caracteres")
        String contenido) {

    public TurnoChat aDominio() {
        return new TurnoChat(RolMensaje.desde(rol), contenido);
    }
}
