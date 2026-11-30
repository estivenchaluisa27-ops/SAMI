package com.sami.sismos.domain.port;

import com.sami.sismos.domain.model.Sismo;

import java.util.List;

/**
 * Puerto de salida hacia una fuente externa de sismos (USGS en esta version).
 * Si manana se agrega IGEPN o EMSC, se crea otro adaptador que implemente
 * este mismo puerto.
 */
public interface FuenteSismosPort {

    List<Sismo> obtenerSemana();
}
