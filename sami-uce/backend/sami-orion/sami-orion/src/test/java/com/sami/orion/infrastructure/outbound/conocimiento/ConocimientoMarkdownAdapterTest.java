package com.sami.orion.infrastructure.outbound.conocimiento;

import com.sami.orion.domain.model.FragmentoConocimiento;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConocimientoMarkdownAdapterTest {

    @Test
    void cargaSoloLosDosArchivosConMetadatosYFragmentosDe150A250Palabras() throws IOException {
        Resource[] recursos = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:conocimiento/*.md");
        ConocimientoMarkdownAdapter base = ConocimientoMarkdownAdapter.desdeRecursos(recursos);

        Set<String> archivos = Arrays.stream(recursos)
                .map(Resource::getFilename)
                .collect(Collectors.toSet());
        assertEquals(Set.of("ayuda-sami.md", "emergencias-pendiente.md"), archivos);
        assertFalse(base.todos().isEmpty());

        for (FragmentoConocimiento fragmento : base.todos()) {
            assertEquals("SAMI", fragmento.fuente());
            assertTrue(fragmento.url().startsWith("https://"));
            assertEquals("2026-12-16", fragmento.version());
            assertFalse(fragmento.titulo().isBlank());
            assertFalse(fragmento.seccion().isBlank());
            int palabras = fragmento.texto().trim().split("\\s+").length;
            assertTrue(palabras >= 150 && palabras <= 250,
                    fragmento.archivo() + " / " + fragmento.seccion() + " tiene " + palabras + " palabras");
        }
    }

    @Test
    void parseaEncabezadoYSeparaSecciones() {
        String markdown = """
                titulo: Guía de prueba
                fuente: SAMI
                url: https://example.test/guia
                version: 2026-12-16

                # Guía de prueba

                ## Primera sección
                Texto de la primera sección.

                ## Segunda sección
                Texto de la segunda sección.
                """;

        List<FragmentoConocimiento> fragmentos = ConocimientoMarkdownAdapter.parsear(
                "guia.md", markdown);

        assertEquals(2, fragmentos.size());
        assertEquals("Guía de prueba", fragmentos.get(0).titulo());
        assertEquals("SAMI", fragmentos.get(0).fuente());
        assertEquals("https://example.test/guia", fragmentos.get(0).url());
        assertEquals("2026-12-16", fragmentos.get(0).version());
        assertEquals("Primera sección", fragmentos.get(0).seccion());
        assertEquals("Texto de la primera sección.", fragmentos.get(0).texto());
        assertEquals("Segunda sección", fragmentos.get(1).seccion());
    }
}
