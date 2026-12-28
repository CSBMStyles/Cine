package com.unicine.service.factus;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.unicine.exception.ExternalServiceException;
import com.unicine.util.config.FactusConfig;
import com.unicine.util.validation.catalog.domain.FactusErrorCatalog;

import lombok.extern.slf4j.Slf4j;

/**
 * Cliente OAuth2 de Factus con cache en memoria y renovacion single-flight.
 *
 * <p>El token se renueva con margen antes de su expiracion. Si el refresh
 * token es rechazado, se hace un unico intento con grant password.</p>
 */
@Slf4j
@Service
public class FactusAuthServicioImp implements FactusAuthServicio {

    private final FactusConfig config;
    private final Clock reloj;
    private final RestClient restClient;
    private final Object candado = new Object();
    private volatile TokenEnCache cache;

    @Autowired
    public FactusAuthServicioImp(FactusConfig config) {
        this(config, Clock.systemUTC());
    }

    public FactusAuthServicioImp(FactusConfig config, Clock reloj) {
        this.config = config;
        this.reloj = reloj;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(config.getConnectTimeout());
        requestFactory.setReadTimeout(config.getReadTimeout());
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    // SECTION: Metodos de soporte

    @Override
    public String obtenerAccessToken() {
        validarConfiguracion();

        TokenEnCache actual = cache;
        if (esVigente(actual)) {
            return actual.accessToken();
        }

        synchronized (candado) {
            actual = cache;
            if (esVigente(actual)) {
                return actual.accessToken();
            }

            RespuestaToken respuesta = renovarToken(actual);
            Duration margen = config.getExpiryMargin() == null
                    ? Duration.ZERO
                    : config.getExpiryMargin();
            long ttlSegundos = respuesta.expiresIn();
            long margenSegundos = Math.max(0, Math.min(margen.toSeconds(), Math.max(0, ttlSegundos - 1)));
            Instant expiraEn = reloj.instant().plusSeconds(ttlSegundos - margenSegundos);
            String refreshToken = (respuesta.refreshToken() == null || respuesta.refreshToken().isBlank())
                    ? (actual == null ? null : actual.refreshToken())
                    : respuesta.refreshToken();

            TokenEnCache nuevo = new TokenEnCache(respuesta.accessToken(), refreshToken, expiraEn);
            cache = nuevo;
            return nuevo.accessToken();
        }
    }

    private boolean esVigente(TokenEnCache token) {
        return token != null && reloj.instant().isBefore(token.expiraEn());
    }

    private void validarConfiguracion() {
        validarCampo(config.getBaseUrl(), "factus.base-url");
        validarCampo(config.getTokenPath(), "factus.token-path");
        validarCampo(config.getClientId(), "factus.client-id");
        validarCampo(config.getClientSecret(), "factus.client-secret");
        validarCampo(config.getUsername(), "factus.username");
        validarCampo(config.getPassword(), "factus.password");
    }

    private void validarCampo(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ExternalServiceException(FactusErrorCatalog.DOMAIN_FACTUS_CONFIG_ERROR, campo);
        }
    }

    private RespuestaToken renovarToken(TokenEnCache anterior) {
        if (anterior != null && anterior.refreshToken() != null && !anterior.refreshToken().isBlank()) {
            try {
                return solicitarTokenRefresh(anterior.refreshToken());
            } catch (ExternalServiceException e) {
                if (!FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_AUTH_ERROR.getCode().equals(e.getErrorCode())) {
                    throw e;
                }
                log.warn("Factus rechazo el refresh token; reintentando con credenciales");
            }
        }
        return solicitarTokenPassword();
    }

    private RespuestaToken solicitarTokenPassword() {
        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("grant_type", "password");
        parametros.put("client_id", config.getClientId());
        parametros.put("client_secret", config.getClientSecret());
        parametros.put("username", config.getUsername());
        parametros.put("password", config.getPassword());
        return solicitarToken(parametros);
    }

    private RespuestaToken solicitarTokenRefresh(String refreshToken) {
        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("grant_type", "refresh_token");
        parametros.put("client_id", config.getClientId());
        parametros.put("client_secret", config.getClientSecret());
        parametros.put("refresh_token", refreshToken);
        return solicitarToken(parametros);
    }

    private RespuestaToken solicitarToken(Map<String, String> parametros) {
        URI uri = construirUriToken();
        String cuerpo = parametros.entrySet().stream()
                .map(entrada -> codificar(entrada.getKey()) + "=" + codificar(entrada.getValue()))
                .collect(Collectors.joining("&"));

        try {
            String respuesta = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(String.class);

            return parsearRespuesta(respuesta);
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            log.warn("Factus /oauth/token respondio HTTP {}", status);
            if (status == 400 || status == 401 || status == 403) {
                throw new ExternalServiceException(
                        FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_AUTH_ERROR, "HTTP " + status);
            }
            throw new ExternalServiceException(
                    FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR, "HTTP " + status);
        } catch (RestClientException e) {
            if (esTimeout(e)) {
                long timeoutMs = config.getReadTimeout().toMillis();
                log.warn("Timeout al autenticar con Factus ({} ms)", timeoutMs);
                throw new ExternalServiceException(
                        FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_TIMEOUT_ERROR, e, timeoutMs + "ms");
            }
            String causa = causaMasEspecifica(e);
            log.warn("Error de conexion con Factus: {}", causa);
            throw new ExternalServiceException(
                    FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_CONNECTION_ERROR, e, causa);
        }
    }

    private URI construirUriToken() {
        String base = config.getBaseUrl().trim().replaceAll("/+$", "");
        String path = config.getTokenPath().trim();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return URI.create(base + path);
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor == null ? "" : valor, StandardCharsets.UTF_8);
    }

    private RespuestaToken parsearRespuesta(String cuerpo) {
        if (cuerpo == null || cuerpo.isBlank()) {
            throw new ExternalServiceException(
                    FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR, "cuerpo vacio");
        }
        try {
            JsonObject json = JsonParser.parseString(cuerpo).getAsJsonObject();
            String accessToken = texto(json, "access_token");
            String refreshToken = texto(json, "refresh_token");
            long expiresIn = numero(json, "expires_in");
            if (accessToken == null || accessToken.isBlank() || expiresIn <= 0) {
                throw new ExternalServiceException(
                        FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR,
                        "falta access_token o expires_in");
            }
            return new RespuestaToken(accessToken, refreshToken, expiresIn);
        } catch (ExternalServiceException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ExternalServiceException(
                    FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR, "JSON invalido");
        }
    }

    private String texto(JsonObject json, String campo) {
        JsonElement valor = json.get(campo);
        return valor == null || valor.isJsonNull() ? null : valor.getAsString();
    }

    private long numero(JsonObject json, String campo) {
        JsonElement valor = json.get(campo);
        return valor == null || valor.isJsonNull() ? 0L : valor.getAsLong();
    }

    private boolean esTimeout(Throwable error) {
        Throwable actual = error;
        while (actual != null) {
            if (actual instanceof SocketTimeoutException || actual instanceof HttpTimeoutException) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private String causaMasEspecifica(Throwable error) {
        Throwable actual = error;
        while (actual.getCause() != null && actual.getCause() != actual) {
            actual = actual.getCause();
        }
        return actual.getClass().getSimpleName();
    }

    private record TokenEnCache(String accessToken, String refreshToken, Instant expiraEn) {
    }

    private record RespuestaToken(String accessToken, String refreshToken, long expiresIn) {
    }

    // !SECTION
}
