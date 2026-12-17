package com.sami.orion.domain.model;

/**
 * Ambito geografico de una consulta a ORION.
 *
 * <p>A diferencia de la API de sismos (que conserva "mundo" por
 * compatibilidad), ORION usa Ecuador por defecto: es el publico principal de
 * SAMI y evita que una pregunta sin pais se responda con eventos globales.</p>
 */
public enum AmbitoConsulta {

    ECUADOR("ecuador", "Ecuador"),
    MUNDO("mundo", "Mundo");

    public static final AmbitoConsulta POR_DEFECTO = ECUADOR;

    private final String etiqueta;
    private final String nombreVisible;

    AmbitoConsulta(String etiqueta, String nombreVisible) {
        this.etiqueta = etiqueta;
        this.nombreVisible = nombreVisible;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public String nombreVisible() {
        return nombreVisible;
    }

    public static AmbitoConsulta desde(String valor) {
        if (valor == null || valor.isBlank()) {
            return POR_DEFECTO;
        }
        String limpio = valor.trim();
        for (AmbitoConsulta ambito : values()) {
            if (ambito.etiqueta.equalsIgnoreCase(limpio)) {
                return ambito;
            }
        }
        throw new IllegalArgumentException("El parametro ambito debe ser ecuador o mundo");
    }
}
