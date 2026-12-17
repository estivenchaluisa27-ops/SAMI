package com.sami.orion.infrastructure.inbound.rest;

import com.sami.orion.application.service.OrionService;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.TurnoChat;
import com.sami.orion.domain.port.ChatProviderPort;
import com.sami.orion.infrastructure.config.OrionProperties;
import com.sami.orion.infrastructure.inbound.rest.dto.PeticionChat;
import com.sami.orion.infrastructure.inbound.rest.dto.RespuestaChat;
import com.sami.orion.infrastructure.inbound.rest.dto.TurnoChatRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** API del asistente ORION. */
@RestController
@RequestMapping("/api/orion")
public class OrionController {

    private final OrionService servicio;
    private final LimitadorTasa limitador;
    private final ChatProviderPort chat;
    private final OrionProperties propiedades;

    public OrionController(OrionService servicio, LimitadorTasa limitador,
                           ChatProviderPort chat, OrionProperties propiedades) {
        this.servicio = servicio;
        this.limitador = limitador;
        this.chat = chat;
        this.propiedades = propiedades;
    }

    @PostMapping("/chat")
    public RespuestaChat chat(@Valid @RequestBody PeticionChat peticion,
                              HttpServletRequest request) {
        if (!limitador.permitir(request.getRemoteAddr())) {
            throw new DemasiadasSolicitudesException();
        }

        List<TurnoChat> historial = peticion.historial() == null
                ? List.of()
                : peticion.historial().stream().map(TurnoChatRequest::aDominio).toList();

        return RespuestaChat.de(servicio.responder(
                peticion.mensaje(),
                historial,
                AmbitoConsulta.desde(peticion.ambito())));
    }

    /** Salud del servicio. Nunca expone la clave ni la URL del proveedor. */
    @GetMapping("/estado")
    public Map<String, Object> estado() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("servicio", "sami-orion");
        estado.put("estado", "ok");
        estado.put("modoIa", chat.disponible() ? "disponible" : "datos");
        estado.put("modelo", propiedades.getModelo());
        estado.put("limite", "20 por minuto por IP");
        estado.put("conversacionesGuardadas", false);
        return estado;
    }
}
