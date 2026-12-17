package com.sami.orion.application.model;

import com.sami.orion.domain.model.ConsultaSismos;

/** Datos y texto listos para el prompt o para el modo de respaldo. */
public record ContextoSismos(ConsultaSismos ecuador,
                             ConsultaSismos mundo,
                             String texto) {
}
