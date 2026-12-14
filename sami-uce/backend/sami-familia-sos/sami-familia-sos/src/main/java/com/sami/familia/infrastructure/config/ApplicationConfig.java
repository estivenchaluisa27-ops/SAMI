package com.sami.familia.infrastructure.config;

import com.sami.familia.application.service.FamiliaService;
import com.sami.familia.application.service.SosService;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import com.sami.familia.domain.port.NotificadorContactosPort;
import com.sami.familia.domain.port.PublicadorEventosPort;
import com.sami.familia.domain.port.SosRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensambla los casos de uso (capa application) con los adaptadores.
 * Los servicios de aplicacion no llevan anotaciones de Spring: se declaran aqui.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public FamiliaService familiaService(FamiliaRepositoryPort repositorio,
                                         PublicadorEventosPort publicador) {
        return new FamiliaService(repositorio, publicador);
    }

    @Bean
    public SosService sosService(SosRepositoryPort sosRepositorio,
                                 FamiliaRepositoryPort familiaRepositorio,
                                 NotificadorContactosPort notificador,
                                 PublicadorEventosPort publicador) {
        return new SosService(sosRepositorio, familiaRepositorio, notificador, publicador);
    }
}
