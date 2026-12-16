package com.sami.sismos.domain.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Territorio de Ecuador (continente y Galapagos) a partir del GeoJSON
 * simplificado de Natural Earth incluido en {@code ambito/ecuador.geojson}.
 *
 * <p>El archivo se lee una sola vez con un parser minimo de arreglos JSON en
 * Java puro. La regla geografica vive en el dominio y no depende de Spring,
 * JPA ni de librerias geoespaciales externas.</p>
 */
public final class TerritorioEcuador {

    private static final String RECURSO = "/ambito/ecuador.geojson";
    private static final TerritorioEcuador INSTANCIA = cargar();

    private final List<Poligono> poligonos;

    private TerritorioEcuador(List<Poligono> poligonos) {
        this.poligonos = List.copyOf(poligonos);
    }

    /** Indica si la coordenada (latitud, longitud) cae en territorio ecuatoriano. */
    public static boolean contiene(double latitud, double longitud) {
        return INSTANCIA.contienePunto(latitud, longitud);
    }

    boolean contienePunto(double latitud, double longitud) {
        for (Poligono poligono : poligonos) {
            if (poligono.contiene(latitud, longitud)) {
                return true;
            }
        }
        return false;
    }

    static TerritorioEcuador desdeGeoJson(String json) {
        int coordenadas = json.indexOf("\"coordinates\"");
        if (coordenadas < 0) {
            throw new IllegalArgumentException("El GeoJSON no tiene la propiedad coordinates");
        }
        int inicio = json.indexOf('[', coordenadas);
        if (inicio < 0) {
            throw new IllegalArgumentException("El GeoJSON no contiene un arreglo de coordenadas");
        }

        Object multiPolygon = leerArreglo(json, new int[]{inicio});
        if (!(multiPolygon instanceof List<?> poligonosRaw) || poligonosRaw.isEmpty()) {
            throw new IllegalArgumentException("El GeoJSON no contiene poligonos");
        }

        List<Poligono> poligonos = new ArrayList<>();
        for (Object poligonoRaw : poligonosRaw) {
            List<?> anillosRaw = (List<?>) poligonoRaw;
            if (anillosRaw.isEmpty()) {
                continue;
            }
            double[][] exterior = leerAnillo((List<?>) anillosRaw.get(0));
            List<double[][]> huecos = new ArrayList<>();
            for (int i = 1; i < anillosRaw.size(); i++) {
                huecos.add(leerAnillo((List<?>) anillosRaw.get(i)));
            }
            poligonos.add(new Poligono(exterior, huecos));
        }
        return new TerritorioEcuador(poligonos);
    }

    private static double[][] leerAnillo(List<?> puntosRaw) {
        double[][] anillo = new double[puntosRaw.size()][];
        for (int i = 0; i < puntosRaw.size(); i++) {
            List<?> punto = (List<?>) puntosRaw.get(i);
            if (punto.size() < 2) {
                throw new IllegalArgumentException("Coordenada GeoJSON incompleta");
            }
            anillo[i] = new double[]{
                    ((Number) punto.get(0)).doubleValue(),
                    ((Number) punto.get(1)).doubleValue()
            };
        }
        return anillo;
    }

    private static Object leerArreglo(String texto, int[] posicion) {
        saltarEspacios(texto, posicion);
        if (posicion[0] >= texto.length() || texto.charAt(posicion[0]) != '[') {
            throw new IllegalArgumentException("Se esperaba un arreglo en el GeoJSON");
        }
        posicion[0]++;
        List<Object> valores = new ArrayList<>();
        saltarEspacios(texto, posicion);
        if (posicion[0] < texto.length() && texto.charAt(posicion[0]) == ']') {
            posicion[0]++;
            return valores;
        }

        while (true) {
            saltarEspacios(texto, posicion);
            if (posicion[0] < texto.length() && texto.charAt(posicion[0]) == '[') {
                valores.add(leerArreglo(texto, posicion));
            } else {
                int inicio = posicion[0];
                while (posicion[0] < texto.length()
                        && "-+0123456789.eE".indexOf(texto.charAt(posicion[0])) >= 0) {
                    posicion[0]++;
                }
                if (inicio == posicion[0]) {
                    throw new IllegalArgumentException("Numero invalido en coordenadas GeoJSON");
                }
                valores.add(Double.parseDouble(texto.substring(inicio, posicion[0])));
            }
            saltarEspacios(texto, posicion);
            if (posicion[0] >= texto.length()) {
                throw new IllegalArgumentException("Arreglo GeoJSON sin cerrar");
            }
            char separador = texto.charAt(posicion[0]++);
            if (separador == ']') {
                return valores;
            }
            if (separador != ',') {
                throw new IllegalArgumentException("Separador invalido en coordenadas GeoJSON");
            }
        }
    }

    private static void saltarEspacios(String texto, int[] posicion) {
        while (posicion[0] < texto.length() && Character.isWhitespace(texto.charAt(posicion[0]))) {
            posicion[0]++;
        }
    }

    private static TerritorioEcuador cargar() {
        try (InputStream entrada = TerritorioEcuador.class.getResourceAsStream(RECURSO)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontro el recurso " + RECURSO);
            }
            return desdeGeoJson(new String(entrada.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + RECURSO, e);
        }
    }
}
