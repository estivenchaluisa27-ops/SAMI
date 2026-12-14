package com.sami.familia.domain.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidad Miembro dentro del agregado Familia.
 *
 * <p>Guarda el consentimiento LOPDP y la ultima ubicacion compartida. La
 * frescura se deriva del Instant de actualizacion; no se persiste como
 * campo. Los cambios devuelven una copia nueva para conservar la
 * inmutabilidad del agregado.</p>
 */
public final class Miembro {

    private static final int LONGITUD_MAXIMA_NOMBRE = 100;

    private final MiembroId id;
    private final String nombre;
    private final Email contacto;
    private final Coordenada ultimaUbicacion;
    private final Instant ultimaActualizacion;
    private final ConsentimientoUbicacion consentimiento;

    private Miembro(MiembroId id,
                    String nombre,
                    Email contacto,
                    Coordenada ultimaUbicacion,
                    Instant ultimaActualizacion,
                    ConsentimientoUbicacion consentimiento) {
        this.id = Objects.requireNonNull(id, "El id del miembro es obligatorio");
        this.nombre = validarNombre(nombre);
        this.contacto = Objects.requireNonNull(contacto, "El contacto del miembro es obligatorio");
        this.consentimiento = Objects.requireNonNull(consentimiento,
                "El consentimiento de ubicacion es obligatorio");
        if ((ultimaUbicacion == null) != (ultimaActualizacion == null)) {
            throw new IllegalArgumentException(
                    "La ubicacion y su fecha de actualizacion deben registrarse juntas");
        }
        this.ultimaUbicacion = ultimaUbicacion;
        this.ultimaActualizacion = ultimaActualizacion;
    }

    /** Crea un miembro recien agregado, todavia sin ubicacion conocida. */
    public static Miembro nuevo(MiembroId id,
                                String nombre,
                                Email contacto,
                                ConsentimientoUbicacion consentimiento) {
        return new Miembro(id, nombre, contacto, null, null, consentimiento);
    }

    /** Reconstruye un miembro ya persistido. No genera eventos. */
    public static Miembro rehidratar(MiembroId id,
                                     String nombre,
                                     Email contacto,
                                     Coordenada ultimaUbicacion,
                                     Instant ultimaActualizacion,
                                     ConsentimientoUbicacion consentimiento) {
        return new Miembro(id, nombre, contacto, ultimaUbicacion, ultimaActualizacion, consentimiento);
    }

    /** Devuelve una copia con la ubicacion mas reciente compartida. */
    public Miembro conUbicacion(Coordenada coordenada, Instant momento) {
        return new Miembro(id, nombre, contacto,
                Objects.requireNonNull(coordenada, "La coordenada es obligatoria"),
                Objects.requireNonNull(momento, "La fecha de la ubicacion es obligatoria"),
                consentimiento);
    }

    /** Devuelve una copia con otro estado de consentimiento. */
    public Miembro conConsentimiento(ConsentimientoUbicacion nuevoConsentimiento) {
        return new Miembro(id, nombre, contacto,
                ultimaUbicacion, ultimaActualizacion,
                Objects.requireNonNull(nuevoConsentimiento,
                        "El consentimiento de ubicacion es obligatorio"));
    }

    /** Frescura para las barras verde/ambar del prototipo. */
    public FrescuraUbicacion frescura(Instant ahora) {
        return FrescuraUbicacion.de(ultimaActualizacion, ahora);
    }

    public boolean tieneUbicacion() {
        return ultimaUbicacion != null;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del miembro es obligatorio");
        }
        String limpio = nombre.trim();
        if (limpio.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new IllegalArgumentException(
                    "El nombre del miembro no puede superar " + LONGITUD_MAXIMA_NOMBRE + " caracteres");
        }
        return limpio;
    }

    public MiembroId getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Email getContacto() {
        return contacto;
    }

    public Coordenada getUltimaUbicacion() {
        return ultimaUbicacion;
    }

    public Instant getUltimaActualizacion() {
        return ultimaActualizacion;
    }

    public ConsentimientoUbicacion getConsentimiento() {
        return consentimiento;
    }
}
