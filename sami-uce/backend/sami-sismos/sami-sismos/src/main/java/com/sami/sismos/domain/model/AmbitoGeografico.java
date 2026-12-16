package com.sami.sismos.domain.model;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Ambito geografico de una consulta de sismos.
 *
 * <p>USGS entrega eventos de todo el mundo y no marca el pais de forma
 * estructurada: el pais viaja dentro del texto de {@code lugar}. Por eso
 * "sismo de Ecuador" se decide con una heuristica explicita y conservadora:</p>
 *
 * <ol>
 *   <li>El lugar menciona Ecuador o Galapagos.</li>
 *   <li>El ultimo segmento del lugar nombra un pais vecino (Colombia, Peru):
 *       se descarta, aunque la coordenada caiga cerca de la frontera.</li>
 *   <li>La coordenada cae dentro de la caja del Ecuador continental o de la
 *       caja de Galapagos.</li>
 * </ol>
 *
 * <p>Es una regla de dominio, sin Spring ni JPA. Si mas adelante se integra
 * IGEPN con un campo de pais, esta clase es el unico punto a cambiar.</p>
 */
public enum AmbitoGeografico {

    ECUADOR("ecuador"),
    MUNDO("mundo");

    /** La API conserva su comportamiento historico (todo el mundo) si no se pide ambito. */
    public static final AmbitoGeografico POR_DEFECTO = MUNDO;

    // Ecuador continental (incluye la franja costera y estribaciones andinas).
    private static final double CONTINENTAL_LAT_MIN = -5.1;
    private static final double CONTINENTAL_LAT_MAX = 1.5;
    private static final double CONTINENTAL_LNG_MIN = -81.2;
    private static final double CONTINENTAL_LNG_MAX = -75.1;

    // Archipielago de Galapagos.
    private static final double GALAPAGOS_LAT_MIN = -1.6;
    private static final double GALAPAGOS_LAT_MAX = 0.8;
    private static final double GALAPAGOS_LNG_MIN = -92.5;
    private static final double GALAPAGOS_LNG_MAX = -89.0;

    private final String etiqueta;

    AmbitoGeografico(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Valor que viaja en la API: {@code ecuador} o {@code mundo}. */
    public String etiqueta() {
        return etiqueta;
    }

    /**
     * Lee el parametro de la API sin distinguir mayusculas ni espacios.
     * Un valor vacio usa el ambito por defecto; uno desconocido es un error
     * de entrada (la capa REST lo traduce a 400).
     */
    public static AmbitoGeografico desde(String valor) {
        if (valor == null || valor.isBlank()) {
            return POR_DEFECTO;
        }
        String limpio = valor.trim();
        for (AmbitoGeografico ambito : values()) {
            if (ambito.etiqueta.equalsIgnoreCase(limpio)) {
                return ambito;
            }
        }
        throw new IllegalArgumentException("El parametro ambito debe ser ecuador o mundo");
    }

    /** Indica si el sismo pertenece al ambito. MUNDO contiene todo. */
    public boolean contiene(Sismo sismo) {
        if (this == MUNDO) {
            return true;
        }
        return esDeEcuador(sismo);
    }

    /**
     * Heuristica publica para poder probarla y reutilizarla (por ejemplo, en
     * el respaldo directo a USGS del navegador).
     */
    public static boolean esDeEcuador(Sismo sismo) {
        if (sismo == null) {
            return false;
        }
        String lugar = normalizar(sismo.getLugar().valor());

        if (mencionaEcuador(lugar)) {
            return true;
        }
        if (terminaEnPaisVecino(lugar)) {
            return false;
        }

        double lat = sismo.getCoordenada().latitud();
        double lng = sismo.getCoordenada().longitud();
        return enCaja(lat, lng, CONTINENTAL_LAT_MIN, CONTINENTAL_LAT_MAX,
                CONTINENTAL_LNG_MIN, CONTINENTAL_LNG_MAX)
                || enCaja(lat, lng, GALAPAGOS_LAT_MIN, GALAPAGOS_LAT_MAX,
                GALAPAGOS_LNG_MIN, GALAPAGOS_LNG_MAX);
    }

    private static boolean mencionaEcuador(String lugarNormalizado) {
        return lugarNormalizado.contains("ecuador") || lugarNormalizado.contains("galapagos");
    }

    /**
     * USGS suele terminar el lugar con el pais ("..., Colombia"). Si el ultimo
     * segmento es un pais vecino y no se menciono Ecuador, el evento no es
     * ecuatoriano aunque la coordenada ronde la frontera.
     */
    private static boolean terminaEnPaisVecino(String lugarNormalizado) {
        int coma = lugarNormalizado.lastIndexOf(',');
        String ultimo = coma >= 0 ? lugarNormalizado.substring(coma + 1) : lugarNormalizado;
        String limpio = ultimo.trim();
        return limpio.endsWith("colombia") || limpio.endsWith("peru");
    }

    private static boolean enCaja(double lat, double lng,
                                  double latMin, double latMax,
                                  double lngMin, double lngMax) {
        return lat >= latMin && lat <= latMax && lng >= lngMin && lng <= lngMax;
    }

    private static String normalizar(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT);
    }
}
