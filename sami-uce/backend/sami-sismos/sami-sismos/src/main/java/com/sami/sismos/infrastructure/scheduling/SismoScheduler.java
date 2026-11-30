package com.sami.sismos.infrastructure.scheduling;

import com.sami.sismos.application.service.SismoService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Disparador tecnico de la actualizacion periodica. La logica vive en
 * application.service.SismoService; aqui solo se conecta con el scheduler de Spring.
 */
@Component
public class SismoScheduler {

    private final SismoService servicio;

    public SismoScheduler(SismoService servicio) {
        this.servicio = servicio;
    }

    @Scheduled(fixedDelayString = "${sami.usgs.refresco-ms:60000}")
    public void actualizar() {
        servicio.actualizar();
    }
}
