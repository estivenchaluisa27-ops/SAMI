package com.sami.usuarios;

import com.sami.usuarios.application.result.SesionIniciada;
import com.sami.usuarios.application.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Comprueba que la base H2 en archivo conserva las cuentas al reiniciar la
 * aplicacion. Usa un directorio temporal, sin PostgreSQL ni red.
 */
class PersistenciaUsuariosTest {

    private static final String SECRETO_PRUEBA =
            "secreto-de-prueba-persistencia-1234567890abcdef";

    @TempDir
    Path tempDir;

    @Test
    void unUsuarioRegistradoSigueExistiendoTrasReiniciarElContexto() {
        String archivo = tempDir.resolve("usuarios")
                .toAbsolutePath().toString().replace('\\', '/');
        String url = "jdbc:h2:file:" + archivo + ";MODE=PostgreSQL";

        try (ConfigurableApplicationContext contexto = iniciar(url)) {
            contexto.getBean(UsuarioService.class)
                    .registrar("Ana Perez", "ana@example.test", "Clave123!");
        }

        try (ConfigurableApplicationContext contexto = iniciar(url)) {
            SesionIniciada sesion = contexto.getBean(UsuarioService.class)
                    .login("ana@example.test", "Clave123!");
            assertNotNull(sesion.token());
            assertEquals("ana@example.test", sesion.usuario().getEmail().valor());
        }
    }

    private ConfigurableApplicationContext iniciar(String url) {
        return new SpringApplicationBuilder(SamiUsuariosApplication.class)
                .web(WebApplicationType.SERVLET)
                .run(
                        "--server.port=0",
                        "--spring.datasource.url=" + url,
                        "--spring.datasource.username=sa",
                        "--spring.datasource.password=",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.jpa.hibernate.ddl-auto=update",
                        "--sami.jwt.secret=" + SECRETO_PRUEBA,
                        "--sami.demo.admin.email=false");
    }
}
