package com.sami.sismos.client;

import com.sami.sismos.model.Sismo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Adaptador de la fuente USGS. Si mañana se agrega EMSC o IGEPN, se crea otro adaptador igual. */
@Component
public class UsgsClient {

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

    /** Descarga los sismos de la última semana y los convierte a nuestro modelo. */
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
            s.setLugar(p.place() == null ? "Ubicación no disponible" : p.place());
            s.setLongitud(c.get(0));
            s.setLatitud(c.get(1));
            s.setProfundidad(c.size() > 2 && c.get(2) != null ? c.get(2) : 0.0);
            s.setTiempo(Instant.ofEpochMilli(p.time()));
            lista.add(s);
        }
        return lista;
    }
}
