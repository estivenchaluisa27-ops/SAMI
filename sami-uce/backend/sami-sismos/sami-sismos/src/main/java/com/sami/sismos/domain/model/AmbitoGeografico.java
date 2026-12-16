package com.sami.sismos.domain.model;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Ambito geografico de una consulta de sismos.
 *
 * <p>USGS entrega eventos de todo el mundo y no marca el pais de forma
 * estructurada: el pais viaja dentro del texto de {@code lugar}. La regla,
 * en este orden, decide si un sismo es de Ecuador:</p>
 *
 * <ol>
 *   <li>El lugar termina en otro pais y no menciona Ecuador ni Galapagos:
 *       se descarta (por ejemplo, un evento de Peru o Colombia cerca de la
 *       frontera).</li>
 *   <li>El lugar menciona Ecuador o Galapagos: pertenece.</li>
 *   <li>La coordenada cae dentro del poligono de Ecuador continental o de
 *       Galapagos (GeoJSON simplificado de Natural Earth): pertenece.</li>
 *   <li>En cualquier otro caso: no pertenece.</li>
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

    /**
     * Nombres de paises (en ingles, como los entrega USGS) que permiten
     * reconocer un lugar que termina en otro pais. Se construye con los
     * nombres ISO del JDK mas alias frecuentes de USGS.
     */
    private static final Set<String> OTROS_PAISES = construirPaises();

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
     * Regla publica para poder probarla y explicar el filtro. El filtro real
     * del navegador es el backend; el frontend no decide Ecuador.
     */
    public static boolean esDeEcuador(Sismo sismo) {
        if (sismo == null) {
            return false;
        }
        String lugar = normalizar(sismo.getLugar().valor());
        boolean mencionaEcuador = mencionaEcuador(lugar);

        if (!mencionaEcuador && terminaEnOtroPais(lugar)) {
            return false;
        }
        if (mencionaEcuador) {
            return true;
        }

        double lat = sismo.getCoordenada().latitud();
        double lng = sismo.getCoordenada().longitud();
        return TerritorioEcuador.contiene(lat, lng);
    }

    private static boolean mencionaEcuador(String lugarNormalizado) {
        return lugarNormalizado.contains("ecuador") || lugarNormalizado.contains("galapagos");
    }

    private static boolean terminaEnOtroPais(String lugarNormalizado) {
        int coma = lugarNormalizado.lastIndexOf(',');
        String ultimo = coma >= 0 ? lugarNormalizado.substring(coma + 1) : lugarNormalizado;
        String pais = normalizarPais(ultimo);
        if (pais.isEmpty()) {
            return false;
        }
        if (OTROS_PAISES.contains(pais)) {
            return true;
        }
        for (String nombre : OTROS_PAISES) {
            if (pais.endsWith(" " + nombre)) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> construirPaises() {
        Set<String> paises = new HashSet<>();
        for (String codigo : Locale.getISOCountries()) {
            String nombre = new Locale.Builder()
                    .setRegion(codigo)
                    .build()
                    .getDisplayCountry(Locale.ENGLISH);
            String normalizado = normalizarPais(nombre);
            if (!normalizado.isEmpty()) {
                paises.add(normalizado);
            }
        }
        List<String> alias = List.of(
                "United States", "USA", "U.S.", "United States of America",
                "Russia", "South Korea", "North Korea", "Turkey", "Czech Republic",
                "Ivory Coast", "Cape Verde", "Swaziland", "Macedonia", "Burma",
                "Laos", "Vietnam", "Syria", "Bolivia", "Venezuela", "Tanzania",
                "Moldova", "Brunei", "Democratic Republic of the Congo", "Congo",
                "East Timor", "Palestine", "Vatican City", "Iran", "Taiwan",
                "Micronesia", "Puerto Rico", "French Guiana", "Falkland Islands"
        );
        for (String nombre : alias) {
            paises.add(normalizarPais(nombre));
        }
        paises.remove("ecuador");
        paises.remove("");
        return Set.copyOf(paises);
    }

    private static String normalizar(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT);
    }

    private static String normalizarPais(String texto) {
        return normalizar(texto == null ? "" : texto)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }
}
