package com.sami.familia.domain.model;

/**
 * Identidad de un miembro dentro del agregado Familia. Se valida dentro del
 * dominio.
 */
public record MiembroId(String valor) {

    public MiembroId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id del miembro es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException("El id del miembro no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
