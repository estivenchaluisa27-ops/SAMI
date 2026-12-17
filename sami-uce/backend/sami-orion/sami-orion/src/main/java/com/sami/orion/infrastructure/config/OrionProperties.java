package com.sami.orion.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuracion de ORION. La clave SOLO se lee de SAMI_ORION_API_KEY
 * (o de sami.orion.api-key) y nunca se escribe en logs ni en respuestas.
 */
@ConfigurationProperties(prefix = "sami.orion")
public class OrionProperties {

    private String apiKey = "";
    private String baseUrl = "https://api.groq.com/openai/v1";
    private String modelo = "openai/gpt-oss-120b";
    private String sismosUrl = "http://127.0.0.1:8081";
    private String corsOrigenes = "http://127.0.0.1:5500,http://localhost:5500";
    private final Timeout timeout = new Timeout();

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getSismosUrl() {
        return sismosUrl;
    }

    public void setSismosUrl(String sismosUrl) {
        this.sismosUrl = sismosUrl;
    }

    public String getCorsOrigenes() {
        return corsOrigenes;
    }

    public void setCorsOrigenes(String corsOrigenes) {
        this.corsOrigenes = corsOrigenes;
    }

    public Timeout getTimeout() {
        return timeout;
    }

    public static class Timeout {

        private Duration conexion = Duration.ofSeconds(5);
        private Duration lectura = Duration.ofSeconds(20);

        public Duration getConexion() {
            return conexion;
        }

        public void setConexion(Duration conexion) {
            this.conexion = conexion;
        }

        public Duration getLectura() {
            return lectura;
        }

        public void setLectura(Duration lectura) {
            this.lectura = lectura;
        }
    }
}
