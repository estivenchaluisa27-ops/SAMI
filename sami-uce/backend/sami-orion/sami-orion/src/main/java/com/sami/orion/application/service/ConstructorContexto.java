package com.sami.orion.application.service;

import com.sami.orion.application.model.ContextoSismos;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.port.SismosPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Construye el bloque &lt;DATOS&gt; que recibe el proveedor de IA.
 * Nunca inventa eventos: solo resume lo que entrega sami-sismos (USGS).
 * El texto se mantiene acotado (15 eventos de Ecuador + 10 del mundo) para
 * no inflar el prompt ni el costo.
 */
public class ConstructorContexto {

    private static final int ULTIMOS_ECUADOR = 15;
    private static final int FUERTES_MUNDO = 10;
    private static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZONA_ECUADOR);

    private final SismosPort sismos;
    private final Clock reloj;

    public ConstructorContexto(SismosPort sismos) {
        this(sismos, Clock.systemUTC());
    }

    public ConstructorContexto(SismosPort sismos, Clock reloj) {
        this.sismos = sismos;
        this.reloj = reloj;
    }

    public ContextoSismos construir() {
        // Sin limite: los conteos y el "mas fuerte" necesitan la semana completa.
        ConsultaSismos ecuador = sismos.consultar(AmbitoConsulta.ECUADOR, 0);
        ConsultaSismos mundo = sismos.consultar(AmbitoConsulta.MUNDO, 0);
        Instant ahora = reloj.instant();

        List<SismoResumen> ultimosEcuador = ecuador.sismos().stream()
                .sorted(Comparator.comparing(SismoResumen::tiempo).reversed())
                .limit(ULTIMOS_ECUADOR)
                .toList();

        List<SismoResumen> fuertesMundo = mundo.sismos().stream()
                .sorted(Comparator.comparingDouble(SismoResumen::magnitud).reversed()
                        .thenComparing(SismoResumen::tiempo, Comparator.reverseOrder()))
                .limit(FUERTES_MUNDO)
                .toList();

        StringBuilder texto = new StringBuilder(2048);
        texto.append("<DATOS>\n");
        texto.append("Fecha y hora actual en Ecuador (America/Guayaquil): ")
                .append(FECHA_HORA.format(ahora)).append('\n');

        texto.append("Ultimos ").append(ULTIMOS_ECUADOR)
                .append(" sismos en Ecuador (mas reciente primero):\n");
        if (ultimosEcuador.isEmpty()) {
            texto.append("- Sin sismos registrados en Ecuador en la ultima semana.\n");
        } else {
            for (SismoResumen sismo : ultimosEcuador) {
                texto.append(lineaSismo(sismo, ahora)).append('\n');
            }
        }

        texto.append(FUERTES_MUNDO)
                .append(" sismos mas fuertes del mundo en la ultima semana:\n");
        if (fuertesMundo.isEmpty()) {
            texto.append("- Sin sismos registrados en el mundo en la ultima semana.\n");
        } else {
            for (SismoResumen sismo : fuertesMundo) {
                texto.append(lineaSismo(sismo, ahora)).append('\n');
            }
        }

        texto.append("Conteos de la ultima semana en Ecuador: total ")
                .append(ecuador.total())
                .append("; rojo ").append(ecuador.conteoDe("rojo"))
                .append("; naranja ").append(ecuador.conteoDe("naranja"))
                .append("; verde ").append(ecuador.conteoDe("verde")).append(".\n");
        texto.append("Conteos de la ultima semana en el mundo: total ")
                .append(mundo.total())
                .append("; rojo ").append(mundo.conteoDe("rojo"))
                .append("; naranja ").append(mundo.conteoDe("naranja"))
                .append("; verde ").append(mundo.conteoDe("verde")).append(".\n");
        texto.append("</DATOS>");

        return new ContextoSismos(ecuador, mundo, texto.toString());
    }

    private static String lineaSismo(SismoResumen sismo, Instant ahora) {
        return "- id=" + sismo.id()
                + " | M " + String.format(java.util.Locale.ROOT, "%.1f", sismo.magnitud())
                + " | " + sismo.lugar()
                + " | " + FECHA_HORA.format(sismo.tiempo()) + " (" + hace(sismo.tiempo(), ahora) + ")"
                + " | profundidad " + String.format(java.util.Locale.ROOT, "%.1f", sismo.profundidad()) + " km";
    }

    static String hace(Instant tiempo, Instant ahora) {
        long minutos = Math.max(0, Duration.between(tiempo, ahora).toMinutes());
        if (minutos < 1) {
            return "hace menos de 1 min";
        }
        if (minutos < 60) {
            return "hace " + minutos + " min";
        }
        long horas = minutos / 60;
        if (horas < 24) {
            return "hace " + horas + " h " + (minutos % 60) + " min";
        }
        long dias = horas / 24;
        return "hace " + dias + (dias == 1 ? " día" : " días");
    }
}
