package com.sami.alertas.infrastructure.config;

import com.sami.alertas.application.service.AlertaService;
import com.sami.alertas.application.service.ConfigAlertaService;
import com.sami.alertas.domain.port.AlertaRepositoryPort;
import com.sami.alertas.domain.port.ConfigAlertaRepositoryPort;
import com.sami.alertas.domain.port.PublicadorEventosPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensambla los casos de uso (capa application) con los adaptadores.
 * Los servicios de aplicacion no llevan anotaciones de Spring: se declaran aqui.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public AlertaService alertaService(AlertaRepositoryPort repositorio,
                                       PublicadorEventosPort publicador) {
        return new AlertaService(repositorio, publicador);
    }

    @Bean
    public ConfigAlertaService configAlertaService(ConfigAlertaRepositoryPort repositorio) {
        return new ConfigAlertaService(repositorio);
    }
}
