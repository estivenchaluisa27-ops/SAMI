package com.sami.alertas.domain.model;

import com.sami.alertas.domain.exception.UmbralInvalidoException;

import java.util.Objects;
import java.util.UUID;

/**
 * Agregado raiz ConfigAlerta: decide a partir de que magnitud se dispara una
 * alerta en una region. El umbral se protege en el dominio.
 */
public final class ConfigAlerta {

    public static final double UMBRAL_MINIMO = 0.0;
    public static final double UMBRAL_MAXIMO = 10.0;
    public static final String REGION_NACIONAL = "TODAS";

    private static final int LONGITUD_MAXIMA_REGION = 100;

    private final ConfigAlertaId id;
    private final double umbralMagnitud;
    private final String region;
    private boolean activo;

    private ConfigAlerta(ConfigAlertaId id,
                         double umbralMagnitud,
                         String region,
                         boolean activo) {
        this.id = Objects.requireNonNull(id, "El id de la configuracion es obligatorio");
        if (!Double.isFinite(umbralMagnitud)
                || umbralMagnitud < UMBRAL_MINIMO
                || umbralMagnitud > UMBRAL_MAXIMO) {
            throw new UmbralInvalidoException(
                    "El umbral de magnitud debe estar entre " + UMBRAL_MINIMO
                            + " y " + UMBRAL_MAXIMO);
        }
        this.umbralMagnitud = umbralMagnitud;
        if (region == null || region.isBlank()) {
            this.region = REGION_NACIONAL;
        } else {
            String limpia = region.trim();
            if (limpia.length() > LONGITUD_MAXIMA_REGION) {
                throw new IllegalArgumentException(
                        "La region no puede superar " + LONGITUD_MAXIMA_REGION + " caracteres");
            }
            this.region = limpia;
        }
        this.activo = activo;
    }

    /** Crea una configuracion nueva con identidad generada por el dominio. */
    public static ConfigAlerta crear(double umbralMagnitud, String region, boolean activo) {
        return new ConfigAlerta(
                new ConfigAlertaId(UUID.randomUUID().toString()),
                umbralMagnitud,
                region,
                activo
        );
    }

    /** Reconstruye una configuracion ya persistida. */
    public static ConfigAlerta rehidratar(ConfigAlertaId id,
                                          double umbralMagnitud,
                                          String region,
                                          boolean activo) {
        return new ConfigAlerta(id, umbralMagnitud, region, activo);
    }

    /** Activa la configuracion para que participe en la evaluacion. */
    public void activar() {
        activo = true;
    }

    /** Desactiva la configuracion sin perder el umbral configurado. */
    public void desactivar() {
        activo = false;
    }

    /** Regla del Confluence: la magnitud alcanza o supera el umbral. */
    public boolean corresponde(double magnitud) {
        return Double.isFinite(magnitud) && magnitud >= umbralMagnitud;
    }

    /** Una configuracion solo aplica si esta activa y la magnitud la alcanza. */
    public boolean aplicaA(double magnitud) {
        return activo && corresponde(magnitud);
    }

    public ConfigAlertaId getId() {
        return id;
    }

    public double getUmbralMagnitud() {
        return umbralMagnitud;
    }

    public String getRegion() {
        return region;
    }

    public boolean isActivo() {
        return activo;
    }
}
