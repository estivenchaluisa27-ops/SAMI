package com.sami.orion.infrastructure.outbound.ia;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.sami.orion.domain.exception.ProveedorIaException;
import com.sami.orion.domain.model.TurnoChat;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiCompatibleChatProviderTest {

    private MockRestServiceServer servidor;
    private RestClient.Builder builder;

    @BeforeEach
    void preparar() {
        builder = RestClient.builder().baseUrl("https://api.groq.com/openai/v1/");
        servidor = MockRestServiceServer.bindTo(builder).build();
    }

    @Test
    void enviaBearerModeloPromptEHistorialYLeeLaPrimeraOpcion() {
        servidor.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer clave-de-prueba"))
                .andExpect(jsonPath("$.model").value("modelo-demo"))
                .andExpect(jsonPath("$.temperature").value(0.2))
                .andExpect(jsonPath("$.max_tokens").value(500))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[1].content").value("Hola"))
                .andExpect(jsonPath("$.messages[2].role").value("assistant"))
                .andExpect(jsonPath("$.messages[3].content").value("¿Qué sismos hubo?"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"Respuesta de prueba."}}]}
                        """, MediaType.APPLICATION_JSON));

        OpenAiCompatibleChatProvider proveedor = new OpenAiCompatibleChatProvider(
                builder.build(), "clave-de-prueba", "modelo-demo", "Prompt del sistema.");

        String respuesta = proveedor.responder(
                "<DATOS>contexto</DATOS>",
                List.of(TurnoChat.usuario("Hola"), TurnoChat.asistente("Hola, ¿en qué ayudo?")),
                "¿Qué sismos hubo?");

        assertEquals("Respuesta de prueba.", respuesta);
        assertTrue(proveedor.disponible());
        servidor.verify();
    }

    @Test
    void sinClaveSeDeclaraNoDisponibleYFallaSiSeUsa() {
        OpenAiCompatibleChatProvider proveedor = new OpenAiCompatibleChatProvider(
                builder.build(), "  ", "modelo-demo", "Prompt.");

        assertFalse(proveedor.disponible());
        assertThrows(ProveedorIaException.class,
                () -> proveedor.responder("datos", List.of(), "pregunta"));
    }

    @Test
    void un429SeConvierteEnExcepcionDelDominio() {
        servidor.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        OpenAiCompatibleChatProvider proveedor = new OpenAiCompatibleChatProvider(
                builder.build(), "clave", "modelo-demo", "Prompt.");

        assertThrows(ProveedorIaException.class,
                () -> proveedor.responder("datos", List.of(), "pregunta"));
    }

    @Test
    void unaRespuestaSinContenidoFallaSinDevolverTextoVacio() {
        servidor.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"   "}}]}
                        """, MediaType.APPLICATION_JSON));

        OpenAiCompatibleChatProvider proveedor = new OpenAiCompatibleChatProvider(
                builder.build(), "clave", "modelo-demo", "Prompt.");

        assertThrows(ProveedorIaException.class,
                () -> proveedor.responder("datos", List.of(), "pregunta"));
    }
}
