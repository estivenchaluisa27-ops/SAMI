package com.sami.orion.infrastructure.outbound.sismos;

import com.sami.orion.domain.exception.SismosNoDisponiblesException;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.ConsultaSismos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SismosRestAdapterTest {

    private MockRestServiceServer servidor;
    private SismosRestAdapter adaptador;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://127.0.0.1:8081");
        servidor = MockRestServiceServer.bindTo(builder).build();
        adaptador = new SismosRestAdapter(builder.build());
    }

    @Test
    void enviaAmbitoYLimiteYNormalizaLaRespuesta() {
        servidor.expect(requestTo("http://127.0.0.1:8081/api/sismos?ambito=ecuador&limite=3"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "fuente": "USGS",
                          "aviso": "Dato preliminar",
                          "actualizado": "2026-12-15T18:00:00Z",
                          "total": 2,
                          "conteo": {"rojo": 1, "naranja": 0, "verde": 1},
                          "sismos": [
                            {"id":"us-1","mag":6.2,"lugar":"Muisne, Ecuador",
                             "tiempo":1765810800000,"profundidad":12.5},
                            {"id":"us-2","mag":3.4,"lugar":"Quito, Ecuador",
                             "tiempo":1765807200000,"profundidad":8.0}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        ConsultaSismos consulta = adaptador.consultar(AmbitoConsulta.ECUADOR, 3);

        assertEquals(2, consulta.sismos().size());
        assertEquals("Muisne, Ecuador", consulta.sismos().get(0).lugar());
        assertEquals(6.2, consulta.sismos().get(0).magnitud());
        assertEquals(1, consulta.conteoDe("rojo"));
        assertEquals(2, consulta.total());
        assertEquals("2026-12-15T18:00:00Z", consulta.actualizado());
        servidor.verify();
    }

    @Test
    void sinLimiteNoEnviaElParametro() {
        servidor.expect(requestTo("http://127.0.0.1:8081/api/sismos?ambito=ecuador"))
                .andExpect(queryParam("ambito", "ecuador"))
                .andRespond(withSuccess("""
                        {"conteo":{"rojo":0,"naranja":0,"verde":0},"sismos":[]}
                        """, MediaType.APPLICATION_JSON));

        ConsultaSismos consulta = adaptador.consultar(null, 0);

        assertEquals(0, consulta.total());
        servidor.verify();
    }

    @Test
    void unErrorDelServicioSeTraduceEnExcepcionDeDominio() {
        servidor.expect(requestTo("http://127.0.0.1:8081/api/sismos?ambito=ecuador"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(SismosNoDisponiblesException.class,
                () -> adaptador.consultar(AmbitoConsulta.ECUADOR, 0));
    }

    @Test
    void unaRespuestaSinArregloDeSismosTambienFalla() {
        servidor.expect(requestTo("http://127.0.0.1:8081/api/sismos?ambito=ecuador"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThrows(SismosNoDisponiblesException.class,
                () -> adaptador.consultar(AmbitoConsulta.ECUADOR, 0));
    }
}
