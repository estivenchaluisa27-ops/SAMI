package com.sami.orion.infrastructure.outbound.ia;

import com.sami.orion.domain.exception.ProveedorIaException;
import com.sami.orion.domain.model.RolMensaje;
import com.sami.orion.domain.model.TurnoChat;
import com.sami.orion.domain.port.ChatProviderPort;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador para cualquier API compatible con OpenAI:
 * POST {baseUrl}/chat/completions con Bearer y el modelo configurado.
 *
 * <p>No guarda conversaciones ni registra mensajes. La clave llega desde la
 * configuracion del servidor y no se incluye en excepciones ni en logs.</p>
 */
public class OpenAiCompatibleChatProvider implements ChatProviderPort {

    private static final double TEMPERATURA = 0.2;
    private static final int MAX_TOKENS = 500;

    private final RestClient rest;
    private final boolean disponible;
    private final String apiKey;
    private final String modelo;
    private final String promptSistema;

    public OpenAiCompatibleChatProvider(RestClient rest, String apiKey,
                                        String modelo, String promptSistema) {
        this.rest = rest;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.disponible = !this.apiKey.isEmpty();
        this.modelo = modelo;
        this.promptSistema = promptSistema == null ? "" : promptSistema;
    }

    @Override
    public boolean disponible() {
        return disponible;
    }

    @Override
    public String responder(String contexto, List<TurnoChat> historial, String pregunta) {
        if (!disponible) {
            throw new ProveedorIaException("No hay clave de IA configurada");
        }

        List<Map<String, String>> mensajes = new ArrayList<>();
        mensajes.add(Map.of("role", "system",
                "content", promptSistema + "\n\n" + (contexto == null ? "" : contexto)));

        for (TurnoChat turno : historial == null ? List.<TurnoChat>of() : historial) {
            mensajes.add(Map.of(
                    "role", turno.rol() == RolMensaje.USUARIO ? "user" : "assistant",
                    "content", turno.contenido()));
        }
        mensajes.add(Map.of("role", "user", "content", pregunta));

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("model", modelo);
        cuerpo.put("temperature", TEMPERATURA);
        cuerpo.put("max_tokens", MAX_TOKENS);
        cuerpo.put("messages", mensajes);

        try {
            JsonNode respuesta = rest.post()
                    .uri("chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .body(cuerpo)
                    .retrieve()
                    .body(JsonNode.class);

            String contenido = respuesta == null
                    ? ""
                    : respuesta.path("choices").path(0).path("message").path("content").asText("");
            if (contenido.isBlank()) {
                throw new ProveedorIaException("El proveedor de IA devolvio una respuesta vacia");
            }
            return contenido.trim();
        } catch (RestClientException e) {
            // Sin cuerpo ni cabeceras en el mensaje: pueden contener datos de la peticion.
            throw new ProveedorIaException("El proveedor de IA no respondio", e);
        }
    }
}
