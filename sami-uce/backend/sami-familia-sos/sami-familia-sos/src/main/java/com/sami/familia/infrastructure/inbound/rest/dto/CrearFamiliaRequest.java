package com.sami.familia.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/familias. Solo valida formato; las reglas viven en el dominio. */
public record CrearFamiliaRequest(
        @NotBlank(message = "El nombre de la familia es obligatorio")
        @Size(max = 100, message = "El nombre de la familia no puede superar 100 caracteres")
        String nombre,

        @NotBlank(message = "El email del propietario es obligatorio")
        @Email(message = "El email del propietario no es valido")
        @Size(max = 200, message = "El email no puede superar 200 caracteres")
        String propietario
) {
}
