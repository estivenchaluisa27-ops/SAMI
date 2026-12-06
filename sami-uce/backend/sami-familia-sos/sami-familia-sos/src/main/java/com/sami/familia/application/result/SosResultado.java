package com.sami.familia.application.result;

import com.sami.familia.domain.model.Sos;

/**
 * Resultado de activar un SOS: el agregado persistido y el token corto que el
 * ciudadano debe confirmar en el segundo paso anti-disparo.
 */
public record SosResultado(Sos sos, String tokenConfirmacion) {
}
