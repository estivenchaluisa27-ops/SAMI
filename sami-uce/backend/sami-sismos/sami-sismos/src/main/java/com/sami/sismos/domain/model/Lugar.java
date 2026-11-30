package com.sami.sismos.domain.model;

/**
 * Objeto de valor: descripcion textual del lugar del sismo. Si la fuente no
 * lo informa, el dominio usa una descripcion por defecto.
 */
public record Lugar(String valor) {

    public static final String SIN_DESCRIPCION = "Ubicacion no disponible";

    public Lugar {
        if (valor == null || valor.isBlank()) {
            valor = SIN_DESCRIPCION;
        }
        valor = valor.trim();
        if (valor.length() > 300) {
            valor = valor.substring(0, 300);
        }
    }
}
