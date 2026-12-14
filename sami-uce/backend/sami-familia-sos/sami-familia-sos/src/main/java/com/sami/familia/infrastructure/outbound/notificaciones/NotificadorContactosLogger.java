package com.sami.familia.infrastructure.outbound.notificaciones;

import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.port.NotificadorContactosPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.logging.Logger;

/**
 * Adaptador de salida para la notificacion masiva del SOS. En esta fase
 * academica solo escribe en el log; manana puede ser push, SMS o correo sin
 * tocar el dominio ni la aplicacion.
 *
 * <p>LOPDP: solo se recorre miembrosConConsentimiento(). Quien revoco su
 * consentimiento no recibe la alerta ni expone su ubicacion.</p>
 */
@Component
public class NotificadorContactosLogger implements NotificadorContactosPort {

    private static final Logger log = Logger.getLogger(NotificadorContactosLogger.class.getName());

    @Override
    public void notificarMasivo(Familia familia, Sos sos) {
        List<Miembro> destinatarios = familia.miembrosConConsentimiento();
        log.info("SOS " + sos.getId().valor() + " de la familia " + familia.getId().valor()
                + ": notificacion masiva a " + destinatarios.size()
                + " contacto(s) con consentimiento LOPDP");

        for (Miembro miembro : destinatarios) {
            log.info("Notificacion SOS a " + miembro.getNombre()
                    + " <" + miembro.getContacto().valor() + ">"
                    + " prioridad " + sos.getPrioridad().etiqueta()
                    + " ubicacion " + sos.getUbicacion().latitud()
                    + "," + sos.getUbicacion().longitud());
        }
    }
}
