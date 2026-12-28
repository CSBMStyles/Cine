package com.unicine.test.service.factus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.unicine.entity.confiteria.Confiteria;
import com.unicine.entity.confiteria.ConfiteriaPresentacion;
import com.unicine.entity.purchase.Compra;
import com.unicine.entity.purchase.CompraConfiteria;
import com.unicine.entity.purchase.Cupon;
import com.unicine.entity.purchase.CuponCliente;
import com.unicine.entity.purchase.Entrada;
import com.unicine.entity.showing.Funcion;
import com.unicine.entity.user.Cliente;
import com.unicine.enums.confiteria.CategoriaConfiteria;
import com.unicine.enums.confiteria.UnidadMedida;
import com.unicine.enums.purchase.MedioPago;
import com.unicine.exception.ValidationException;
import com.unicine.service.factus.FactusFacturaMapper;
import com.unicine.service.factus.dto.FactusBillRequest;
import com.unicine.service.factus.dto.FactusItem;
import com.unicine.service.factus.dto.FactusTax;
import com.unicine.util.config.FactusConfig;
import com.unicine.util.config.FactusFacturacionConfig;
import com.unicine.util.config.FactusFacturacionConfig.PerfilImpuestoConfig;
import com.unicine.util.validation.catalog.domain.FactusErrorCatalog;

import tools.jackson.databind.json.JsonMapper;

/**
 * Pruebas unitarias del mapper Compra -> payload Factus.
 *
 * No usa Spring, base de datos ni red; valida estructura, impuestos,
 * redondeo, descuentos y rechazo de datos inconsistentes.
 */
class FactusFacturaMapperTest {

    // SECTION: Casos positivos

    @Test
    void mapearCompraValidaGeneraPayloadCompleto() throws Exception {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(35000.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);
        agregarConfiteria(compra, 5, "Combo clasico", CategoriaConfiteria.COMBO, 10000.0, 2);

        FactusBillRequest bill = mapper.mapear(compra);

        assertEquals("UNICINE-COMPRA-123", bill.referenceCode());
        assertEquals("01", bill.document());
        assertEquals(8, bill.numberingRangeId());
        assertEquals("10", bill.operationType());
        assertTrue(bill.sendEmail());
        assertEquals("13", bill.customer().identificationDocumentCode());
        assertEquals("1009000011", bill.customer().identification());
        assertEquals("2", bill.customer().legalOrganizationCode());
        assertEquals("Pepe Rodriguez", bill.customer().names());
        assertEquals("pepe@example.com", bill.customer().email());
        assertEquals("+573001234567", bill.customer().phone());
        assertEquals("CO", bill.customer().countryCode());
        assertNull(bill.customer().dv());
        assertNull(bill.customer().company());
        assertEquals(2, bill.items().size());

        FactusItem entrada = bill.items().get(0);
        assertEquals("ENTRADA-10", entrada.codeReference());
        assertEquals("Entrada funcion 7 silla F3-C4", entrada.name());
        assertEquals("1.00", entrada.quantity());
        assertEquals("15000.00", entrada.price());
        assertNull(entrada.discountAmount());
        assertEquals("94", entrada.unitMeasureCode());
        assertEquals("999", entrada.standardCode());
        assertEquals(1, entrada.taxes().size());
        assertTrue(entrada.taxes().get(0).isExcluded());
        assertNull(entrada.taxes().get(0).code());

        FactusItem confiteria = bill.items().get(1);
        assertEquals("CONFITERIA-5", confiteria.codeReference());
        assertEquals("Combo clasico 1 UNIDAD", confiteria.name());
        assertEquals("2.00", confiteria.quantity());
        assertEquals("9259.26", confiteria.price());
        assertNull(confiteria.discountAmount());
        assertEquals("04", confiteria.taxes().get(0).code());
        assertEquals("8.00", confiteria.taxes().get(0).rate());
        assertNull(confiteria.taxes().get(0).isExcluded());

        assertEquals("1", bill.paymentDetails().get(0).paymentForm());
        assertEquals("48", bill.paymentDetails().get(0).paymentMethodCode());
        assertEquals("35000.00", bill.paymentDetails().get(0).amount());

        String json = JsonMapper.builder().build().writeValueAsString(bill);
        assertTrue(json.contains("\"reference_code\":\"UNICINE-COMPRA-123\""));
        assertTrue(json.contains("\"taxes\":[{\"is_excluded\":true}]"));
        assertTrue(json.contains("\"price\":\"15000.00\""));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("secret-password"));
        assertFalse(json.contains("\"company\""));
        assertFalse(json.contains("\"discount_amount\""));
    }

    @Test
    void mapearCompraConCuponDistribuyeDescuentoYCuadraTotal() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(31500.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);
        agregarConfiteria(compra, 5, "Combo clasico", CategoriaConfiteria.COMBO, 10000.0, 2);
        agregarCupon(compra, 10.0);

        FactusBillRequest bill = mapper.mapear(compra);

        FactusItem entrada = bill.items().get(0);
        assertEquals("15000.00", entrada.price());
        assertEquals("1500.00", entrada.discountAmount());

        FactusItem confiteria = bill.items().get(1);
        assertEquals("9259.26", confiteria.price());
        assertEquals("1851.85", confiteria.discountAmount());

        assertEquals("31500.00", bill.paymentDetails().get(0).amount());
    }

    @Test
    void mapearCompraConRedondeoDeCentavos() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(2000.0);
        agregarConfiteria(compra, 6, "Gaseosa", CategoriaConfiteria.BEBIDA, 1000.0, 2);

        FactusBillRequest bill = mapper.mapear(compra);

        FactusItem confiteria = bill.items().get(0);
        assertEquals("925.93", confiteria.price());
        assertEquals("0.01", confiteria.discountAmount());
        assertEquals("04", confiteria.taxes().get(0).code());
        assertEquals("8.00", confiteria.taxes().get(0).rate());
        assertEquals("2000.00", bill.paymentDetails().get(0).amount());
    }

    @Test
    void mapearCompraConPerfilPorCategoriaSobrescribeImpuesto() {
        FactusFacturacionConfig facturacion = crearFacturacionConfig();
        facturacion.getImpuestos().add(perfil("confiteria_bebida", null, null, true));
        FactusFacturaMapper mapper = new FactusFacturaMapper(crearFactusConfig(), facturacion);
        Compra compra = compraBase(15000.0);
        agregarConfiteria(compra, 7, "Agua", CategoriaConfiteria.BEBIDA, 5000.0, 1);
        agregarConfiteria(compra, 8, "Crispetas", CategoriaConfiteria.SNACK, 10000.0, 1);

        FactusBillRequest bill = mapper.mapear(compra);

        FactusItem agua = bill.items().get(0);
        assertEquals("5000.00", agua.price());
        assertTrue(agua.taxes().get(0).isExcluded());

        FactusItem crispetas = bill.items().get(1);
        assertEquals("9259.26", crispetas.price());
        assertEquals("04", crispetas.taxes().get(0).code());
        assertEquals("15000.00", bill.paymentDetails().get(0).amount());
    }

    @Test
    void mapearSinRangoNumeracionOmiteCampoJson() throws Exception {
        FactusConfig factusConfig = crearFactusConfig();
        factusConfig.setNumberingRangeId(null);
        FactusFacturacionConfig facturacion = crearFacturacionConfig();
        facturacion.setEnviarCorreo(false);
        FactusFacturaMapper mapper = new FactusFacturaMapper(factusConfig, facturacion);
        Compra compra = compraBase(15000.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);

        FactusBillRequest bill = mapper.mapear(compra);

        assertNull(bill.numberingRangeId());
        assertFalse(bill.sendEmail());
        String json = JsonMapper.builder().build().writeValueAsString(bill);
        assertFalse(json.contains("numbering_range_id"));
        assertTrue(json.contains("\"send_email\":false"));
    }

    // !SECTION
    // SECTION: Casos invalidos

    @Test
    void mapearCompraNulaRechaza() {
        FactusFacturaMapper mapper = crearMapper();

        assertError(() -> mapper.mapear(null), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_PURCHASE_INVALID);
    }

    @Test
    void mapearCompraNoVigenteRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(15000.0);
        compra.setEstado(false);
        agregarEntrada(compra, 10, 15000.0, 3, 4);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_PURCHASE_INVALID);
    }

    @Test
    void mapearCompraSinLineasRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(15000.0);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_LINE_INVALID);
    }

    @Test
    void mapearClienteConCorreoInvalidoRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(15000.0);
        compra.getCliente().setCorreo("correo-invalido");
        agregarEntrada(compra, 10, 15000.0, 3, 4);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_CUSTOMER_INVALID);
    }

    @Test
    void mapearPrecioInvalidoRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(15000.0);
        agregarEntrada(compra, 10, 0.0, 3, 4);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_LINE_INVALID);
    }

    @Test
    void mapearSinPerfilImpuestoRechaza() {
        FactusFacturacionConfig facturacion = crearFacturacionConfig();
        facturacion.setImpuestos(new ArrayList<>(List.of(perfil("entrada", null, null, true))));
        FactusFacturaMapper mapper = new FactusFacturaMapper(crearFactusConfig(), facturacion);
        Compra compra = compraBase(10000.0);
        agregarConfiteria(compra, 5, "Combo clasico", CategoriaConfiteria.COMBO, 10000.0, 1);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TAX_PROFILE_INVALID);
    }

    @Test
    void mapearPerfilImpuestoInvalidoRechaza() {
        FactusFacturacionConfig facturacion = crearFacturacionConfig();
        facturacion.setImpuestos(new ArrayList<>(List.of(
                perfil("entrada", null, null, true),
                perfil("confiteria", "", new BigDecimal("8.00"), false))));
        FactusFacturaMapper mapper = new FactusFacturaMapper(crearFactusConfig(), facturacion);
        Compra compra = compraBase(10000.0);
        agregarConfiteria(compra, 5, "Combo clasico", CategoriaConfiteria.COMBO, 10000.0, 1);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TAX_PROFILE_INVALID);
    }

    @Test
    void mapearMedioPagoSinMapeoRechaza() {
        FactusFacturacionConfig facturacion = crearFacturacionConfig();
        Map<String, String> metodos = new LinkedHashMap<>(facturacion.getMetodosPago());
        metodos.remove("VISA");
        facturacion.setMetodosPago(metodos);
        FactusFacturaMapper mapper = new FactusFacturaMapper(crearFactusConfig(), facturacion);
        Compra compra = compraBase(15000.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_PAYMENT_METHOD_INVALID);
    }

    @Test
    void mapearTotalInconsistenteRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(34999.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);
        agregarConfiteria(compra, 5, "Combo clasico", CategoriaConfiteria.COMBO, 10000.0, 2);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TOTAL_MISMATCH);
    }

    @Test
    void mapearCuponInvalidoRechaza() {
        FactusFacturaMapper mapper = crearMapper();
        Compra compra = compraBase(35000.0);
        agregarEntrada(compra, 10, 15000.0, 3, 4);
        agregarCupon(compra, 120.0);

        assertError(() -> mapper.mapear(compra), FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_DISCOUNT_INVALID);
    }

    // !SECTION
    // SECTION: Metodos de soporte

    private FactusFacturaMapper crearMapper() {
        return new FactusFacturaMapper(crearFactusConfig(), crearFacturacionConfig());
    }

    private FactusConfig crearFactusConfig() {
        FactusConfig config = new FactusConfig();
        config.setNumberingRangeId(8);
        return config;
    }

    private FactusFacturacionConfig crearFacturacionConfig() {
        FactusFacturacionConfig config = new FactusFacturacionConfig();
        config.setEnviarCorreo(true);
        config.setImpuestos(new ArrayList<>(List.of(
                perfil("entrada", null, null, true),
                perfil("confiteria", "04", new BigDecimal("8.00"), false))));
        Map<String, String> metodos = new LinkedHashMap<>();
        metodos.put("NEQUI", "47");
        metodos.put("DAVIPLATA", "47");
        metodos.put("VISA", "48");
        metodos.put("MASTERCARD", "48");
        metodos.put("MERCADOPAGO", "ZZZ");
        config.setMetodosPago(metodos);
        return config;
    }

    private PerfilImpuestoConfig perfil(String tipo, String codigo, BigDecimal tarifa, boolean excluido) {
        PerfilImpuestoConfig perfil = new PerfilImpuestoConfig();
        perfil.setTipo(tipo);
        perfil.setCodigo(codigo);
        perfil.setTarifa(tarifa);
        perfil.setExcluido(excluido);
        return perfil;
    }

    private Compra compraBase(double valorTotal) {
        Funcion funcion = new Funcion();
        funcion.setCodigo(7);
        Cliente cliente = Cliente.builder()
                .cedula(1009000011)
                .nombre("Pepe")
                .apellido("Rodriguez")
                .correo("pepe@example.com")
                .password("secret-password")
                .estado(true)
                .fechaNacimiento(LocalDate.of(1990, 1, 1))
                .telefonos(new ArrayList<>(List.of("+573001234567")))
                .build();
        Compra compra = new Compra();
        compra.setCodigo(123);
        compra.setEstado(true);
        compra.setMedioPago(MedioPago.VISA);
        compra.setFechaCompra(LocalDateTime.of(2026, 12, 28, 10, 0));
        compra.setFechaPelicula(LocalDateTime.of(2026, 12, 29, 19, 0));
        compra.setValorTotal(valorTotal);
        compra.setCliente(cliente);
        compra.setFuncion(funcion);
        compra.setEntradas(new ArrayList<>());
        compra.setCompraConfiterias(new ArrayList<>());
        return compra;
    }

    private void agregarEntrada(Compra compra, int codigo, double precio, int fila, int columna) {
        Entrada entrada = Entrada.builder()
                .precio(precio)
                .fila(fila)
                .columna(columna)
                .compra(compra)
                .funcion(compra.getFuncion())
                .build();
        entrada.setCodigo(codigo);
        compra.getEntradas().add(entrada);
    }

    private void agregarConfiteria(Compra compra, int codigoPresentacion, String nombre,
                                   CategoriaConfiteria categoria, double precio, int unidades) {
        Confiteria confiteria = Confiteria.builder()
                .nombre(nombre)
                .descripcion("Producto de prueba")
                .categoria(categoria)
                .build();
        ConfiteriaPresentacion presentacion = ConfiteriaPresentacion.builder()
                .porcion(1.0)
                .unidadMedida(UnidadMedida.UNIDAD)
                .precio(precio)
                .confiteria(confiteria)
                .build();
        presentacion.setCodigo(codigoPresentacion);
        CompraConfiteria compraConfiteria = CompraConfiteria.builder()
                .precio(precio)
                .unidades(unidades)
                .compra(compra)
                .presentacion(presentacion)
                .build();
        compra.getCompraConfiterias().add(compraConfiteria);
    }

    private void agregarCupon(Compra compra, double descuento) {
        Cupon cupon = Cupon.builder()
                .descripcion("Cupon de prueba")
                .descuento(descuento)
                .criterio("Prueba")
                .fechaVencimiento(LocalDateTime.of(2027, 1, 1, 0, 0))
                .build();
        CuponCliente cuponCliente = CuponCliente.builder()
                .estado(false)
                .cupon(cupon)
                .cliente(compra.getCliente())
                .build();
        compra.setCuponCliente(cuponCliente);
    }

    private void assertError(Runnable accion, FactusErrorCatalog catalogoEsperado) {
        ValidationException excepcion = assertThrows(ValidationException.class, accion::run);
        assertEquals(catalogoEsperado, excepcion.getErrorCatalog());
    }

    // !SECTION
}
