package com.sami.alertas.infrastructure.inbound.rest.dto;

import com.sami.alertas.domain.model.ConfigAlerta;

/** Vista publica de una configuracion de umbral de alerta. */
public record ConfigVista(
        String id,
        double umbralMagnitud,
        String region,
        boolean activo
) {

    public static ConfigVista de(ConfigAlerta configuracion) {
        return new ConfigVista(
                configuracion.getId().valor(),
                configuracion.getUmbralMagnitud(),
                configuracion.getRegion(),
                configuracion.isActivo()
        );
    }
}
