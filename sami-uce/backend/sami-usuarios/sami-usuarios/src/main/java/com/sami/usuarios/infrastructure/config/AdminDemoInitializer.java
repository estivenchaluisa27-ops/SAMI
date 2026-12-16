package com.sami.usuarios.infrastructure.config;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.NombreUsuario;
import com.sami.usuarios.domain.model.PasswordHash;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Crea una cuenta ADMINISTRADOR de demostracion cuando se configuran las
 * propiedades {@code sami.demo.admin.*} (por ejemplo, desde run-local.ps1).
 *
 * <p>En produccion estas propiedades no se definen, por lo que el bean no se
 * carga y la aplicacion nunca crea administradores por su cuenta.</p>
 */
@Component
@ConditionalOnProperty(name = "sami.demo.admin.email")
public class AdminDemoInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminDemoInitializer.class);

    private final UsuarioRepositoryPort repositorio;
    private final PasswordHasherPort hasher;
    private final String nombre;
    private final String email;
    private final String password;

    public AdminDemoInitializer(UsuarioRepositoryPort repositorio,
                                PasswordHasherPort hasher,
                                @Value("${sami.demo.admin.nombre:Administrador SAMI}") String nombre,
                                @Value("${sami.demo.admin.email}") String email,
                                @Value("${sami.demo.admin.password}") String password) {
        this.repositorio = repositorio;
        this.hasher = hasher;
        this.nombre = nombre;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        Email correo = new Email(email);
        if (repositorio.existePorEmail(correo)) {
            log.info("Cuenta ADMIN de demostracion ya existe: {}", correo);
            return;
        }

        Usuario admin = Usuario.registrar(
                new NombreUsuario(nombre),
                correo,
                new PasswordHash(hasher.hashear(password)),
                Rol.ADMINISTRADOR,
                Instant.now()
        );
        repositorio.guardar(admin);
        log.info("Cuenta ADMIN de demostracion creada: {}", correo);
    }
}
