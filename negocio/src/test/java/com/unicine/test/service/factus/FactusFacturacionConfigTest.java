package com.unicine.test.service.factus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import com.unicine.util.config.FactusConfig;
import com.unicine.util.config.FactusFacturacionConfig;

/**
 * Verifica que las propiedades de facturacion Factus de application.properties
 * se vinculen con los nombres y tipos que usa el mapper.
 */
class FactusFacturacionConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ConfiguracionPropiedades.class)
            .withPropertyValues(
                    "factus.numbering-range-id=",
                    "factus.facturacion.enviar-correo=true",
                    "factus.facturacion.impuestos[0].tipo=entrada",
                    "factus.facturacion.impuestos[0].excluido=true",
                    "factus.facturacion.impuestos[1].tipo=confiteria",
                    "factus.facturacion.impuestos[1].codigo=04",
                    "factus.facturacion.impuestos[1].tarifa=8.00",
                    "factus.facturacion.impuestos[1].excluido=false",
                    "factus.facturacion.metodos-pago.NEQUI=47",
                    "factus.facturacion.metodos-pago.VISA=48");

    @Test
    void vincularPerfilesYMetodosPago() {
        runner.run(contexto -> {
            assertTrue(contexto.getStartupFailure() == null);
            FactusConfig factus = contexto.getBean(FactusConfig.class);
            assertNull(factus.getNumberingRangeId());

            FactusFacturacionConfig facturacion = contexto.getBean(FactusFacturacionConfig.class);
            assertTrue(facturacion.isEnviarCorreo());
            assertEquals(2, facturacion.getImpuestos().size());
            assertTrue(facturacion.getImpuestos().get(0).isExcluido());
            assertEquals("confiteria", facturacion.getImpuestos().get(1).getTipo());
            assertEquals("04", facturacion.getImpuestos().get(1).getCodigo());
            assertEquals(new BigDecimal("8.00"), facturacion.getImpuestos().get(1).getTarifa());
            assertFalse(facturacion.getImpuestos().get(1).isExcluido());
            assertEquals("47", facturacion.getMetodosPago().get("NEQUI"));
            assertEquals("48", facturacion.getMetodosPago().get("VISA"));
        });
    }

    @Configuration
    @EnableConfigurationProperties({FactusConfig.class, FactusFacturacionConfig.class})
    static class ConfiguracionPropiedades {
    }
}
