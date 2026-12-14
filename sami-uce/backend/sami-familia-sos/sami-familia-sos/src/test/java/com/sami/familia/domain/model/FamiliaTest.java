package com.sami.familia.domain.model;

import com.sami.familia.domain.event.FamiliaRegistrada;
import com.sami.familia.domain.event.MiembroAgregado;
import com.sami.familia.domain.exception.MaximoMiembrosExcedidoException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado Familia: no levantan Spring, ni JPA, ni base de datos.
 */
class FamiliaTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");

    private Familia familia() {
        return Familia.registrar(
                new FamiliaId("fam-1"),
                new NombreFamilia("Los Perez"),
                new Email("ana@sami.test")
        );
    }

    private Miembro miembro(String id, String nombre, String email, boolean consentimiento) {
        return Miembro.nuevo(
                new MiembroId(id),
                nombre,
                new Email(email),
                new ConsentimientoUbicacion(consentimiento)
        );
    }

    @Test
    void registrarGeneraElEventoFamiliaRegistrada() {
        Familia familia = familia();

        assertEquals("fam-1", familia.getId().valor());
        assertEquals("Los Perez", familia.getNombre().valor());
        assertEquals("ana@sami.test", familia.getPropietario().valor());
        assertEquals(1, familia.eventosDominio().size());
        assertInstanceOf(FamiliaRegistrada.class, familia.eventosDominio().get(0));

        familia.limpiarEventos();
        assertTrue(familia.eventosDominio().isEmpty());
    }

    @Test
    void rehidratarNoGeneraEventos() {
        Familia familia = Familia.rehidratar(
                new FamiliaId("fam-1"),
                new NombreFamilia("Los Perez"),
                new Email("ana@sami.test"),
                List.of(miembro("mie-1", "Mama", "mama@sami.test", true))
        );

        assertTrue(familia.eventosDominio().isEmpty());
        assertEquals(1, familia.miembros().size());
    }

    @Test
    void agregarMiembroGeneraElEventoMiembroAgregado() {
        Familia familia = familia();
        familia.limpiarEventos();

        familia.agregarMiembro(miembro("mie-1", "Mama", "mama@sami.test", true));

        assertEquals(1, familia.miembros().size());
        assertEquals(1, familia.eventosDominio().size());
        assertInstanceOf(MiembroAgregado.class, familia.eventosDominio().get(0));
    }

    @Test
    void laFamiliaAdmiteComoMaximoTresMiembros() {
        Familia familia = familia();
        familia.agregarMiembro(miembro("mie-1", "Mama", "mama@sami.test", true));
        familia.agregarMiembro(miembro("mie-2", "Papa", "papa@sami.test", true));
        familia.agregarMiembro(miembro("mie-3", "Hermano", "hermano@sami.test", true));

        assertEquals(Familia.MAXIMO_MIEMBROS, familia.miembros().size());
        assertThrows(MaximoMiembrosExcedidoException.class,
                () -> familia.agregarMiembro(
                        miembro("mie-4", "Abuela", "abuela@sami.test", true)));
    }

    @Test
    void noSePuedeAgregarDosVecesElMismoMiembro() {
        Familia familia = familia();
        Miembro mama = miembro("mie-1", "Mama", "mama@sami.test", true);

        familia.agregarMiembro(mama);

        assertThrows(IllegalArgumentException.class, () -> familia.agregarMiembro(mama));
    }

    @Test
    void eliminarMiembroLoQuitaDelCirculoFamiliar() {
        Familia familia = familia();
        familia.agregarMiembro(miembro("mie-1", "Mama", "mama@sami.test", true));

        familia.eliminarMiembro(new MiembroId("mie-1"));

        assertTrue(familia.miembros().isEmpty());
        assertTrue(familia.buscarMiembro(new MiembroId("mie-1")).isEmpty());
    }

    @Test
    void actualizarUbicacionConservaLaFrescuraDerivada() {
        Familia familia = familia();
        familia.agregarMiembro(miembro("mie-1", "Mama", "mama@sami.test", true));

        familia.actualizarUbicacion(
                new MiembroId("mie-1"),
                new Coordenada(-0.2, -78.5),
                AHORA
        );

        Miembro mama = familia.buscarMiembro(new MiembroId("mie-1")).orElseThrow();
        assertEquals(-0.2, mama.getUltimaUbicacion().latitud());
        assertEquals(FrescuraUbicacion.RECIENTE, mama.frescura(AHORA.plus(1, ChronoUnit.MINUTES)));
        assertEquals(FrescuraUbicacion.DEL_DIA, mama.frescura(AHORA.plus(5, ChronoUnit.MINUTES)));
        assertEquals(FrescuraUbicacion.ANTIGUA, mama.frescura(AHORA.plus(30, ChronoUnit.MINUTES)));
    }

    @Test
    void unMiembroSinConsentimientoNoPuedeCompartirUbicacion() {
        Familia familia = familia();
        familia.agregarMiembro(miembro("mie-1", "Mama", "mama@sami.test", false));

        assertThrows(IllegalArgumentException.class,
                () -> familia.actualizarUbicacion(
                        new MiembroId("mie-1"), new Coordenada(-0.2, -78.5), AHORA));
    }

    @Test
    void losMiembrosYEventosSeExponenComoCopiasInmutables() {
        Familia familia = familia();

        assertThrows(UnsupportedOperationException.class,
                () -> familia.miembros().add(miembro("mie-1", "Mama", "mama@sami.test", true)));
        assertThrows(UnsupportedOperationException.class,
                () -> familia.eventosDominio().clear());
    }

    @Test
    void elAgregadoNoExponeSetters() {
        boolean tieneSetters = java.util.Arrays.stream(Familia.class.getMethods())
                .anyMatch(metodo -> metodo.getName().startsWith("set"));
        assertFalse(tieneSetters, "El agregado no debe exponer setters");
    }
}
