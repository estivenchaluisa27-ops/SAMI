package com.sami.usuarios;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Evidencia de que el dominio es independiente de la infraestructura:
 * no importa Spring, Jakarta Persistence ni JJWT. La prueba no levanta
 * ningun contexto; solo inspecciona el codigo fuente del paquete domain.
 */
class DominioSinFrameworkTest {

    @Test
    void elDominioNoDependeDeSpringJpaNiJjwt() throws Exception {
        Path dominio = Path.of("src", "main", "java", "com", "sami", "usuarios", "domain");
        assertTrue(Files.isDirectory(dominio), "No se encontro el paquete domain: " + dominio.toAbsolutePath());

        List<String> infracciones;
        try (var archivos = Files.walk(dominio)) {
            infracciones = archivos
                    .filter(archivo -> archivo.toString().endsWith(".java"))
                    .filter(this::importaFramework)
                    .map(Path::toString)
                    .toList();
        }

        assertTrue(infracciones.isEmpty(),
                "El dominio no debe importar frameworks de infraestructura: " + infracciones);
    }

    private boolean importaFramework(Path archivo) {
        try {
            String fuente = Files.readString(archivo);
            return fuente.contains("org.springframework")
                    || fuente.contains("jakarta.persistence")
                    || fuente.contains("io.jsonwebtoken");
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + archivo, e);
        }
    }
}
