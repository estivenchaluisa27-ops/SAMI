package com.sami.familia.domain.model;

/**
 * Estado del agregado Sos. El flujo anti-disparo accidental es:
 * PENDIENTE_CONFIRMACION -> PENDIENTE -> EN_PROCESO -> ATENDIDO.
 * La cancelacion solo se permite mientras el SOS no fue tomado.
 */
public enum EstadoSos {

    PENDIENTE_CONFIRMACION("pendiente de confirmacion"),
    PENDIENTE("pendiente"),
    EN_PROCESO("en proceso"),
    ATENDIDO("atendido"),
    CANCELADO("cancelado");

    private final String etiqueta;

    EstadoSos(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public static EstadoSos desdeEtiqueta(String etiqueta) {
        for (EstadoSos estado : values()) {
            if (estado.etiqueta.equalsIgnoreCase(etiqueta)
                    || estado.name().equalsIgnoreCase(etiqueta)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("El estado del SOS no es valido");
    }

    /** Un SOS atendido o cancelado ya no admite transiciones. */
    public boolean esFinal() {
        return this == ATENDIDO || this == CANCELADO;
    }

    /** Solo se cancela antes de que un rescatista tome el SOS. */
    public boolean permiteCancelacion() {
        return this == PENDIENTE_CONFIRMACION || this == PENDIENTE;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
