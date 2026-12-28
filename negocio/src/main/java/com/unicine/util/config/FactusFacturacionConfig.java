package com.unicine.util.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion fiscal y de mapeo de facturas Factus.
 *
 * <p>Los perfiles de impuesto y el mapeo de medios de pago se externalizan
 * para ajustar tarifas o categorias sin recompilar el mapper.</p>
 */
@Configuration
@ConfigurationProperties(prefix = "factus.facturacion")
public class FactusFacturacionConfig {

    // SECTION: Atributos

    private boolean enviarCorreo = true;

    private List<PerfilImpuestoConfig> impuestos = new ArrayList<>();

    private Map<String, String> metodosPago = new LinkedHashMap<>();

    // !SECTION
    // SECTION: Acceso

    public boolean isEnviarCorreo() {
        return enviarCorreo;
    }

    public void setEnviarCorreo(boolean enviarCorreo) {
        this.enviarCorreo = enviarCorreo;
    }

    public List<PerfilImpuestoConfig> getImpuestos() {
        return impuestos;
    }

    public void setImpuestos(List<PerfilImpuestoConfig> impuestos) {
        this.impuestos = impuestos;
    }

    public Map<String, String> getMetodosPago() {
        return metodosPago;
    }

    public void setMetodosPago(Map<String, String> metodosPago) {
        this.metodosPago = metodosPago;
    }

    // !SECTION
    // SECTION: Perfil de impuesto

    /**
     * Entrada de configuracion de un impuesto para un tipo de linea.
     *
     * <p>Varias entradas con el mismo tipo permiten configurar mas de un
     * impuesto sobre la misma linea.</p>
     */
    public static class PerfilImpuestoConfig {

        private String tipo;

        private String codigo;

        private BigDecimal tarifa;

        private boolean excluido;

        public String getTipo() {
            return tipo;
        }

        public void setTipo(String tipo) {
            this.tipo = tipo;
        }

        public String getCodigo() {
            return codigo;
        }

        public void setCodigo(String codigo) {
            this.codigo = codigo;
        }

        public BigDecimal getTarifa() {
            return tarifa;
        }

        public void setTarifa(BigDecimal tarifa) {
            this.tarifa = tarifa;
        }

        public boolean isExcluido() {
            return excluido;
        }

        public void setExcluido(boolean excluido) {
            this.excluido = excluido;
        }
    }

    // !SECTION
}
