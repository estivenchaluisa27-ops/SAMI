package com.sami.alertas.domain.model;

/**
 * Identidad del agregado ConfigAlerta. Se valida dentro del dominio.
 */
public record ConfigAlertaId(String valor) {

    public ConfigAlertaId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id de la configuracion es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException(
                    "El id de la configuracion no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
