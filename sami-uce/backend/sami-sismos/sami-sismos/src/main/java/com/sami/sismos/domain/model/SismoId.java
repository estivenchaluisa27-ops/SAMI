package com.sami.sismos.domain.model;

/**
 * Identidad del agregado Sismo. Es el id publico de la fuente (USGS) y se
 * valida dentro del dominio, no en el controlador.
 */
public record SismoId(String valor) {

    public SismoId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id del sismo es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException("El id del sismo no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
