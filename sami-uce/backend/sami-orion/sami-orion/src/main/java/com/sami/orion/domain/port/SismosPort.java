package com.sami.orion.domain.port;

import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.ConsultaSismos;

/**
 * Puerto de salida hacia el contexto de sismos (sami-sismos / USGS).
 * Un {@code limite} menor o igual a cero significa "sin limite".
 */
public interface SismosPort {

    ConsultaSismos consultar(AmbitoConsulta ambito, int limite);
}
