package com.sami.orion.application.service;

import com.sami.orion.application.model.IntencionConsulta;
import com.sami.orion.domain.model.AmbitoConsulta;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntentRouterTest {

    private final IntentRouter router = new IntentRouter();

    @Test
    void respondeElUltimoSismoDeEcuadorSinUsarIa() {
        IntencionConsulta intencion = router.clasificar("¿Cuál fue el último sismo en Ecuador?", null);

        assertEquals(IntencionConsulta.TipoConsulta.ULTIMO, intencion.tipo());
        assertEquals(AmbitoConsulta.ECUADOR, intencion.ambito());
    }

    @Test
    void entiendeCantidadesEnPalabrasYDigitos() {
        IntencionConsulta tres = router.clasificar("Tres últimos sismos en Ecuador", null);
        IntencionConsulta cinco = router.clasificar("muéstrame los últimos 5 sismos", null);

        assertEquals(IntencionConsulta.TipoConsulta.ULTIMOS, tres.tipo());
        assertEquals(3, tres.cantidad());
        assertEquals(5, cinco.cantidad());
    }

    @Test
    void detectaElSismoMasFuerteDeHoyEnElMundo() {
        IntencionConsulta intencion = router
                .clasificar("Sismo más fuerte de hoy en el mundo", AmbitoConsulta.ECUADOR);

        assertEquals(IntencionConsulta.TipoConsulta.MAS_FUERTE, intencion.tipo());
        assertEquals(AmbitoConsulta.MUNDO, intencion.ambito());
        assertTrue(intencion.soloHoy());
    }

    @Test
    void respondeConteosYConsejosSinRed() {
        assertEquals(IntencionConsulta.TipoConsulta.CONTEO,
                router.clasificar("¿Cuántos sismos hubo esta semana?", null).tipo());
        assertEquals(IntencionConsulta.TipoConsulta.CONSEJO,
                router.clasificar("¿Qué hago durante un sismo?", null).tipo());
    }

    @Test
    void delegaALaIaCuandoNoEsUnaConsultaDeDatos() {
        IntencionConsulta intencion = router.clasificar("¿Por qué tiembla en la costa?", null);

        assertEquals(IntencionConsulta.TipoConsulta.IA, intencion.tipo());
        assertEquals(AmbitoConsulta.ECUADOR, intencion.ambito());
    }

    @Test
    void sinMencionDePaisUsaElAmbitoRecibido() {
        IntencionConsulta intencion = router.clasificar("último sismo", AmbitoConsulta.MUNDO);

        assertEquals(IntencionConsulta.TipoConsulta.ULTIMO, intencion.tipo());
        assertEquals(AmbitoConsulta.MUNDO, intencion.ambito());
    }

    @Test
    void acentosYMayusculasNoCambianLaClasificacion() {
        assertEquals(IntencionConsulta.TipoConsulta.ULTIMO,
                router.clasificar("ÚLTIMO SISMO EN GALÁPAGOS", null).tipo());
        assertEquals(IntencionConsulta.TipoConsulta.CONSEJO,
                router.clasificar("¿Cómo debo actuar en una emergencia?", null).tipo());
    }

    @Test
    void lasRutasDeEvacuacionSeDeleganAlConocimientoYNoAlConsejoGenerico() {
        IntencionConsulta rutas = router.clasificar("¿Cuáles son las rutas de evacuación?", null);
        IntencionConsulta zonas = router.clasificar("¿Dónde están las zonas seguras?", null);

        assertEquals(IntencionConsulta.TipoConsulta.IA, rutas.tipo());
        assertEquals(IntencionConsulta.TipoConsulta.IA, zonas.tipo());
    }

    @Test
    void unMensajeVacioSeDelegaALaIaParaQueRespondaConCortesia() {
        assertEquals(IntencionConsulta.TipoConsulta.IA, router.clasificar("   ", null).tipo());
    }
}
