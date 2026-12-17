package com.sami.orion.application.service;

import com.sami.orion.application.model.IntencionConsulta;
import com.sami.orion.application.model.IntencionConsulta.TipoConsulta;
import com.sami.orion.domain.model.AmbitoConsulta;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enrutador determinista: las preguntas de datos se responden con USGS sin
 * llamar al proveedor de IA. Todo lo demas se delega a la IA (modo "ia").
 *
 * <p>No depende de Spring ni de red. Es la garantia de que ORION sigue
 * respondiendo datos basicos aunque no haya clave o el proveedor falle.</p>
 */
public class IntentRouter {

    private static final Map<String, Integer> NUMEROS = Map.ofEntries(
            Map.entry("un", 1), Map.entry("una", 1), Map.entry("uno", 1),
            Map.entry("dos", 2), Map.entry("tres", 3), Map.entry("cuatro", 4),
            Map.entry("cinco", 5), Map.entry("seis", 6), Map.entry("siete", 7),
            Map.entry("ocho", 8), Map.entry("nueve", 9), Map.entry("diez", 10));

    private static final Pattern DIGITOS = Pattern.compile("\\b(\\d{1,2})\\b");

    public IntencionConsulta clasificar(String mensaje, AmbitoConsulta ambitoSolicitado) {
        AmbitoConsulta ambito = ambitoSolicitado == null
                ? AmbitoConsulta.POR_DEFECTO
                : ambitoSolicitado;
        String texto = normalizar(mensaje);
        if (texto.isBlank()) {
            return IntencionConsulta.ia(ambito);
        }

        AmbitoConsulta destino = detectarAmbito(texto, ambito);
        if (esConsultaRutasOZonasSeguras(texto)) {
            return IntencionConsulta.ia(destino);
        }
        if (esConsejo(texto)) {
            return IntencionConsulta.datos(TipoConsulta.CONSEJO, destino, 0, false);
        }
        if (!esSismico(texto)) {
            return IntencionConsulta.ia(destino);
        }
        if (contiene(texto, "cuantos", "cuantas", "conteo", "cantidad de sismos",
                "numero de sismos")) {
            return IntencionConsulta.datos(TipoConsulta.CONTEO, destino, 0, false);
        }
        if (contiene(texto, "mas fuerte", "mayor magnitud", "mas grande",
                "magnitud mayor", "mas intenso")) {
            boolean hoy = contiene(texto, "hoy", "ultimas 24", "24 horas", "ahora");
            return IntencionConsulta.datos(TipoConsulta.MAS_FUERTE, destino, 1, hoy);
        }
        if (tienePalabra(texto, "ultimos") || tienePalabra(texto, "ultimas")
                || contiene(texto, "varios sismos")) {
            return IntencionConsulta.datos(TipoConsulta.ULTIMOS, destino, cantidad(texto), false);
        }
        if (tienePalabra(texto, "ultimo") || tienePalabra(texto, "ultima")
                || tienePalabra(texto, "reciente") || tienePalabra(texto, "recientes")) {
            return IntencionConsulta.datos(TipoConsulta.ULTIMO, destino, 1, false);
        }
        if (contiene(texto, "hoy") && contiene(texto, "sismos")) {
            return IntencionConsulta.datos(TipoConsulta.ULTIMOS, destino, 10, false);
        }
        return IntencionConsulta.ia(destino);
    }

    private static boolean esSismico(String texto) {
        return contiene(texto, "sismo", "sismos", "terremoto", "temblor",
                "epicentro", "magnitud", "profundidad", "réplica", "replica");
    }

    private static boolean esConsultaRutasOZonasSeguras(String texto) {
        return contiene(texto, "ruta de evacuacion", "rutas de evacuacion",
                "zona segura", "zonas seguras", "albergue", "albergues",
                "plan de evacuacion", "plan de emergencia",
                "evacuacion", "evacuar", "refugio", "refugios");
    }

    private static boolean esConsejo(String texto) {
        return contiene(texto, "que hago", "que debo hacer", "como actuar",
                "como debo actuar", "emergencia", "prepararme", "preparacion",
                "mochila", "protegerme", "kit de emergencia");
    }

    private static AmbitoConsulta detectarAmbito(String texto, AmbitoConsulta porDefecto) {
        if (contiene(texto, "mundo", "mundial", "global", "internacional",
                "planeta", "fuera de ecuador")) {
            return AmbitoConsulta.MUNDO;
        }
        if (contiene(texto, "ecuador", "galapagos", "aca", "aqui", "mi pais",
                "local", "costa", "sierra", "oriente")) {
            return AmbitoConsulta.ECUADOR;
        }
        return porDefecto;
    }

    private static int cantidad(String texto) {
        Matcher matcher = DIGITOS.matcher(texto);
        if (matcher.find()) {
            int valor = Integer.parseInt(matcher.group(1));
            return Math.max(1, Math.min(10, valor));
        }
        for (Map.Entry<String, Integer> numero : NUMEROS.entrySet()) {
            if (tienePalabra(texto, numero.getKey())) {
                return numero.getValue();
            }
        }
        return 3;
    }

    private static boolean contiene(String texto, String... fragmentos) {
        for (String fragmento : fragmentos) {
            if (texto.contains(fragmento)) {
                return true;
            }
        }
        return false;
    }

    private static boolean tienePalabra(String texto, String palabra) {
        return Pattern.compile("\\b" + Pattern.quote(palabra) + "\\b").matcher(texto).find();
    }

    private static String normalizar(String texto) {
        String plano = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plano.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
