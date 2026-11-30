package com.sami.sismos.domain.model;

import com.sami.sismos.domain.event.SismoCorregido;
import com.sami.sismos.domain.event.SismoRegistrado;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado Sismo: no levantan Spring, ni JPA, ni base de datos.
 */
class SismoTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");

    private Sismo sismo(double magnitud, Instant tiempo) {
        return Sismo.registrar(
                new SismoId("us-test"),
                new Magnitud(magnitud),
                new Lugar("Lugar de prueba"),
                new Coordenada(-0.2, -78.5),
                new Profundidad(10.0),
                tiempo
        );
    }

    @Test
    void clasificaLaMagnitudEnRojoNaranjaVerde() {
        assertEquals(ClaseSismo.ROJO, sismo(6.0, AHORA).clase());
        assertEquals(ClaseSismo.ROJO, sismo(7.4, AHORA).clase());
        assertEquals(ClaseSismo.NARANJA, sismo(4.0, AHORA).clase());
        assertEquals(ClaseSismo.NARANJA, sismo(5.9, AHORA).clase());
        assertEquals(ClaseSismo.VERDE, sismo(3.9, AHORA).clase());
        assertEquals(ClaseSismo.VERDE, sismo(0.0, AHORA).clase());
    }

    @Test
    void calculaLaAntiguedadEnTresBuckets() {
        assertEquals(AntiguedadSismo.RECIENTE,
                sismo(4.5, AHORA.minus(30, ChronoUnit.MINUTES)).antiguedad(AHORA));
        assertEquals(AntiguedadSismo.RECIENTE,
                sismo(4.5, AHORA.minus(1, ChronoUnit.HOURS)).antiguedad(AHORA));
        assertEquals(AntiguedadSismo.DEL_DIA,
                sismo(4.5, AHORA.minus(5, ChronoUnit.HOURS)).antiguedad(AHORA));
        assertEquals(AntiguedadSismo.DEL_DIA,
                sismo(4.5, AHORA.minus(24, ChronoUnit.HOURS)).antiguedad(AHORA));
        assertEquals(AntiguedadSismo.ANTIGUA,
                sismo(4.5, AHORA.minus(2, ChronoUnit.DAYS)).antiguedad(AHORA));
    }

    @Test
    void noSePuedeCrearUnSismoSinHora() {
        assertThrows(IllegalArgumentException.class, () -> sismo(4.5, null));
    }

    @Test
    void registrarGeneraElEventoSismoRegistrado() {
        Sismo sismo = sismo(4.5, AHORA);

        assertEquals(1, sismo.eventosDominio().size());
        assertInstanceOf(SismoRegistrado.class, sismo.eventosDominio().get(0));

        sismo.limpiarEventos();
        assertTrue(sismo.eventosDominio().isEmpty());
    }

    @Test
    void actualizarSinCambiosNoGeneraEvento() {
        Sismo original = sismo(4.5, AHORA.minus(30, ChronoUnit.MINUTES));

        Optional<Sismo> actualizado = original.actualizarCon(
                original.getMagnitud(),
                original.getLugar(),
                original.getCoordenada(),
                original.getProfundidad(),
                original.getTiempo());

        assertTrue(actualizado.isEmpty());
    }

    @Test
    void actualizarConCambiosGeneraElEventoSismoCorregido() {
        Sismo original = sismo(4.5, AHORA.minus(30, ChronoUnit.MINUTES));

        Optional<Sismo> actualizado = original.actualizarCon(
                new Magnitud(5.5),
                original.getLugar(),
                original.getCoordenada(),
                original.getProfundidad(),
                original.getTiempo());

        assertTrue(actualizado.isPresent());
        assertEquals(5.5, actualizado.get().getMagnitud().valor());
        assertEquals(original.getId(), actualizado.get().getId());
        assertEquals(1, actualizado.get().eventosDominio().size());
        assertInstanceOf(SismoCorregido.class, actualizado.get().eventosDominio().get(0));
    }

    @Test
    void elInstanteSeConservaEnUtcSinPerderPrecision() {
        Instant tiempo = Instant.parse("2026-11-30T12:34:56.789Z");

        Sismo sismo = sismo(4.5, tiempo);

        assertEquals(tiempo, sismo.getTiempo());
        assertEquals("2026-11-30T12:34:56.789Z", sismo.getTiempo().toString());
    }

    @Test
    void elAgregadoNoExponeSettersYConservaLaIdentidadAlCorregir() {
        Sismo original = sismo(4.5, AHORA);

        boolean tieneSetters = Arrays.stream(Sismo.class.getMethods())
                .anyMatch(m -> m.getName().startsWith("set"));
        assertFalse(tieneSetters, "El agregado no debe exponer setters: la fuente corrige con actualizarCon");

        Sismo corregido = original.actualizarCon(
                new Magnitud(5.5),
                original.getLugar(),
                original.getCoordenada(),
                original.getProfundidad(),
                original.getTiempo()).orElseThrow();

        assertEquals(original.getId(), corregido.getId());
    }
}
