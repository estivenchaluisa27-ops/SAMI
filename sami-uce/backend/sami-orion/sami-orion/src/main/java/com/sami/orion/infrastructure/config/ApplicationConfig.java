package com.sami.orion.infrastructure.config;

import com.sami.orion.application.service.ConstructorContexto;
import com.sami.orion.application.service.IntentRouter;
import com.sami.orion.application.service.OrionService;
import com.sami.orion.domain.port.ChatProviderPort;
import com.sami.orion.domain.port.SismosPort;
import com.sami.orion.infrastructure.outbound.ia.OpenAiCompatibleChatProvider;
import com.sami.orion.infrastructure.outbound.sismos.SismosRestAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

/**
 * Ensambla el dominio y la aplicacion con los adaptadores. Los servicios no
 * llevan anotaciones de Spring: se declaran aqui, igual que en los demas MS.
 */
@Configuration
@EnableConfigurationProperties(OrionProperties.class)
public class ApplicationConfig {

    @Bean
    public IntentRouter intentRouter() {
        return new IntentRouter();
    }

    @Bean
    public ConstructorContexto constructorContexto(SismosPort sismos) {
        return new ConstructorContexto(sismos);
    }

    @Bean
    public SismosPort sismosPort(RestClient.Builder builder, OrionProperties propiedades) {
        RestClient rest = builder.clone()
                .baseUrl(propiedades.getSismosUrl())
                .requestFactory(factory(propiedades))
                .build();
        return new SismosRestAdapter(rest);
    }

    @Bean
    public ChatProviderPort chatProvider(RestClient.Builder builder,
                                         OrionProperties propiedades,
                                         @Value("classpath:orion-system-prompt.txt") Resource prompt)
            throws IOException {
        String promptSistema = prompt.getContentAsString(StandardCharsets.UTF_8);
        RestClient.Builder cliente = builder.clone()
                .baseUrl(baseConBarra(propiedades.getBaseUrl()))
                .requestFactory(factory(propiedades));
        return new OpenAiCompatibleChatProvider(
                cliente.build(),
                propiedades.getApiKey(),
                propiedades.getModelo(),
                promptSistema);
    }

    @Bean
    public OrionService orionService(SismosPort sismos, ChatProviderPort chat,
                                     IntentRouter router, ConstructorContexto contexto) {
        return new OrionService(sismos, chat, router, contexto, Clock.systemUTC());
    }

    private static SimpleClientHttpRequestFactory factory(OrionProperties propiedades) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(propiedades.getTimeout().getConexion());
        factory.setReadTimeout(propiedades.getTimeout().getLectura());
        return factory;
    }

    /**
     * El adaptador resuelve "chat/completions" contra la base. RestClient no
     * inserta la barra sola, así que se normaliza aquí: sin ella la petición
     * saldría a ".../v1chat/completions".
     */
    static String baseConBarra(String baseUrl) {
        String base = baseUrl == null || baseUrl.isBlank()
                ? "https://api.groq.com/openai/v1"
                : baseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/";
    }
}
