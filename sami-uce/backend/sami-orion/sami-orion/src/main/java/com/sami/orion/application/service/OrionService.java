package com.sami.orion.application.service;

import com.sami.orion.application.model.ContextoSismos;
import com.sami.orion.application.model.IntencionConsulta;
import com.sami.orion.domain.exception.SismosNoDisponiblesException;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.Avisos;
import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.FragmentoConocimiento;
import com.sami.orion.domain.model.ModoRespuesta;
import com.sami.orion.domain.model.RespuestaOrion;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.model.TurnoChat;
import com.sami.orion.domain.port.ChatProviderPort;
import com.sami.orion.domain.port.ConocimientoPort;
import com.sami.orion.domain.port.SismosPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Caso de uso de ORION: enruta la pregunta, responde con datos verificables y
 * usa la IA solo cuando aporta valor. Ante falta de clave, timeout, 429 o 5xx
 * degrada a una respuesta de datos; nunca inventa sismos.
 */
public class OrionService {

    public static final int MAX_MENSAJE = 500;
    public static final String SIN_CONOCIMIENTO = "No tengo información verificada sobre eso.";
    private static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZONA_ECUADOR);

    private final SismosPort sismos;
    private final ChatProviderPort chat;
    private final IntentRouter router;
    private final ConstructorContexto contexto;
    private final ConocimientoPort conocimiento;
    private final RecuperadorConocimiento recuperador;
    private final Clock reloj;

    public OrionService(SismosPort sismos, ChatProviderPort chat) {
        this(sismos, chat, new IntentRouter(), new ConstructorContexto(sismos),
                () -> List.of(), Clock.systemUTC());
    }

    public OrionService(SismosPort sismos, ChatProviderPort chat,
                        IntentRouter router, ConstructorContexto contexto, Clock reloj) {
        this(sismos, chat, router, contexto, () -> List.of(), reloj);
    }

    public OrionService(SismosPort sismos, ChatProviderPort chat,
                        IntentRouter router, ConstructorContexto contexto,
                        ConocimientoPort conocimiento, Clock reloj) {
        this.sismos = sismos;
        this.chat = chat;
        this.router = router;
        this.contexto = contexto;
        this.conocimiento = conocimiento == null ? () -> List.of() : conocimiento;
        this.recuperador = new RecuperadorConocimiento();
        this.reloj = reloj;
    }

    public RespuestaOrion responder(String mensaje, List<TurnoChat> historial, AmbitoConsulta ambito) {
        String limpio = validar(mensaje);
        AmbitoConsulta ambitoEfectivo = ambito == null ? AmbitoConsulta.POR_DEFECTO : ambito;
        List<TurnoChat> conversacion = historial == null ? List.of() : List.copyOf(historial);
        IntencionConsulta intencion = router.clasificar(limpio, ambitoEfectivo);

        try {
            return switch (intencion.tipo()) {
                case ULTIMO -> ultimo(intencion);
                case ULTIMOS -> ultimos(intencion);
                case MAS_FUERTE -> masFuerte(intencion);
                case CONTEO -> conteo(intencion);
                case CONSEJO -> consejo();
                case IA -> responderConIa(limpio, conversacion, intencion.ambito());
            };
        } catch (SismosNoDisponiblesException e) {
            return new RespuestaOrion(Avisos.SIN_DATOS, ModoRespuesta.DATOS,
                    List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
        }
    }

    private String validar(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException("El mensaje es obligatorio");
        }
        String limpio = mensaje.trim();
        if (limpio.length() > MAX_MENSAJE) {
            throw new IllegalArgumentException(
                    "El mensaje no puede superar " + MAX_MENSAJE + " caracteres");
        }
        return limpio;
    }

    private RespuestaOrion responderConIa(String pregunta, List<TurnoChat> historial,
                                          AmbitoConsulta ambito) {
        List<FragmentoConocimiento> base = conocimiento.todos();
        List<FragmentoConocimiento> sabidos = base.isEmpty()
                ? List.of()
                : recuperador.recuperar(pregunta, base, RecuperadorConocimiento.MAX_FRAGMENTOS);
        if (!base.isEmpty() && sabidos.isEmpty()) {
            return sinConocimiento();
        }

        if (!chat.disponible()) {
            return respaldo(ambito, "No hay una clave de IA configurada.");
        }

        ContextoSismos datos;
        try {
            datos = contexto.construir();
        } catch (SismosNoDisponiblesException e) {
            return new RespuestaOrion(Avisos.SIN_DATOS, ModoRespuesta.DATOS,
                    List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
        }

        String contextoCompleto = datos.texto();
        if (!sabidos.isEmpty()) {
            contextoCompleto = contextoCompleto + "\n\n" + RecuperadorConocimiento.bloque(sabidos);
        }

        try {
            String respuesta = chat.responder(contextoCompleto, historial, pregunta);
            if (respuesta == null || respuesta.isBlank()) {
                throw new IllegalStateException("El proveedor devolvio una respuesta vacia");
            }
            return new RespuestaOrion(respuesta, ModoRespuesta.IA,
                    List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
        } catch (RuntimeException e) {
            // Timeout, 429, 5xx o respuesta invalida: se degrada sin romper el chat.
            return respaldoConContexto(datos, ambito);
        }
    }

    private static RespuestaOrion sinConocimiento() {
        return new RespuestaOrion(SIN_CONOCIMIENTO, ModoRespuesta.DATOS,
                List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
    }

    private RespuestaOrion ultimo(IntencionConsulta intencion) {
        ConsultaSismos consulta = consultar(intencion.ambito(), 1);
        if (consulta.vacia()) {
            return datos(textoVacio(intencion.ambito()));
        }
        SismoResumen sismo = masReciente(consulta.sismos());
        String texto = "El último sismo registrado en " + intencion.ambito().nombreVisible()
                + " fue M" + magnitud(sismo) + " en " + sismo.lugar()
                + ", el " + FECHA_HORA.format(sismo.tiempo())
                + " (" + ConstructorContexto.hace(sismo.tiempo(), reloj.instant()) + ")"
                + ", a " + profundidad(sismo) + " km de profundidad.\n\n"
                + Avisos.AVISO_GENERAL;
        return datos(texto);
    }

    private RespuestaOrion ultimos(IntencionConsulta intencion) {
        int cantidad = Math.max(1, Math.min(10, intencion.cantidad()));
        ConsultaSismos consulta = consultar(intencion.ambito(), cantidad);
        if (consulta.vacia()) {
            return datos(textoVacio(intencion.ambito()));
        }
        List<SismoResumen> lista = consulta.sismos().stream()
                .sorted(Comparator.comparing(SismoResumen::tiempo).reversed())
                .limit(cantidad)
                .toList();

        StringBuilder texto = new StringBuilder();
        texto.append("Últimos ").append(lista.size()).append(" sismos en ")
                .append(intencion.ambito().nombreVisible()).append(":\n");
        for (SismoResumen sismo : lista) {
            texto.append("- M").append(magnitud(sismo))
                    .append(" en ").append(sismo.lugar())
                    .append(", ").append(FECHA_HORA.format(sismo.tiempo()))
                    .append(" (").append(ConstructorContexto.hace(sismo.tiempo(), reloj.instant())).append(")")
                    .append(", ").append(profundidad(sismo)).append(" km de profundidad.\n");
        }
        texto.append('\n').append(Avisos.AVISO_GENERAL);
        return datos(texto.toString());
    }

    private RespuestaOrion masFuerte(IntencionConsulta intencion) {
        ConsultaSismos consulta = consultar(intencion.ambito(), 0);
        Instant ahora = reloj.instant();
        List<SismoResumen> candidatos = consulta.sismos().stream()
                .filter(s -> !intencion.soloHoy()
                        || !s.tiempo().isBefore(ahora.minus(Duration.ofHours(24))))
                .toList();

        if (candidatos.isEmpty()) {
            String texto = intencion.soloHoy()
                    ? "USGS no registra sismos en " + intencion.ambito().nombreVisible()
                    + " en las últimas 24 horas."
                    : textoVacio(intencion.ambito());
            return datos(texto);
        }

        SismoResumen fuerte = candidatos.stream()
                .max(Comparator.comparingDouble(SismoResumen::magnitud)
                        .thenComparing(SismoResumen::tiempo))
                .orElseThrow();

        String ventana = intencion.soloHoy() ? "hoy" : "en la última semana";
        String texto = "El sismo más fuerte " + ventana + " en "
                + intencion.ambito().nombreVisible() + " fue M" + magnitud(fuerte)
                + " en " + fuerte.lugar()
                + ", el " + FECHA_HORA.format(fuerte.tiempo())
                + " (" + ConstructorContexto.hace(fuerte.tiempo(), ahora) + ")"
                + ", a " + profundidad(fuerte) + " km de profundidad.\n\n"
                + Avisos.AVISO_GENERAL;
        return datos(texto);
    }

    private RespuestaOrion conteo(IntencionConsulta intencion) {
        ConsultaSismos consulta = consultar(intencion.ambito(), 0);
        if (consulta.total() == 0) {
            return datos(textoVacio(intencion.ambito()));
        }
        String texto = "USGS registra " + consulta.total() + " sismos en "
                + intencion.ambito().nombreVisible() + " en la última semana: "
                + consulta.conteoDe("rojo") + " de magnitud roja (M >= 6.0), "
                + consulta.conteoDe("naranja") + " naranja (4.0-5.9) y "
                + consulta.conteoDe("verde") + " verde (M < 4.0).\n\n"
                + Avisos.AVISO_GENERAL;
        return datos(texto);
    }

    private RespuestaOrion consejo() {
        String texto = "Durante un sismo: agáchate, cúbrete y agárrate de algo firme. "
                + "Aléjate de ventanas y de objetos que puedan caer; no uses ascensores. "
                + "Si estás en la costa y el sismo fue fuerte o largo, busca un punto alto por posible tsunami. "
                + "Después, revisa heridos y daños y sigue las indicaciones oficiales del IGEPN "
                + "y de la autoridad de gestión de riesgos. En una emergencia llama al 911.\n\n"
                + Avisos.AVISO_GENERAL;
        return datos(texto);
    }

    private RespuestaOrion respaldo(AmbitoConsulta ambito, String motivo) {
        try {
            ContextoSismos datos = contexto.construir();
            return respaldoConContexto(datos, ambito, motivo);
        } catch (SismosNoDisponiblesException e) {
            return new RespuestaOrion(Avisos.SIN_DATOS, ModoRespuesta.DATOS,
                    List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
        }
    }

    private RespuestaOrion respaldoConContexto(ContextoSismos datos, AmbitoConsulta ambito) {
        return respaldoConContexto(datos, ambito, "No pude generar una explicacion con IA en este momento.");
    }

    private RespuestaOrion respaldoConContexto(ContextoSismos datos, AmbitoConsulta ambito, String motivo) {
        ConsultaSismos consulta = ambito == AmbitoConsulta.ECUADOR ? datos.ecuador() : datos.mundo();
        StringBuilder texto = new StringBuilder();
        texto.append(motivo).append(" Este es el resumen con datos en vivo:\n");
        texto.append("- ").append(consulta.total()).append(" sismos en ")
                .append(ambito.nombreVisible()).append(" en la última semana (")
                .append(consulta.conteoDe("rojo")).append(" rojos, ")
                .append(consulta.conteoDe("naranja")).append(" naranjas, ")
                .append(consulta.conteoDe("verde")).append(" verdes).\n");

        List<SismoResumen> ultimos = consulta.sismos().stream()
                .sorted(Comparator.comparing(SismoResumen::tiempo).reversed())
                .limit(3)
                .toList();
        for (SismoResumen sismo : ultimos) {
            texto.append("- M").append(magnitud(sismo)).append(" en ").append(sismo.lugar())
                    .append(", ").append(FECHA_HORA.format(sismo.tiempo()))
                    .append(" (").append(ConstructorContexto.hace(sismo.tiempo(), reloj.instant())).append(").\n");
        }
        texto.append('\n').append(Avisos.AVISO_GENERAL);
        return new RespuestaOrion(texto.toString(), ModoRespuesta.DATOS,
                List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
    }

    private ConsultaSismos consultar(AmbitoConsulta ambito, int limite) {
        ConsultaSismos consulta = sismos.consultar(ambito, limite);
        return consulta == null ? new ConsultaSismos(List.of(), java.util.Map.of(), null) : consulta;
    }

    private static SismoResumen masReciente(List<SismoResumen> sismos) {
        return sismos.stream()
                .max(Comparator.comparing(SismoResumen::tiempo))
                .orElseThrow();
    }

    private RespuestaOrion datos(String texto) {
        return new RespuestaOrion(texto, ModoRespuesta.DATOS,
                List.of(Avisos.FUENTE_USGS), Avisos.AVISO_GENERAL);
    }

    private static String textoVacio(AmbitoConsulta ambito) {
        return ambito == AmbitoConsulta.ECUADOR
                ? Avisos.SIN_SISMOS_ECUADOR
                : Avisos.SIN_SISMOS_MUNDO;
    }

    private static String magnitud(SismoResumen sismo) {
        return String.format(Locale.ROOT, "%.1f", sismo.magnitud());
    }

    private static String profundidad(SismoResumen sismo) {
        return String.format(Locale.ROOT, "%.1f", sismo.profundidad());
    }
}
