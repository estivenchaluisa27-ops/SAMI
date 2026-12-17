package com.sami.orion.application.service;

import com.sami.orion.domain.model.FragmentoConocimiento;
import com.sami.orion.infrastructure.outbound.conocimiento.ConocimientoMarkdownAdapter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecuperadorConocimientoTest {

    private static ConocimientoMarkdownAdapter base;
    private final RecuperadorConocimiento recuperador = new RecuperadorConocimiento();

    @BeforeAll
    static void cargarBase() throws IOException {
        base = ConocimientoMarkdownAdapter.desdeRecursos(
                new PathMatchingResourcePatternResolver().getResources("classpath*:conocimiento/*.md"));
    }

    @Test
    void consultaDeColoresRecuperaAyudaSami() {
        List<FragmentoConocimiento> resultado = recuperador.recuperar(
                "¿De qué color son los sismos?", base.todos());

        assertFalse(resultado.isEmpty());
        assertEquals("ayuda-sami.md", resultado.get(0).archivo());
        assertTrue(resultado.get(0).seccion().contains("Colores"));
        assertEquals("Ayuda de SAMI", resultado.get(0).titulo());
        assertEquals("SAMI", resultado.get(0).fuente());
    }

    @Test
    void consultaDeRutasDeEvacuacionRecuperaEmergenciasPendiente() {
        List<FragmentoConocimiento> resultado = recuperador.recuperar(
                "¿Cuáles son las rutas de evacuación y zonas seguras?", base.todos());

        assertFalse(resultado.isEmpty());
        assertEquals("emergencias-pendiente.md", resultado.get(0).archivo());
        assertTrue(resultado.get(0).seccion().toLowerCase().contains("rutas"));
        assertTrue(resultado.get(0).texto().contains("No tengo información verificada sobre eso."));
    }

    @Test
    void devuelveComoMaximoTresFragmentos() {
        List<FragmentoConocimiento> resultado = recuperador.recuperar(
                "sismos magnitud mapa Ecuador SAMI ORION", base.todos());

        assertFalse(resultado.isEmpty());
        assertTrue(resultado.size() <= RecuperadorConocimiento.MAX_FRAGMENTOS);
        assertEquals(3, resultado.size());
    }

    @Test
    void sinCoincidenciasRelevantesDevuelveListaVacia() {
        List<FragmentoConocimiento> resultado = recuperador.recuperar(
                "¿Cuál es la capital de Francia?", base.todos());

        assertTrue(resultado.isEmpty());
        assertTrue(recuperador.recuperar("", base.todos()).isEmpty());
        assertTrue(recuperador.recuperar(null, base.todos()).isEmpty());
    }

    @Test
    void elBloqueIncluyeTituloFuenteArchivoYEtiquetas() {
        List<FragmentoConocimiento> resultado = recuperador.recuperar(
                "colores de magnitud", base.todos());

        String bloque = RecuperadorConocimiento.bloque(resultado);

        assertTrue(bloque.startsWith("<CONOCIMIENTO>"));
        assertTrue(bloque.endsWith("</CONOCIMIENTO>"));
        assertTrue(bloque.contains("Ayuda de SAMI"));
        assertTrue(bloque.contains("Fuente: SAMI"));
        assertTrue(bloque.contains("Archivo: ayuda-sami.md"));
        assertTrue(bloque.contains("Versión: 2026-12-16"));
        assertFalse(RecuperadorConocimiento.bloque(List.of()).contains("ayuda-sami.md"));
    }
}
