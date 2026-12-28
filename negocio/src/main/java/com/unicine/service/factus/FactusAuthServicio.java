package com.unicine.service.factus;

/**
 * Puerto de autenticacion OAuth2 contra Factus.
 *
 * <p>El resto del sistema no gestiona credenciales ni tokens: solo solicita
 * un access token vigente.</p>
 */
public interface FactusAuthServicio {

    /**
     * Devuelve un access token vigente, reutilizando el cache si aun no expira.
     *
     * @return access token Bearer de Factus
     * @throws com.unicine.exception.ExternalServiceException si la configuracion
     *         es incompleta, Factus rechaza las credenciales o falla la red/timeout
     */
    String obtenerAccessToken();
}
