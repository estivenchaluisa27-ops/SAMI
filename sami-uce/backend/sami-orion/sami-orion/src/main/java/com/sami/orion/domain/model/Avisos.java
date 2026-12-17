package com.sami.orion.domain.model;

/** Textos de producto compartidos por las respuestas de ORION. */
public final class Avisos {

    public static final String FUENTE_USGS = "USGS";

    public static final String AVISO_GENERAL =
            "Dato preliminar de USGS. SAMI no emite avisos oficiales: la autoridad en Ecuador es el IGEPN. "
                    + "En una emergencia llama al 911.";

    public static final String SIN_SISMOS_ECUADOR =
            "USGS no registra sismos en Ecuador en la última semana. El IGEPN puede tener más información.";

    public static final String SIN_SISMOS_MUNDO =
            "USGS no registra sismos en la última semana.";

    public static final String SIN_DATOS =
            "No pude consultar los datos sísmicos en este momento. Inténtalo de nuevo en unos segundos. "
                    + "Para información oficial en Ecuador consulta al IGEPN.";

    private Avisos() {
    }
}
