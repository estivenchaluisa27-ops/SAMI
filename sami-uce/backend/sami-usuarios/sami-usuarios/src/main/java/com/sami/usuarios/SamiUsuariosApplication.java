package com.sami.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Punto de entrada del Microservicio MS4 - Usuarios.
 *
 * Funciones:
 *   - Registro de usuarios (con password encriptado con BCrypt).
 *   - Login con verificacion de credenciales.
 *   - Emision de tokens JWT para mantener sesion.
 *   - Roles: USUARIO, RESCATISTA, ADMINISTRADOR.
 *   - Endpoints protegidos por Spring Security.
 *
 * @EnableMethodSecurity activa @PreAuthorize en los controllers
 *   (ej: @PreAuthorize("hasRole('ADMINISTRADOR')") para listar todos los usuarios).
 */
@SpringBootApplication
@EnableMethodSecurity
public class SamiUsuariosApplication {

    public static void main(String[] args) {
        SpringApplication.run(SamiUsuariosApplication.class, args);
    }
}