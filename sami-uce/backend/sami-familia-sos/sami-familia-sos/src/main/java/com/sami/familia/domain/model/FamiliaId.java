package com.sami.familia.domain.model;

/**
 * Identidad del agregado Familia. Se valida dentro del dominio, no en el
 * controlador.
 */
public record FamiliaId(String valor) {

    public FamiliaId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id de la familia es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException("El id de la familia no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
