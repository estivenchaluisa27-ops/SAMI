package com.sami.familia.domain.port;

import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.Sos;

/**
 * Puerto de salida para avisar del SOS a los contactos del circulo familiar.
 *
 * <p>La implementacion concreta solo puede notificar a los miembros cuyo
 * {@link com.sami.familia.domain.model.ConsentimientoUbicacion} esta otorgado
 * (LOPDP). El SOS es masivo: alerta a todos los contactos permitidos a la vez,
 * no a uno solo.</p>
 */
public interface NotificadorContactosPort {

    void notificarMasivo(Familia familia, Sos sos);
}
