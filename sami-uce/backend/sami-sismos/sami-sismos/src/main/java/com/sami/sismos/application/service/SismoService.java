package com.sami.sismos.application.service;

import com.sami.sismos.domain.event.EventoDominio;
import com.sami.sismos.domain.model.AmbitoGeografico;
import com.sami.sismos.domain.model.ClaseSismo;
import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.model.SismoId;
import com.sami.sismos.domain.port.FuenteSismosPort;
import com.sami.sismos.domain.port.PublicadorEventosPort;
import com.sami.sismos.domain.port.SismoRepositoryPort;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Casos de uso del contexto Monitoreo Sismico.
 *
 * <p>Orquesta el agregado Sismo y sus puertos; las reglas de negocio viven en
 * el dominio. No depende de Spring ni de JPA.</p>
 */
public class SismoService {

    private static final Logger log = Logger.getLogger(SismoService.class.getName());
    private static final Duration VENTANA = Duration.ofDays(7);

    private final FuenteSismosPort fuente;
    private final SismoRepositoryPort repositorio;
    private final PublicadorEventosPort publicador;

    private volatile Instant ultimaActualizacion;
    private volatile String ultimoError;

    public SismoService(FuenteSismosPort fuente,
                        SismoRepositoryPort repositorio,
                        PublicadorEventosPort publicador) {
        this.fuente = fuente;
        this.repositorio = repositorio;
        this.publicador = publicador;
    }

    /**
     * Pide los sismos a la fuente, agrega los nuevos y corrige los que cambiaron.
     * Si la fuente falla no se borra nada: se mantienen los datos guardados.
     * Los eventos se publican solo despues de persistir los cambios.
     */
    public synchronized void actualizar() {
        try {
            List<Sismo> recibidos = fuente.obtenerSemana();

            Instant desde = Instant.now().minus(VENTANA).minus(Duration.ofDays(1));
            Map<SismoId, Sismo> existentes = new HashMap<>();
            for (Sismo s : repositorio.buscarDesde(desde)) {
                existentes.put(s.getId(), s);
            }

            List<Sismo> paraGuardar = new ArrayList<>();
            List<EventoDominio> eventos = new ArrayList<>();
            int nuevos = 0;
            int corregidos = 0;

            for (Sismo recibido : recibidos) {
                Sismo actual = existentes.get(recibido.getId());
                if (actual == null) {
                    paraGuardar.add(recibido);
                    eventos.addAll(recibido.eventosDominio());
                    nuevos++;
                } else {
                    Optional<Sismo> actualizado = actual.actualizarCon(
                            recibido.getMagnitud(),
                            recibido.getLugar(),
                            recibido.getCoordenada(),
                            recibido.getProfundidad(),
                            recibido.getTiempo());
                    if (actualizado.isPresent()) {
                        paraGuardar.add(actualizado.get());
                        eventos.addAll(actualizado.get().eventosDominio());
                        corregidos++;
                    }
                }
            }

            if (!paraGuardar.isEmpty()) {
                repositorio.guardarTodos(paraGuardar);
            }
            if (!eventos.isEmpty()) {
                publicador.publicar(eventos);
                paraGuardar.forEach(Sismo::limpiarEventos);
            }

            ultimaActualizacion = Instant.now();
            ultimoError = null;
            log.info("USGS: " + recibidos.size() + " recibidos, " + nuevos
                    + " nuevos, " + corregidos + " corregidos");
        } catch (Exception e) {
            ultimoError = e.getMessage();
            log.warning("No se pudo actualizar desde USGS (se mantienen los datos guardados): "
                    + e.getMessage());
        }
    }

    /** Sismos de la ultima semana, con filtros opcionales por clase y magnitud minima. */
    public List<Sismo> listar(String clase, Double magMin) {
        return listar(clase, magMin, AmbitoGeografico.POR_DEFECTO, null);
    }

    /**
     * Sismos de la ultima semana dentro de un ambito geografico, con un limite
     * opcional de resultados ya filtrados. El orden es el del repositorio
     * (mas reciente primero).
     */
    public List<Sismo> listar(String clase, Double magMin,
                              AmbitoGeografico ambito, Integer limite) {
        Instant ahora = Instant.now();
        ClaseSismo filtro = clase == null ? null : ClaseSismo.desdeEtiqueta(clase);
        AmbitoGeografico ambitoFiltro = ambito == null ? AmbitoGeografico.POR_DEFECTO : ambito;

        Stream<Sismo> sismos = repositorio.buscarDesde(ahora.minus(VENTANA)).stream()
                .filter(s -> filtro == null || s.clase() == filtro)
                .filter(s -> magMin == null || s.getMagnitud().alMenos(magMin))
                .filter(ambitoFiltro::contiene);

        if (limite != null) {
            sismos = sismos.limit(limite);
        }
        return sismos.toList();
    }

    public Optional<Sismo> buscar(String idUsgs) {
        try {
            return repositorio.buscarPorId(new SismoId(idUsgs));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Cuantos sismos hay guardados en total (todo el historial). */
    public long totalGuardados() {
        return repositorio.contar();
    }

    public Instant ultimaActualizacion() {
        return ultimaActualizacion;
    }

    public String ultimoError() {
        return ultimoError;
    }
}
