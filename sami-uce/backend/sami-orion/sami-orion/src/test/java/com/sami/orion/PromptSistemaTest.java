package com.sami.orion;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptSistemaTest {

    @Test
    void exigeCitarTituloFuenteYUsarElBloqueConocimiento() throws IOException {
        String prompt = new ClassPathResource("orion-system-prompt.txt")
                .getContentAsString(StandardCharsets.UTF_8);

        assertTrue(prompt.contains("<CONOCIMIENTO>"));
        assertTrue(prompt.contains("título"));
        assertTrue(prompt.contains("fuente"));
        assertTrue(prompt.contains("No tengo información verificada sobre eso."));
        assertTrue(prompt.contains("911"));
        assertTrue(prompt.contains("IGEPN"));
        assertTrue(prompt.contains("aviso"));
        assertFalse(prompt.toLowerCase().contains("alerta oficial"));
    }
}
