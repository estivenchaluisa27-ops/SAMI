package com.sami.sismos.infrastructure.config;

import com.sami.sismos.application.service.SismoService;
import com.sami.sismos.domain.port.FuenteSismosPort;
import com.sami.sismos.domain.port.PublicadorEventosPort;
import com.sami.sismos.domain.port.SismoRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensambla los casos de uso (capa application) con los adaptadores.
 * El servicio de aplicacion no lleva anotaciones de Spring: se declara aqui.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public SismoService sismoService(FuenteSismosPort fuente,
                                     SismoRepositoryPort repositorio,
                                     PublicadorEventosPort publicador) {
        return new SismoService(fuente, repositorio, publicador);
    }
}
