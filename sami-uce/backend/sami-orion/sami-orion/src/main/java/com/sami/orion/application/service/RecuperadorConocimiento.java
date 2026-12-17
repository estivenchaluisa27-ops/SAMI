package com.sami.orion.application.service;

import com.sami.orion.domain.model.FragmentoConocimiento;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.regex.Pattern;

/**
 * Recuperador de conocimiento en Java puro: sin Spring, sin red y sin bases
 * vectoriales. Puntúa coincidencias de palabras clave en sección, título y
 * texto, y devuelve como máximo los tres fragmentos más relevantes.
 */
public class RecuperadorConocimiento {

    public static final int MAX_FRAGMENTOS = 3;
    private static final Pattern SEPARADOR = Pattern.compile("[^a-z0-9]+");

    private static final Set<String> PALABRAS_VACIAS = Set.of(
            "a", "al", "algo", "algun", "alguna", "algunas", "algunos", "ante", "aqui", "asi",
            "cada", "como", "con", "cual", "cuales", "cuando", "cuanto", "de", "del", "desde",
            "donde", "dos", "el", "ella", "ellas", "ellos", "en", "entre", "era", "es", "esa",
            "esas", "ese", "eso", "esos", "esta", "estas", "este", "esto", "estos", "favor", "fue",
            "ha", "hay", "la", "las", "le", "les", "lo", "los", "mas", "me", "mi", "mis", "mucho",
            "muy", "no", "nos", "o", "os", "otra", "otro", "para", "pero", "poco", "por", "porque",
            "que", "quien", "se", "ser", "si", "sin", "sobre", "su", "sus", "te", "tiene", "tienes",
            "todo", "todos", "tu", "tus", "un", "una", "unas", "uno", "unos", "y", "ya", "yo",
            "dime", "dame", "decir", "puede", "pueden", "puedo", "podria", "podrias", "hola",
            "gracias");

    /**
     * Devuelve hasta {@link #MAX_FRAGMENTOS} fragmentos ordenados de mayor a
     * menor puntuación. Si no hay coincidencias relevantes devuelve una lista
     * vacía para que ORION no invente una respuesta.
     */
    public List<FragmentoConocimiento> recuperar(String consulta, List<FragmentoConocimiento> fragmentos) {
        return recuperar(consulta, fragmentos, MAX_FRAGMENTOS);
    }

    public List<FragmentoConocimiento> recuperar(String consulta, List<FragmentoConocimiento> fragmentos,
                                                  int limite) {
        if (limite <= 0 || fragmentos == null || fragmentos.isEmpty()) {
            return List.of();
        }
        List<String> palabras = palabrasClave(consulta);
        if (palabras.isEmpty()) {
            return List.of();
        }

        List<Puntuado> candidatos = new ArrayList<>();
        for (FragmentoConocimiento fragmento : fragmentos) {
            int puntaje = puntuar(fragmento, palabras);
            if (puntaje > 0) {
                candidatos.add(new Puntuado(fragmento, puntaje));
            }
        }
        candidatos.sort(Comparator.comparingInt(Puntuado::puntaje).reversed());
        return candidatos.stream()
                .limit(Math.min(limite, MAX_FRAGMENTOS))
                .map(Puntuado::fragmento)
                .toList();
    }

    /** Arma el bloque &lt;CONOCIMIENTO&gt; que acompaña al bloque &lt;DATOS&gt;. */
    public static String bloque(List<FragmentoConocimiento> fragmentos) {
        StringBuilder texto = new StringBuilder("<CONOCIMIENTO>\n");
        if (fragmentos == null || fragmentos.isEmpty()) {
            texto.append("Sin fragmentos verificados relevantes.\n</CONOCIMIENTO>");
            return texto.toString();
        }
        int indice = 1;
        for (FragmentoConocimiento fragmento : fragmentos) {
            texto.append('[').append(indice++).append("] ").append(fragmento.titulo()).append('\n');
            if (!fragmento.seccion().isEmpty()) {
                texto.append("Sección: ").append(fragmento.seccion()).append('\n');
            }
            texto.append("Fuente: ").append(fragmento.fuente()).append('\n');
            if (!fragmento.url().isEmpty()) {
                texto.append("URL: ").append(fragmento.url()).append('\n');
            }
            if (!fragmento.version().isEmpty()) {
                texto.append("Versión: ").append(fragmento.version()).append('\n');
            }
            if (!fragmento.archivo().isEmpty()) {
                texto.append("Archivo: ").append(fragmento.archivo()).append('\n');
            }
            texto.append(fragmento.texto()).append("\n\n");
        }
        texto.append("</CONOCIMIENTO>");
        return texto.toString();
    }

    private static int puntuar(FragmentoConocimiento fragmento, List<String> palabras) {
        Set<String> seccion = tokens(fragmento.seccion());
        Set<String> titulo = tokens(fragmento.titulo());
        Map<String, Integer> texto = frecuencias(fragmento.texto());
        int puntaje = 0;
        for (String palabra : palabras) {
            if (seccion.contains(palabra)) {
                puntaje += 5;
            }
            if (titulo.contains(palabra)) {
                puntaje += 3;
            }
            int veces = texto.getOrDefault(palabra, 0);
            if (veces > 0) {
                puntaje += Math.min(veces, 4);
            }
        }
        return puntaje;
    }

    static List<String> palabrasClave(String consulta) {
        Set<String> unicas = new LinkedHashSet<>();
        for (String token : separar(consulta)) {
            if (token.length() >= 3 && !PALABRAS_VACIAS.contains(token)) {
                unicas.add(canonicalizar(token));
            }
        }
        return List.copyOf(unicas);
    }

    private static Set<String> tokens(String texto) {
        Set<String> resultado = new LinkedHashSet<>();
        for (String token : separar(texto)) {
            if (token.length() >= 3 && !PALABRAS_VACIAS.contains(token)) {
                resultado.add(canonicalizar(token));
            }
        }
        return resultado;
    }

    private static Map<String, Integer> frecuencias(String texto) {
        Map<String, Integer> resultado = new HashMap<>();
        for (String token : separar(texto)) {
            if (token.length() < 3 || PALABRAS_VACIAS.contains(token)) {
                continue;
            }
            resultado.merge(canonicalizar(token), 1, Integer::sum);
        }
        return resultado;
    }

    private static List<String> separar(String texto) {
        String normalizado = normalizar(texto);
        if (normalizado.isEmpty()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        for (String token : SEPARADOR.split(normalizado)) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private static String normalizar(String texto) {
        String plano = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plano.toLowerCase(Locale.ROOT).trim();
    }

    private static String canonicalizar(String token) {
        if (token.length() > 5 && token.endsWith("es")) {
            return token.substring(0, token.length() - 2);
        }
        if (token.length() > 4 && token.endsWith("s")) {
            return token.substring(0, token.length() - 1);
        }
        return token;
    }

    private record Puntuado(FragmentoConocimiento fragmento, int puntaje) {
    }
}
