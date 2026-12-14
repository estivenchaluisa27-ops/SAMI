package com.sami.familia.infrastructure.outbound.notificaciones;

import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.ConsentimientoUbicacion;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.model.MiembroId;
import com.sami.familia.domain.model.NombreFamilia;
import com.sami.familia.domain.model.PrioridadSos;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.model.SosId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba LOPDP del adaptador real: el log de la notificacion masiva no debe
 * contener a los miembros que revocaron o nunca otorgaron su consentimiento.
 */
class NotificadorContactosLoggerTest {

    @Test
    void soloIncluyeMiembrosConConsentimientoEnLaNotificacionMasiva() {
        Familia familia = Familia.registrar(
                new FamiliaId("fam-1"),
                new NombreFamilia("Los Perez"),
                new Email("ana@sami.test")
        );
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-1"),
                "Mama",
                new Email("mama@sami.test"),
                ConsentimientoUbicacion.concedido()
        ));
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-2"),
                "Hermano",
                new Email("hermano@sami.test"),
                ConsentimientoUbicacion.revocado()
        ));
        familia.revocarConsentimiento(new MiembroId("mie-1"));

        Sos sos = Sos.activar(
                new SosId("sos-1"),
                familia.getId(),
                new Email("ciudadano@sami.test"),
                new Coordenada(-0.2, -78.5),
                PrioridadSos.ALTA,
                Instant.now()
        );

        Logger logger = Logger.getLogger(NotificadorContactosLogger.class.getName());
        Level nivelAnterior = logger.getLevel();
        List<String> mensajes = new ArrayList<>();
        Handler capturador = new Handler() {
            @Override
            public void publish(LogRecord record) {
                mensajes.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        capturador.setLevel(Level.ALL);
        logger.setLevel(Level.INFO);
        logger.addHandler(capturador);

        try {
            new NotificadorContactosLogger().notificarMasivo(familia, sos);
        } finally {
            logger.removeHandler(capturador);
            logger.setLevel(nivelAnterior);
        }

        assertTrue(mensajes.stream().anyMatch(m -> m.contains("notificacion masiva a 0 contacto")));
        assertFalse(mensajes.stream().anyMatch(m -> m.contains("mama@sami.test")),
                "Quien revoco el consentimiento no debe recibir la alerta");
        assertFalse(mensajes.stream().anyMatch(m -> m.contains("hermano@sami.test")),
                "Quien nunca otorgo el consentimiento no debe recibir la alerta");
    }
}
