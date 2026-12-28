package com.unicine.test.service.factus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.unicine.exception.ExternalServiceException;
import com.unicine.service.factus.FactusAuthServicioImp;
import com.unicine.util.config.FactusConfig;
import com.unicine.util.validation.catalog.domain.FactusErrorCatalog;

/**
 * Pruebas del cliente OAuth2 Factus con servidor HTTP local simulado.
 */
class FactusAuthServicioImpTest {

    private static final String TOKEN_OK = """
            {"token_type":"Bearer","expires_in":3600,"access_token":"token-1","refresh_token":"refresh-1"}
            """;

    private HttpServer server;
    private ExecutorService serverExecutor;

    @AfterEach
    void detenerServidor() {
        if (server != null) {
            server.stop(0);
        }
        if (serverExecutor != null) {
            serverExecutor.shutdownNow();
        }
    }

    private int iniciarServidor(HttpHandler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serverExecutor = Executors.newCachedThreadPool();
        server.setExecutor(serverExecutor);
        server.createContext("/oauth/token", handler);
        server.start();
        return server.getAddress().getPort();
    }

    private FactusConfig configBase(int puerto) {
        FactusConfig config = new FactusConfig();
        config.setBaseUrl("http://127.0.0.1:" + puerto);
        config.setTokenPath("/oauth/token");
        config.setClientId("client-id-test");
        config.setClientSecret("client-secret-test");
        config.setUsername("user@test.com");
        config.setPassword("password-test");
        config.setConnectTimeout(Duration.ofSeconds(2));
        config.setReadTimeout(Duration.ofSeconds(2));
        config.setExpiryMargin(Duration.ofSeconds(60));
        return config;
    }

    private void responder(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String leerCuerpo(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    @Test
    void reutilizaTokenDuranteTtl() throws Exception {
        List<String> cuerpos = new CopyOnWriteArrayList<>();
        AtomicInteger llamadas = new AtomicInteger();
        int puerto = iniciarServidor(exchange -> {
            cuerpos.add(leerCuerpo(exchange));
            llamadas.incrementAndGet();
            responder(exchange, 200, TOKEN_OK);
        });

        RelojMutable reloj = new RelojMutable(Instant.parse("2026-12-28T00:00:00Z"));
        FactusAuthServicioImp servicio = new FactusAuthServicioImp(configBase(puerto), reloj);

        assertEquals("token-1", servicio.obtenerAccessToken());
        assertEquals("token-1", servicio.obtenerAccessToken());

        assertEquals(1, llamadas.get());
        assertTrue(cuerpos.get(0).contains("grant_type=password"));
    }

    @Test
    void tokenExpiradoSeRenuevaUnaSolaVezConcurrente() throws Exception {
        List<String> cuerpos = new CopyOnWriteArrayList<>();
        AtomicInteger llamadas = new AtomicInteger();
        int puerto = iniciarServidor(exchange -> {
            cuerpos.add(leerCuerpo(exchange));
            int llamada = llamadas.incrementAndGet();
            if (llamada > 1) {
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            String body = llamada == 1
                    ? TOKEN_OK
                    : "{\"token_type\":\"Bearer\",\"expires_in\":3600,\"access_token\":\"token-2\",\"refresh_token\":\"refresh-2\"}";
            responder(exchange, 200, body);
        });

        RelojMutable reloj = new RelojMutable(Instant.parse("2026-12-28T00:00:00Z"));
        FactusAuthServicioImp servicio = new FactusAuthServicioImp(configBase(puerto), reloj);
        assertEquals("token-1", servicio.obtenerAccessToken());

        reloj.avanzar(Duration.ofHours(2));
        int hilos = 8;
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService clientes = Executors.newFixedThreadPool(hilos);
        try {
            List<Future<String>> resultados = new ArrayList<>();
            for (int i = 0; i < hilos; i++) {
                resultados.add(clientes.submit(() -> {
                    salida.await();
                    return servicio.obtenerAccessToken();
                }));
            }
            salida.countDown();
            for (Future<String> resultado : resultados) {
                assertEquals("token-2", resultado.get(5, TimeUnit.SECONDS));
            }
        } finally {
            clientes.shutdownNow();
        }

        assertEquals(2, llamadas.get());
        assertTrue(cuerpos.get(1).contains("grant_type=refresh_token"));
        assertTrue(cuerpos.get(1).contains("refresh_token=refresh-1"));
    }

    @Test
    void timeoutProduceErrorExterno() throws Exception {
        int puerto = iniciarServidor(exchange -> {
            leerCuerpo(exchange);
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            responder(exchange, 200, TOKEN_OK);
        });

        FactusConfig config = configBase(puerto);
        config.setReadTimeout(Duration.ofMillis(100));
        FactusAuthServicioImp servicio = new FactusAuthServicioImp(
                config, new RelojMutable(Instant.parse("2026-12-28T00:00:00Z")));

        ExternalServiceException error = assertThrows(
                ExternalServiceException.class, servicio::obtenerAccessToken);

        assertEquals(FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_TIMEOUT_ERROR.getCode(), error.getErrorCode());
        assertFalse(error.getMessage().contains("password-test"));
        assertFalse(error.getMessage().contains("client-secret-test"));
    }

    @Test
    void credencialInvalidaProduceErrorExterno() throws Exception {
        int puerto = iniciarServidor(exchange -> {
            leerCuerpo(exchange);
            responder(exchange, 401, "{\"error\":\"invalid_grant\",\"detalle\":\"password-test\"}");
        });

        FactusAuthServicioImp servicio = new FactusAuthServicioImp(
                configBase(puerto), new RelojMutable(Instant.parse("2026-12-28T00:00:00Z")));

        ExternalServiceException error = assertThrows(
                ExternalServiceException.class, servicio::obtenerAccessToken);

        assertEquals(FactusErrorCatalog.DOMAIN_FACTUS_EXTERNAL_AUTH_ERROR.getCode(), error.getErrorCode());
        assertTrue(error.getFormattedMessage().contains("HTTP 401"));
        assertFalse(error.getMessage().contains("password-test"));
        assertFalse(error.getMessage().contains("client-secret-test"));
        assertFalse(error.getMessage().contains("invalid_grant"));
    }

    @Test
    void refreshRechazadoReintentaUnaVezConPassword() throws Exception {
        List<String> cuerpos = new CopyOnWriteArrayList<>();
        int puerto = iniciarServidor(exchange -> {
            String cuerpo = leerCuerpo(exchange);
            cuerpos.add(cuerpo);
            if (cuerpo.contains("grant_type=refresh_token")) {
                responder(exchange, 401, "{}");
                return;
            }
            String token = cuerpos.size() == 1
                    ? "token-1"
                    : "token-2";
            responder(exchange, 200, "{\"token_type\":\"Bearer\",\"expires_in\":3600,"
                    + "\"access_token\":\"" + token + "\",\"refresh_token\":\"refresh-1\"}");
        });

        RelojMutable reloj = new RelojMutable(Instant.parse("2026-12-28T00:00:00Z"));
        FactusAuthServicioImp servicio = new FactusAuthServicioImp(configBase(puerto), reloj);
        assertEquals("token-1", servicio.obtenerAccessToken());

        reloj.avanzar(Duration.ofHours(2));
        assertEquals("token-2", servicio.obtenerAccessToken());

        assertEquals(3, cuerpos.size());
        assertTrue(cuerpos.get(1).contains("grant_type=refresh_token"));
        assertTrue(cuerpos.get(2).contains("grant_type=password"));
    }

    @Test
    void configuracionIncompletaProduceErrorExterno() {
        FactusConfig config = new FactusConfig();
        config.setBaseUrl("http://127.0.0.1:1");
        config.setClientId("client-id-test");
        FactusAuthServicioImp servicio = new FactusAuthServicioImp(
                config, new RelojMutable(Instant.parse("2026-12-28T00:00:00Z")));

        ExternalServiceException error = assertThrows(
                ExternalServiceException.class, servicio::obtenerAccessToken);

        assertEquals(FactusErrorCatalog.DOMAIN_FACTUS_CONFIG_ERROR.getCode(), error.getErrorCode());
        assertTrue(error.getMessage().contains("factus.client-secret"));
    }

    private static final class RelojMutable extends Clock {

        private Instant instante;

        private RelojMutable(Instant instante) {
            this.instante = instante;
        }

        private void avanzar(Duration duracion) {
            this.instante = this.instante.plus(duracion);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }
}
