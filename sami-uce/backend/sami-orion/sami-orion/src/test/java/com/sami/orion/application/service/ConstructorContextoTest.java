package com.sami.orion.application.service;

import com.sami.orion.application.model.ContextoSismos;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.port.SismosPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstructorContextoTest {

    private static final Instant AHORA = Instant.parse("2026-12-15T18:00:00Z");

    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);

    @Test
    void incluyeFechaDeEcuadorQuinceEventosLocalesYDiezMundiales() {
        List<SismoResumen> ecuador = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            ecuador.add(sismo("ec-" + i, 3.0 + i * 0.1,
                    "Zona " + i + ", Ecuador", AHORA.minusSeconds(600L * (i + 1))));
        }
        List<SismoResumen> mundo = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            mundo.add(sismo("mundo-" + i, 7.0 - i * 0.1,
                    "Region " + i + ", Oceano", AHORA.minusSeconds(3600L * (i + 1))));
        }

        ConstructorContexto constructor = new ConstructorContexto(
                new SismosFijo(ecuador, mundo), reloj);
        ContextoSismos contexto = constructor.construir();

        String texto = contexto.texto();
        assertTrue(texto.startsWith("<DATOS>"));
        assertTrue(texto.endsWith("</DATOS>"));
        assertTrue(texto.contains("2026-12-15 13:00"),
                "La hora debe mostrarse en America/Guayaquil (UTC-5)");
        assertEquals(15, contar(texto, "id=ec-"));
        assertEquals(10, contar(texto, "id=mundo-"));
        assertEquals(20L, contexto.ecuador().total());
        assertEquals(12L, contexto.mundo().total());
    }

    @Test
    void ordenaLosMasFuertesDelMundoAntesQueLosMenores() {
        List<SismoResumen> mundo = List.of(
                sismo("m-debil", 4.2, "Uno", AHORA.minusSeconds(600)),
                sismo("m-fuerte", 7.8, "Dos", AHORA.minusSeconds(1200)),
                sismo("m-medio", 6.1, "Tres", AHORA.minusSeconds(900)));

        ContextoSismos contexto = new ConstructorContexto(
                new SismosFijo(List.of(), mundo), reloj).construir();

        int fuerte = contexto.texto().indexOf("id=m-fuerte");
        int medio = contexto.texto().indexOf("id=m-medio");
        int debil = contexto.texto().indexOf("id=m-debil");
        assertTrue(fuerte < medio && medio < debil);
    }

    @Test
    void escribeLosConteosYElEstadoSinSismos() {
        ContextoSismos contexto = new ConstructorContexto(
                new SismosFijo(List.of(), List.of()), reloj).construir();

        String texto = contexto.texto();
        assertTrue(texto.contains("Sin sismos registrados en Ecuador"));
        assertTrue(texto.contains("Sin sismos registrados en el mundo"));
        assertTrue(texto.contains("total 0"));
        assertFalse(texto.contains("<script"));
    }

    @Test
    void describeLaAntiguedadEnMinutosHorasYDias() {
        assertEquals("hace menos de 1 min", ConstructorContexto.hace(AHORA, AHORA));
        assertEquals("hace 30 min", ConstructorContexto.hace(AHORA.minusSeconds(1800), AHORA));
        assertEquals("hace 2 h 0 min", ConstructorContexto.hace(AHORA.minusSeconds(7200), AHORA));
        assertEquals("hace 3 días", ConstructorContexto.hace(AHORA.minusSeconds(259200), AHORA));
    }

    private static int contar(String texto, String fragmento) {
        int total = 0;
        int desde = 0;
        while ((desde = texto.indexOf(fragmento, desde)) >= 0) {
            total++;
            desde += fragmento.length();
        }
        return total;
    }

    private static SismoResumen sismo(String id, double mag, String lugar, Instant tiempo) {
        return new SismoResumen(id, mag, lugar, tiempo, 10.0);
    }

    /** Puerto fijo: separa Ecuador del resto para comprobar el contexto. */
    private record SismosFijo(List<SismoResumen> ecuador,
                              List<SismoResumen> mundo) implements SismosPort {

        @Override
        public ConsultaSismos consultar(AmbitoConsulta ambito, int limite) {
            List<SismoResumen> base = ambito == AmbitoConsulta.ECUADOR ? ecuador : mundo;
            List<SismoResumen> lista = limite > 0 && limite < base.size()
                    ? base.subList(0, limite)
                    : base;
            // El contrato real calcula los conteos sobre todo el ámbito,
            // aunque `limite` recorte la lista de eventos.
            Map<String, Long> conteo = new LinkedHashMap<>();
            conteo.put("rojo", base.stream().filter(s -> s.magnitud() >= 6.0).count());
            conteo.put("naranja", base.stream()
                    .filter(s -> s.magnitud() >= 4.0 && s.magnitud() < 6.0).count());
            conteo.put("verde", base.stream().filter(s -> s.magnitud() < 4.0).count());
            return new ConsultaSismos(lista, conteo, "2026-12-15T18:00:00Z");
        }
    }
}
