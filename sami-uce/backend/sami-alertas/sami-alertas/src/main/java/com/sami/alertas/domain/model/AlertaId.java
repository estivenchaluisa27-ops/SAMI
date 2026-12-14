package com.sami.alertas.domain.model;

/**
 * Identidad del agregado Alerta. Se valida dentro del dominio, no en el
 * controlador.
 */
public record AlertaId(String valor) {

    public AlertaId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El id de la alerta es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() > 100) {
            throw new IllegalArgumentException("El id de la alerta no puede superar 100 caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
