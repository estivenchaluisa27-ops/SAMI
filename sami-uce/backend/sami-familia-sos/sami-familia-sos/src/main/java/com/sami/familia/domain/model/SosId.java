package com.sami.familia.domain.model;

/**
 * Identidad del agregado Sos. Se valida dentro del dominio.
 */
public record SosId(String valor) {

    public SosId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id del SOS es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException("El id del SOS no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
