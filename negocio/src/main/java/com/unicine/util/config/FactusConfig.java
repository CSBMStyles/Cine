package com.unicine.util.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion externa de la integracion con Factus.
 *
 * <p>Las credenciales y URLs se leen de variables de entorno o del archivo
 * de secretos externo; nunca tienen valores productivos por defecto.</p>
 */
@Configuration
@ConfigurationProperties(prefix = "factus")
public class FactusConfig {

    // SECTION: Atributos

    private String baseUrl = "";

    private String tokenPath = "/oauth/token";

    private String clientId = "";

    private String clientSecret = "";

    private String username = "";

    private String password = "";

    private Duration connectTimeout = Duration.ofSeconds(2);

    private Duration readTimeout = Duration.ofSeconds(5);

    private Duration expiryMargin = Duration.ofSeconds(60);

    private Integer numberingRangeId;

    // !SECTION
    // SECTION: Acceso

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getTokenPath() {
        return tokenPath;
    }

    public void setTokenPath(String tokenPath) {
        this.tokenPath = tokenPath;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }

    public Duration getExpiryMargin() {
        return expiryMargin;
    }

    public void setExpiryMargin(Duration expiryMargin) {
        this.expiryMargin = expiryMargin;
    }

    public Integer getNumberingRangeId() {
        return numberingRangeId;
    }

    public void setNumberingRangeId(Integer numberingRangeId) {
        this.numberingRangeId = numberingRangeId;
    }

    // !SECTION
}
