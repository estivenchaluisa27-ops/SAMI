package com.sami.sismos.application.service;

import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.port.FuenteSismosPort;
import com.sami.sismos.domain.port.SismoRepositoryPort;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Casos de uso del contexto Monitoreo Sismico.
 * No depende de Spring ni de JPA: solo del dominio y de sus puertos.
 */
public class SismoService {

    private static final Logger log = Logger.getLogger(SismoService.class.getName());
    private static final Duration VENTANA = Duration.ofDays(7);

    private final FuenteSismosPort fuente;
    private final SismoRepositoryPort repositorio;

    private volatile Instant ultimaActualizacion;
    private volatile String ultimoError;

    public SismoService(FuenteSismosPort fuente, SismoRepositoryPort repositorio) {
        this.fuente = fuente;
        this.repositorio = repositorio;
    }

    /**
     * Pide los sismos a la fuente, agrega los nuevos y corrige los que cambiaron.
     * Si la fuente falla no se borra nada: se mantienen los datos guardados.
     */
    public synchronized void actualizar() {
        try {
            List<Sismo> recibidos = fuente.obtenerSemana();

            Instant desde = Instant.now().minus(VENTANA).minus(Duration.ofDays(1));
            Map<String, Sismo> existentes = new HashMap<>();
            for (Sismo s : repositorio.buscarDesde(desde)) {
                existentes.put(s.getIdUsgs(), s);
            }

            List<Sismo> paraGuardar = new ArrayList<>();
            int nuevos = 0;
            int corregidos = 0;
            for (Sismo recibido : recibidos) {
                Sismo actual = existentes.get(recibido.getIdUsgs());
                if (actual == null) {
                    paraGuardar.add(recibido);
                    nuevos++;
                } else if (copiarSiCambio(recibido, actual)) {
                    paraGuardar.add(actual);
                    corregidos++;
                }
            }

            if (!paraGuardar.isEmpty()) {
                repositorio.guardarTodos(paraGuardar);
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

    /** Copia los datos nuevos sobre el sismo guardado. Devuelve true si algo cambio. */
    private boolean copiarSiCambio(Sismo nuevo, Sismo guardado) {
        boolean cambio = false;
        if (!Objects.equals(nuevo.getMagnitud(), guardado.getMagnitud())) {
            guardado.setMagnitud(nuevo.getMagnitud());
            cambio = true;
        }
        if (!Objects.equals(nuevo.getLugar(), guardado.getLugar())) {
            guardado.setLugar(nuevo.getLugar());
            cambio = true;
        }
        if (!Objects.equals(nuevo.getLatitud(), guardado.getLatitud())) {
            guardado.setLatitud(nuevo.getLatitud());
            cambio = true;
        }
        if (!Objects.equals(nuevo.getLongitud(), guardado.getLongitud())) {
            guardado.setLongitud(nuevo.getLongitud());
            cambio = true;
        }
        if (!Objects.equals(nuevo.getProfundidad(), guardado.getProfundidad())) {
            guardado.setProfundidad(nuevo.getProfundidad());
            cambio = true;
        }
        if (!Objects.equals(nuevo.getTiempo(), guardado.getTiempo())) {
            guardado.setTiempo(nuevo.getTiempo());
            cambio = true;
        }
        return cambio;
    }

    /** Sismos de la ultima semana, con filtros opcionales por clase y magnitud minima. */
    public List<Sismo> listar(String clase, Double magMin) {
        Instant ahora = Instant.now();
        return repositorio.buscarDesde(ahora.minus(VENTANA)).stream()
                .filter(s -> clase == null || s.clase(ahora).equals(clase))
                .filter(s -> magMin == null || (s.getMagnitud() != null && s.getMagnitud() >= magMin))
                .toList();
    }

    public Optional<Sismo> buscar(String idUsgs) {
        return repositorio.buscarPorIdUsgs(idUsgs);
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
