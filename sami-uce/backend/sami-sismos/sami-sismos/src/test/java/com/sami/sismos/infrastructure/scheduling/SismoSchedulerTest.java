package com.sami.sismos.infrastructure.scheduling;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Prueba de la regla RN-03 sin levantar el contexto de Spring: solo lee la
 * anotacion que dispara la ingesta y la propiedad que fija el intervalo.
 */
class SismoSchedulerTest {

    @Test
    void elRefrescoPorDefectoEsSesentaSegundos() throws Exception {
        Scheduled programado = SismoScheduler.class
                .getMethod("actualizar")
                .getAnnotation(Scheduled.class);

        assertNotNull(programado, "La ingesta debe estar programada");
        assertEquals("${sami.usgs.refresco-ms:60000}", programado.fixedDelayString());
    }

    @Test
    void laConfiguracionDeclaraSesentaSegundos() throws Exception {
        Properties propiedades = new Properties();
        try (InputStream entrada = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            assertNotNull(entrada, "Debe existir application.properties");
            propiedades.load(entrada);
        }

        assertEquals("60000", propiedades.getProperty("sami.usgs.refresco-ms"));
    }
}
