package com.sami.orion.infrastructure.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplicationConfigTest {

    @Test
    void normalizaLaBaseDelProveedorConUnaSolaBarraFinal() {
        assertEquals("https://api.groq.com/openai/v1/",
                ApplicationConfig.baseConBarra("https://api.groq.com/openai/v1"));
        assertEquals("https://api.groq.com/openai/v1/",
                ApplicationConfig.baseConBarra("https://api.groq.com/openai/v1/"));
        assertEquals("https://api.groq.com/openai/v1/",
                ApplicationConfig.baseConBarra("  https://api.groq.com/openai/v1///  "));
    }

    @Test
    void unaBaseVaciaUsaElValorPublicoPorDefecto() {
        assertEquals("https://api.groq.com/openai/v1/", ApplicationConfig.baseConBarra(null));
        assertEquals("https://api.groq.com/openai/v1/", ApplicationConfig.baseConBarra("   "));
    }
}
