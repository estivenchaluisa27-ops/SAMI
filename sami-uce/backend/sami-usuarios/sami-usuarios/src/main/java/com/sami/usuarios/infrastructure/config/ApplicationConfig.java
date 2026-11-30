package com.sami.usuarios.infrastructure.config;

import com.sami.usuarios.application.service.UsuarioService;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.PublicadorEventosPort;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensambla los casos de uso (capa application) con los adaptadores.
 * El servicio de aplicacion no lleva anotaciones de Spring: se declara aqui.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public UsuarioService usuarioService(UsuarioRepositoryPort repositorio,
                                         PasswordHasherPort hasher,
                                         TokenPort tokens,
                                         PublicadorEventosPort publicador) {
        return new UsuarioService(repositorio, hasher, tokens, publicador);
    }
}
