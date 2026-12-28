package com.unicine.util.validation.catalog.domain;

import com.unicine.util.validation.catalog.ErrorCode;

/**
 * Catalogo de errores de la integracion con Factus.
 *
 * <p>Los mensajes nunca incluyen credenciales, tokens ni el cuerpo completo
 * de la respuesta externa.</p>
 */
public enum FactusErrorCatalog implements ErrorCode {

    // Configuracion - faltan propiedades obligatorias
    DOMAIN_FACTUS_CONFIG_ERROR("DOMAIN_FACTUS_CONFIG_ERROR", "Configuracion de Factus incompleta: {0}"),

    // External - autenticacion rechazada o invalida (502 bad gateway)
    DOMAIN_FACTUS_EXTERNAL_AUTH_ERROR("DOMAIN_FACTUS_EXTERNAL_AUTH_ERROR", "No se pudo autenticar con Factus: {0}"),

    // External - timeout de conexion o lectura (502 bad gateway)
    DOMAIN_FACTUS_EXTERNAL_TIMEOUT_ERROR("DOMAIN_FACTUS_EXTERNAL_TIMEOUT_ERROR", "Tiempo de espera agotado al contactar Factus: {0}"),

    // External - fallo de red (502 bad gateway)
    DOMAIN_FACTUS_EXTERNAL_CONNECTION_ERROR("DOMAIN_FACTUS_EXTERNAL_CONNECTION_ERROR", "No se pudo conectar con Factus: {0}"),

    // External - respuesta inesperada o no parseable (502 bad gateway)
    DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR("DOMAIN_FACTUS_EXTERNAL_RESPONSE_ERROR", "Respuesta invalida de Factus: {0}");

    private final String code;
    private final String message;

    FactusErrorCatalog(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public String format(Object... args) {
        String formatted = message;
        for (int i = 0; i < args.length; i++) {
            formatted = formatted.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return formatted;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s", code, message);
    }
}
