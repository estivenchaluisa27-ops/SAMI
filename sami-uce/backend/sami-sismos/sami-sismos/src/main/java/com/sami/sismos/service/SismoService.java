package com.sami.sismos.service;

import com.sami.sismos.client.UsgsClient;
import com.sami.sismos.model.Sismo;
import com.sami.sismos.repository.SismoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Cada cierto tiempo pide los sismos a USGS y los guarda en PostgreSQL.
 * - Los sismos nuevos se agregan.
 * - Si USGS corrigió un dato (por ejemplo la magnitud), se actualiza.
 * - Si USGS falla, no se borra nada: se siguen mostrando los datos guardados.
 */
@Service
public class SismoService {

    private static final Logger log = LoggerFactory.getLogger(SismoService.class);
    private static final Duration VENTANA = Duration.ofDays(7);

    private final UsgsClient usgs;
    private final SismoRepository repo;

    private volatile Instant ultimaActualizacion = null;
    private volatile String ultimoError = null;

    public SismoService(UsgsClient usgs, SismoRepository repo) {
        this.usgs = usgs;
        this.repo = repo;
    }

    @Scheduled(fixedDelayString = "${sami.usgs.refresco-ms:60000}")
    public void actualizar() {
        try {
            List<Sismo> recibidos = usgs.obtenerSemana();

            // Lo que ya tenemos guardado de los últimos 8 días, para no duplicar
            Instant desde = Instant.now().minus(VENTANA).minus(Duration.ofDays(1));
            Map<String, Sismo> existentes = new HashMap<>();
            for (Sismo s : repo.findByTiempoAfterOrderByTiempoDesc(desde)) {
                existentes.put(s.getIdUsgs(), s);
            }

            List<Sismo> paraGuardar = new ArrayList<>();
            int nuevos = 0, corregidos = 0;
            for (Sismo r : recibidos) {
                Sismo actual = existentes.get(r.getIdUsgs());
                if (actual == null) {
                    paraGuardar.add(r);
                    nuevos++;
                } else if (copiarSiCambio(r, actual)) {
                    paraGuardar.add(actual);
                    corregidos++;
                }
            }

            if (!paraGuardar.isEmpty()) {
                repo.saveAll(paraGuardar);
            }
            ultimaActualizacion = Instant.now();
            ultimoError = null;
            log.info("USGS: {} recibidos, {} nuevos, {} corregidos", recibidos.size(), nuevos, corregidos);
        } catch (Exception e) {
            ultimoError = e.getMessage();
            log.warn("No se pudo actualizar desde USGS (se mantienen los datos guardados): {}", e.getMessage());
        }
    }

    /** Copia los datos nuevos sobre el sismo guardado. Devuelve true si algo cambió. */
    private boolean copiarSiCambio(Sismo nuevo, Sismo guardado) {
        boolean cambio = false;
        if (!Objects.equals(nuevo.getMagnitud(), guardado.getMagnitud())) { guardado.setMagnitud(nuevo.getMagnitud()); cambio = true; }
        if (!Objects.equals(nuevo.getLugar(), guardado.getLugar())) { guardado.setLugar(nuevo.getLugar()); cambio = true; }
        if (!Objects.equals(nuevo.getLatitud(), guardado.getLatitud())) { guardado.setLatitud(nuevo.getLatitud()); cambio = true; }
        if (!Objects.equals(nuevo.getLongitud(), guardado.getLongitud())) { guardado.setLongitud(nuevo.getLongitud()); cambio = true; }
        if (!Objects.equals(nuevo.getProfundidad(), guardado.getProfundidad())) { guardado.setProfundidad(nuevo.getProfundidad()); cambio = true; }
        if (!Objects.equals(nuevo.getTiempo(), guardado.getTiempo())) { guardado.setTiempo(nuevo.getTiempo()); cambio = true; }
        return cambio;
    }

    /** Sismos de la última semana, con filtros opcionales por color y por magnitud mínima. */
    public List<Sismo> listar(String clase, Double magMin) {
        Instant ahora = Instant.now();
        return repo.findByTiempoAfterOrderByTiempoDesc(ahora.minus(VENTANA)).stream()
                .filter(s -> clase == null || s.clase(ahora).equals(clase))
                .filter(s -> magMin == null || (s.getMagnitud() != null && s.getMagnitud() >= magMin))
                .toList();
    }

    public Optional<Sismo> buscar(String idUsgs) {
        return repo.findByIdUsgs(idUsgs);
    }

    /** Cuántos sismos hay guardados en total (todo el historial). */
    public long totalGuardados() {
        return repo.count();
    }

    public Instant ultimaActualizacion() {
        return ultimaActualizacion;
    }

    public String ultimoError() {
        return ultimoError;
    }
}
