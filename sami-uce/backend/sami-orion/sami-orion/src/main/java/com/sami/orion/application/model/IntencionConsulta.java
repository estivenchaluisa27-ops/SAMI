package com.sami.orion.application.model;

import com.sami.orion.domain.model.AmbitoConsulta;

/**
 * Resultado determinista del enrutador: o se responde con datos, o se delega
 * al proveedor de IA con el contexto sismico.
 */
public record IntencionConsulta(TipoConsulta tipo,
                                AmbitoConsulta ambito,
                                int cantidad,
                                boolean soloHoy) {

    public enum TipoConsulta {
        ULTIMO,
        ULTIMOS,
        MAS_FUERTE,
        CONTEO,
        CONSEJO,
        IA
    }

    public static IntencionConsulta ia(AmbitoConsulta ambito) {
        return new IntencionConsulta(TipoConsulta.IA, ambito, 0, false);
    }

    public static IntencionConsulta datos(TipoConsulta tipo, AmbitoConsulta ambito,
                                          int cantidad, boolean soloHoy) {
        return new IntencionConsulta(tipo, ambito, cantidad, soloHoy);
    }
}
