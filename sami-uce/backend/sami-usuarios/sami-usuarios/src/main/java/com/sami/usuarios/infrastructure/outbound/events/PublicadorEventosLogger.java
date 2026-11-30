package com.sami.usuarios.infrastructure.outbound.events;

import com.sami.usuarios.domain.event.EventoDominio;
import com.sami.usuarios.domain.port.PublicadorEventosPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.logging.Logger;

/**
 * Adaptador de salida para eventos: en esta fase academica se registran en el
 * log. Sustituirlo por un bus o una cola no cambia el dominio ni la aplicacion.
 */
@Component
public class PublicadorEventosLogger implements PublicadorEventosPort {

    private static final Logger log = Logger.getLogger(PublicadorEventosLogger.class.getName());

    @Override
    public void publicar(List<EventoDominio> eventos) {
        for (EventoDominio evento : eventos) {
            log.info("Evento de dominio: " + evento);
        }
    }
}
