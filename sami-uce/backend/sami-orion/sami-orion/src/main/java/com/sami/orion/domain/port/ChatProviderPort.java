package com.sami.orion.domain.port;

import com.sami.orion.domain.model.TurnoChat;

import java.util.List;

/**
 * Puerto de salida hacia un proveedor LLM compatible con OpenAI.
 * La clave y la URL base viven solo en el adaptador de infraestructura.
 */
public interface ChatProviderPort {

    /** true si hay clave configurada; nunca expone la clave. */
    boolean disponible();

    String responder(String contexto, List<TurnoChat> historial, String pregunta);
}
