package com.sami.alertas.application.service;

import com.sami.alertas.domain.exception.UmbralInvalidoException;
import com.sami.alertas.domain.model.ConfigAlerta;
import com.sami.alertas.domain.model.ConfigAlertaId;
import com.sami.alertas.domain.port.ConfigAlertaRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion de configuraciones de alerta con un
 * repositorio en memoria.
 */
class ConfigAlertaServiceTest {

    private RepositorioFalso repositorio;
    private ConfigAlertaService servicio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioFalso();
        servicio = new ConfigAlertaService(repositorio);
    }

    @Test
    void crearGuardaLaConfiguracionEnElRepositorio() {
        ConfigAlerta configuracion = servicio.crear(4.5, "Costa", true);

        assertEquals(1, repositorio.datos.size());
        assertEquals(4.5, repositorio.datos.values().iterator().next().getUmbralMagnitud());
        assertTrue(configuracion.isActivo());
    }

    @Test
    void unUmbralInvalidoNoSeGuarda() {
        assertThrows(UmbralInvalidoException.class,
                () -> servicio.crear(11.0, "Costa", true));
        assertTrue(repositorio.datos.isEmpty());
    }

    @Test
    void listarTodasYContarReflejanLasConfiguraciones() {
        servicio.crear(4.5, "Costa", true);
        servicio.crear(6.0, "Sierra", false);

        assertEquals(2, servicio.listarTodas().size());
        assertEquals(2, servicio.total());
    }

    @Test
    void buscarInexistenteDevuelveVacioYLosIdsInvalidosTambien() {
        assertTrue(servicio.buscar("no-existe").isEmpty());
        assertTrue(servicio.buscar(" ").isEmpty());
    }

    private static class RepositorioFalso implements ConfigAlertaRepositoryPort {
        private final Map<String, ConfigAlerta> datos = new LinkedHashMap<>();

        @Override
        public Optional<ConfigAlerta> buscarPorId(ConfigAlertaId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public ConfigAlerta guardar(ConfigAlerta configuracion) {
            datos.put(configuracion.getId().valor(), configuracion);
            return configuracion;
        }

        @Override
        public List<ConfigAlerta> listarTodas() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public long contar() {
            return datos.size();
        }
    }
}
