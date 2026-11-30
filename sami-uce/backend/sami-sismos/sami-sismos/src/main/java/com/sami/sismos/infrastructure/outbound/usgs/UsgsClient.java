package com.sami.sismos.infrastructure.outbound.usgs;

import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.port.FuenteSismosPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de salida hacia USGS. Implementa el puerto FuenteSismosPort:
 * si manana se agrega EMSC o IGEPN, se crea otro adaptador con el mismo contrato.
 */
@Component
public class UsgsClient implements FuenteSismosPort {

    private final RestClient rest;
    private final String url;

    public UsgsClient(@Value("${sami.usgs.url}") String url) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofSeconds(15));
        this.rest = RestClient.builder().requestFactory(fabrica).build();
        this.url = url;
    }

    /** Descarga los sismos de la ultima semana y los convierte al modelo de dominio. */
    @Override
    public List<Sismo> obtenerSemana() {
        UsgsRespuesta respuesta = rest.get().uri(url).retrieve().body(UsgsRespuesta.class);

        List<Sismo> lista = new ArrayList<>();
        if (respuesta == null || respuesta.features() == null) {
            return lista;
        }

        for (UsgsRespuesta.Feature f : respuesta.features()) {
            if (f == null || f.id() == null || f.properties() == null || f.geometry() == null) continue;

            UsgsRespuesta.Propiedades p = f.properties();
            List<Double> c = f.geometry().coordinates();

            // Se descartan los sismos sin magnitud, sin hora o sin coordenadas
            if (p.mag() == null || p.time() == null) continue;
            if (c == null || c.size() < 2 || c.get(0) == null || c.get(1) == null) continue;

            Sismo s = new Sismo();
            s.setIdUsgs(f.id());
            s.setMagnitud(p.mag());
            s.setLugar(p.place() == null ? "Ubicacion no disponible" : p.place());
            s.setLongitud(c.get(0));
            s.setLatitud(c.get(1));
            s.setProfundidad(c.size() > 2 && c.get(2) != null ? c.get(2) : 0.0);
            s.setTiempo(Instant.ofEpochMilli(p.time()));
            lista.add(s);
        }
        return lista;
    }
}
