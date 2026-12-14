package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/familias/{id}/miembros. */
public record AgregarMiembroRequest(
        @NotBlank(message = "El nombre del miembro es obligatorio")
        @Size(max = 100, message = "El nombre del miembro no puede superar 100 caracteres")
        String nombre,

        @NotBlank(message = "El email del miembro es obligatorio")
        @Email(message = "El email del miembro no es valido")
        @Size(max = 200, message = "El email no puede superar 200 caracteres")
        String email,

        @NotNull(message = "El consentimiento de ubicacion es obligatorio")
        Boolean otorgado
) {
}
