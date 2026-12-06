package com.sami.alertas;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Evidencia de que el dominio y los casos de uso son independientes de la
 * infraestructura: no importan Spring, Jakarta Persistence, Hibernate ni JJWT.
 * La prueba no levanta ningun contexto; solo inspecciona el codigo fuente.
 */
class DominioSinFrameworkTest {

    @Test
    void elDominioYLaAplicacionNoDependenDeFrameworks() throws Exception {
        List<Path> paquetes = List.of(
                Path.of("src", "main", "java", "com", "sami", "alertas", "domain"),
                Path.of("src", "main", "java", "com", "sami", "alertas", "application")
        );

        List<String> infracciones = new ArrayList<>();
        for (Path paquete : paquetes) {
            assertTrue(Files.isDirectory(paquete),
                    "No se encontro el paquete: " + paquete.toAbsolutePath());
            try (var archivos = Files.walk(paquete)) {
                archivos.filter(archivo -> archivo.toString().endsWith(".java"))
                        .filter(this::importaFramework)
                        .map(Path::toString)
                        .forEach(infracciones::add);
            }
        }

        assertTrue(infracciones.isEmpty(),
                "El dominio y la aplicacion no deben importar frameworks de infraestructura: "
                        + infracciones);
    }

    private boolean importaFramework(Path archivo) {
        try {
            String fuente = Files.readString(archivo);
            return fuente.contains("org.springframework")
                    || fuente.contains("jakarta.persistence")
                    || fuente.contains("org.hibernate")
                    || fuente.contains("io.jsonwebtoken");
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + archivo, e);
        }
    }
}
