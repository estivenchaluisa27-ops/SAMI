package com.sami.sismos.domain.model;

import com.sami.sismos.domain.event.EventoDominio;
import com.sami.sismos.domain.event.SismoCorregido;
import com.sami.sismos.domain.event.SismoRegistrado;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Agregado raiz del contexto Monitoreo Sismico.
 *
 * <p>Protege sus invariantes: identidad, magnitud, coordenada, profundidad y
 * hora son obligatorias y validas. La clase visual y la antiguedad se derivan
 * de la magnitud y del tiempo; no se guardan. El agregado registra sus eventos
 * de dominio y la capa de aplicacion los publica despues de persistir.</p>
 *
 * <p>No depende de Spring, JPA ni de la base de datos.</p>
 */
public final class Sismo {

    private final SismoId id;
    private final Magnitud magnitud;
    private final Lugar lugar;
    private final Coordenada coordenada;
    private final Profundidad profundidad;
    private final Instant tiempo;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private Sismo(SismoId id,
                  Magnitud magnitud,
                  Lugar lugar,
                  Coordenada coordenada,
                  Profundidad profundidad,
                  Instant tiempo) {
        this.id = Objects.requireNonNull(id, "El id del sismo es obligatorio");
        this.magnitud = Objects.requireNonNull(magnitud, "La magnitud es obligatoria");
        this.lugar = Objects.requireNonNull(lugar, "El lugar es obligatorio");
        this.coordenada = Objects.requireNonNull(coordenada, "La coordenada es obligatoria");
        this.profundidad = Objects.requireNonNull(profundidad, "La profundidad es obligatoria");
        if (tiempo == null) {
            throw new IllegalArgumentException("La hora del sismo es obligatoria");
        }
        this.tiempo = tiempo;
    }

    /**
     * Fabrica de un sismo nuevo. Registra el evento SismoRegistrado.
     */
    public static Sismo registrar(SismoId id,
                                  Magnitud magnitud,
                                  Lugar lugar,
                                  Coordenada coordenada,
                                  Profundidad profundidad,
                                  Instant tiempo) {
        Sismo sismo = new Sismo(id, magnitud, lugar, coordenada, profundidad, tiempo);
        sismo.eventos.add(new SismoRegistrado(id, magnitud, tiempo, Instant.now()));
        return sismo;
    }

    /**
     * Reconstruye un sismo ya persistido. No genera eventos: la rehidratacion
     * no es un cambio de negocio.
     */
    public static Sismo rehidratar(SismoId id,
                                   Magnitud magnitud,
                                   Lugar lugar,
                                   Coordenada coordenada,
                                   Profundidad profundidad,
                                   Instant tiempo) {
        return new Sismo(id, magnitud, lugar, coordenada, profundidad, tiempo);
    }

    /**
     * Aplica una correccion de la fuente. Devuelve un sismo nuevo con el mismo
     * id y el evento SismoCorregido, o vacio si no hubo cambios.
     */
    public Optional<Sismo> actualizarCon(Magnitud nuevaMagnitud,
                                         Lugar nuevoLugar,
                                         Coordenada nuevaCoordenada,
                                         Profundidad nuevaProfundidad,
                                         Instant nuevoTiempo) {
        boolean cambio = !magnitud.equals(nuevaMagnitud)
                || !lugar.equals(nuevoLugar)
                || !coordenada.equals(nuevaCoordenada)
                || !profundidad.equals(nuevaProfundidad)
                || !tiempo.equals(nuevoTiempo);
        if (!cambio) {
            return Optional.empty();
        }

        Sismo actualizado = new Sismo(id, nuevaMagnitud, nuevoLugar,
                nuevaCoordenada, nuevaProfundidad, nuevoTiempo);
        actualizado.eventos.add(new SismoCorregido(id, nuevaMagnitud, nuevoTiempo, Instant.now()));
        return Optional.of(actualizado);
    }

    /** Clase visual derivada de la magnitud (RN-08). */
    public ClaseSismo clase() {
        return ClaseSismo.de(magnitud);
    }

    /** Antiguedad para la opacidad del mapa (RN-21). */
    public AntiguedadSismo antiguedad(Instant ahora) {
        return AntiguedadSismo.de(tiempo, ahora);
    }

    /** Copia inmutable de los eventos pendientes de publicar. */
    public List<EventoDominio> eventosDominio() {
        return List.copyOf(eventos);
    }

    /** La aplicacion limpia los eventos una vez publicados. */
    public void limpiarEventos() {
        eventos.clear();
    }

    public SismoId getId() {
        return id;
    }

    public Magnitud getMagnitud() {
        return magnitud;
    }

    public Lugar getLugar() {
        return lugar;
    }

    public Coordenada getCoordenada() {
        return coordenada;
    }

    public Profundidad getProfundidad() {
        return profundidad;
    }

    public Instant getTiempo() {
        return tiempo;
    }
}
