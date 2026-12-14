package com.sami.familia.domain.model;

/**
 * Objeto de valor: consentimiento explicito para compartir ubicacion (LOPDP).
 *
 * <p>Nace apagado o encendido segun la decision del miembro y puede revocarse
 * en cualquier momento. Mientras este revocado, el miembro no recibe
 * notificaciones masivas del SOS ni comparte su ultima ubicacion.</p>
 */
public record ConsentimientoUbicacion(boolean otorgado) {

    public static ConsentimientoUbicacion concedido() {
        return new ConsentimientoUbicacion(true);
    }

    public static ConsentimientoUbicacion revocado() {
        return new ConsentimientoUbicacion(false);
    }

    /** Nombre de negocio: el miembro acepta compartir su ubicacion. */
    public boolean permiteCompartir() {
        return otorgado;
    }
}
