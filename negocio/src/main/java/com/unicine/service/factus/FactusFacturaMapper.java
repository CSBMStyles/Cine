package com.unicine.service.factus;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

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
import com.unicine.enums.purchase.MedioPago;
import com.unicine.exception.ValidationException;
import com.unicine.service.factus.dto.FactusBillRequest;
import com.unicine.service.factus.dto.FactusCustomer;
import com.unicine.service.factus.dto.FactusItem;
import com.unicine.service.factus.dto.FactusPaymentDetail;
import com.unicine.service.factus.dto.FactusTax;
import com.unicine.util.config.FactusConfig;
import com.unicine.util.config.FactusFacturacionConfig;
import com.unicine.util.config.FactusFacturacionConfig.PerfilImpuestoConfig;
import com.unicine.util.validation.catalog.domain.FactusErrorCatalog;

/**
 * Mapper de una compra de UniCine al payload de factura de Factus API v2.
 *
 * <p>Los precios de UniCine son precios finales al publico con impuestos
 * incluidos. El mapper desglosa la base gravable y los impuestos, distribuye
 * el descuento del cupon y valida que el total coincida con el valor cobrado
 * antes de que 3.B.4 envie el payload.</p>
 */
@Component
public class FactusFacturaMapper {

    // SECTION: Constantes

    private static final String PREFIJO_REFERENCIA = "UNICINE-COMPRA-";
    private static final String DOCUMENTO_FACTURA = "01";
    private static final String TIPO_OPERACION_ESTANDAR = "10";
    private static final String FORMA_PAGO_CONTADO = "1";
    private static final String UNIDAD_MEDIDA_UNIDAD = "94";
    private static final String ESTANDAR_CONTRIBUYENTE = "999";
    private static final String PAIS_COLOMBIA = "CO";
    private static final String CODIGO_DOCUMENTO_CEDULA = "13";
    private static final String ORGANIZACION_PERSONA_NATURAL = "2";
    private static final String PERFIL_ENTRADA = "entrada";
    private static final String PERFIL_CONFITERIA = "confiteria";
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal CENTAVO = new BigDecimal("0.01");
    private static final Pattern PATRON_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    // !SECTION
    // SECTION: Atributos e inyeccion

    private final FactusConfig factusConfig;

    private final FactusFacturacionConfig facturacionConfig;

    private final Map<String, List<PerfilImpuestoConfig>> perfilesImpuesto;

    public FactusFacturaMapper(FactusConfig factusConfig, FactusFacturacionConfig facturacionConfig) {
        this.factusConfig = factusConfig;
        this.facturacionConfig = facturacionConfig;
        this.perfilesImpuesto = indexarPerfiles(facturacionConfig.getImpuestos());
    }

    // !SECTION
    // SECTION: Metodos de negocio

    /**
     * Construye y valida el payload de factura para una compra persistida.
     *
     * @param compra compra vigente con entradas, confiteria y cupon cargados
     * @return payload listo para ser enviado por la tarea 3.B.4
     * @throws ValidationException si la compra o el payload son inconsistentes
     */
    public FactusBillRequest mapear(Compra compra) {
        validarCompra(compra);
        FactusCustomer cliente = mapearCliente(compra.getCliente());
        List<LineaFactura> lineas = construirLineas(compra);
        BigDecimal subtotal = sumarTotales(lineas);
        BigDecimal descuentoTotal = calcularDescuentoTotal(subtotal, compra.getCuponCliente());
        BigDecimal valorTotal = convertirMonto(compra.getValorTotal());
        validarTotal(subtotal, descuentoTotal, valorTotal);
        List<BigDecimal> descuentosPorLinea = distribuirDescuento(lineas, subtotal, descuentoTotal);
        List<FactusItem> items = construirItems(lineas, descuentosPorLinea);
        FactusPaymentDetail pago = mapearPago(compra.getMedioPago(), valorTotal);
        return new FactusBillRequest(
                PREFIJO_REFERENCIA + compra.getCodigo(),
                DOCUMENTO_FACTURA,
                factusConfig.getNumberingRangeId(),
                TIPO_OPERACION_ESTANDAR,
                facturacionConfig.isEnviarCorreo(),
                cliente,
                List.copyOf(items),
                List.of(pago));
    }

    // !SECTION
    // SECTION: Metodos de soporte

    private void validarCompra(Compra compra) {
        if (compra == null) {
            throw errorCompra("compra nula");
        }
        if (compra.getCodigo() == null || compra.getCodigo() <= 0) {
            throw errorCompra("codigo de compra invalido");
        }
        if (!Boolean.TRUE.equals(compra.getEstado())) {
            throw errorCompra("la compra no esta vigente");
        }
        if (compra.getValorTotal() == null || compra.getValorTotal() <= 0) {
            throw errorCompra("valor total invalido");
        }
        Integer rango = factusConfig.getNumberingRangeId();
        if (rango != null && rango <= 0) {
            throw new ValidationException(
                    FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_CONFIG_INVALID,
                    "factus.numbering-range-id");
        }
    }

    private FactusCustomer mapearCliente(Cliente cliente) {
        validarCliente(cliente);
        // Por ahora solo persona natural con cedula. Cuando Cliente tenga
        // NIT/razon social, esta rama agregara legalOrganizationCode 1,
        // company y dv sin cambiar el DTO ni el resto del mapper.
        return new FactusCustomer(
                CODIGO_DOCUMENTO_CEDULA,
                String.valueOf(cliente.getCedula()),
                null,
                ORGANIZACION_PERSONA_NATURAL,
                null,
                null,
                null,
                null,
                null,
                nombreCompleto(cliente),
                cliente.getCorreo().trim(),
                primerTelefono(cliente),
                PAIS_COLOMBIA);
    }

    private void validarCliente(Cliente cliente) {
        if (cliente == null) {
            throw errorCliente("cliente nulo");
        }
        if (cliente.getCedula() == null || cliente.getCedula() <= 0) {
            throw errorCliente("cedula invalida");
        }
        if (esBlanco(cliente.getNombre()) || esBlanco(cliente.getApellido())) {
            throw errorCliente("nombres incompletos");
        }
        if (esBlanco(cliente.getCorreo())
                || !PATRON_CORREO.matcher(cliente.getCorreo().trim()).matches()) {
            throw errorCliente("correo invalido");
        }
    }

    private String nombreCompleto(Cliente cliente) {
        return (cliente.getNombre().trim() + " " + cliente.getApellido().trim()).trim();
    }

    private String primerTelefono(Cliente cliente) {
        if (cliente.getTelefonos() == null) {
            return null;
        }
        return cliente.getTelefonos().stream()
                .filter(telefono -> !esBlanco(telefono))
                .map(String::trim)
                .findFirst()
                .orElse(null);
    }

    private List<LineaFactura> construirLineas(Compra compra) {
        List<LineaFactura> lineas = new ArrayList<>();
        if (compra.getEntradas() != null) {
            for (Entrada entrada : compra.getEntradas()) {
                lineas.add(crearLineaEntrada(compra, entrada));
            }
        }
        if (compra.getCompraConfiterias() != null) {
            for (CompraConfiteria confiteria : compra.getCompraConfiterias()) {
                lineas.add(crearLineaConfiteria(confiteria));
            }
        }
        if (lineas.isEmpty()) {
            throw new ValidationException(
                    FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_LINE_INVALID,
                    "la compra no tiene entradas ni confiteria");
        }
        return lineas;
    }

    private LineaFactura crearLineaEntrada(Compra compra, Entrada entrada) {
        if (entrada == null || entrada.getPrecio() == null || entrada.getPrecio() <= 0) {
            throw errorLinea("entrada con precio invalido");
        }
        if (entrada.getFila() == null || entrada.getFila() <= 0
                || entrada.getColumna() == null || entrada.getColumna() <= 0) {
            throw errorLinea("entrada con silla invalida");
        }
        Funcion funcion = entrada.getFuncion() != null ? entrada.getFuncion() : compra.getFuncion();
        if (funcion == null || funcion.getCodigo() == null) {
            throw errorLinea("entrada sin funcion");
        }
        BigDecimal precio = convertirMonto(entrada.getPrecio());
        String codigo = entrada.getCodigo() != null
                ? "ENTRADA-" + entrada.getCodigo()
                : "ENTRADA-" + funcion.getCodigo() + "-F" + entrada.getFila() + "-C" + entrada.getColumna();
        String nombre = "Entrada funcion " + funcion.getCodigo()
                + " silla F" + entrada.getFila() + "-C" + entrada.getColumna();
        List<PerfilImpuestoConfig> perfil = resolverPerfil(PERFIL_ENTRADA, null);
        return new LineaFactura(
                codigo,
                nombre,
                BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP),
                precio,
                precio,
                perfil);
    }

    private LineaFactura crearLineaConfiteria(CompraConfiteria compraConfiteria) {
        if (compraConfiteria == null || compraConfiteria.getPrecio() == null
                || compraConfiteria.getPrecio() <= 0) {
            throw errorLinea("confiteria con precio invalido");
        }
        if (compraConfiteria.getUnidades() == null || compraConfiteria.getUnidades() <= 0) {
            throw errorLinea("confiteria con unidades invalidas");
        }
        ConfiteriaPresentacion presentacion = compraConfiteria.getPresentacion();
        if (presentacion == null || presentacion.getCodigo() == null) {
            throw errorLinea("confiteria sin presentacion");
        }
        Confiteria confiteria = presentacion.getConfiteria();
        if (confiteria == null || esBlanco(confiteria.getNombre())) {
            throw errorLinea("confiteria sin producto");
        }
        BigDecimal precio = convertirMonto(compraConfiteria.getPrecio());
        BigDecimal cantidad = BigDecimal.valueOf(compraConfiteria.getUnidades())
                .setScale(2, RoundingMode.HALF_UP);
        List<PerfilImpuestoConfig> perfil = resolverPerfil(PERFIL_CONFITERIA, confiteria.getCategoria());
        return new LineaFactura(
                "CONFITERIA-" + presentacion.getCodigo(),
                nombreConfiteria(confiteria, presentacion),
                cantidad,
                precio,
                precio.multiply(cantidad).setScale(2, RoundingMode.HALF_UP),
                perfil);
    }

    private String nombreConfiteria(Confiteria confiteria, ConfiteriaPresentacion presentacion) {
        String nombre = confiteria.getNombre().trim();
        if (presentacion.getPorcion() != null && presentacion.getUnidadMedida() != null) {
            String porcion = BigDecimal.valueOf(presentacion.getPorcion()).stripTrailingZeros().toPlainString();
            nombre += " " + porcion + " " + presentacion.getUnidadMedida().name();
        }
        return nombre;
    }

    private List<PerfilImpuestoConfig> resolverPerfil(String tipoBase, CategoriaConfiteria categoria) {
        String clave = tipoBase;
        if (PERFIL_CONFITERIA.equals(tipoBase) && categoria != null) {
            String claveCategoria = PERFIL_CONFITERIA + "_" + categoria.name().toLowerCase(Locale.ROOT);
            if (perfilesImpuesto.containsKey(claveCategoria)) {
                clave = claveCategoria;
            }
        }
        List<PerfilImpuestoConfig> perfil = perfilesImpuesto.get(clave);
        if (perfil == null || perfil.isEmpty()) {
            throw new ValidationException(
                    FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TAX_PROFILE_INVALID,
                    "sin perfil configurado para " + clave);
        }
        validarPerfil(clave, perfil);
        return perfil;
    }

    private void validarPerfil(String clave, List<PerfilImpuestoConfig> perfil) {
        long excluidos = perfil.stream().filter(PerfilImpuestoConfig::isExcluido).count();
        if (excluidos > 0 && perfil.size() > 1) {
            throw errorPerfil("el perfil " + clave + " mezcla excluido con impuestos");
        }
        for (PerfilImpuestoConfig impuesto : perfil) {
            if (impuesto.isExcluido()) {
                continue;
            }
            if (esBlanco(impuesto.getCodigo())) {
                throw errorPerfil("codigo faltante en " + clave);
            }
            if (impuesto.getTarifa() == null
                    || impuesto.getTarifa().signum() < 0
                    || impuesto.getTarifa().compareTo(CIEN) > 0) {
                throw errorPerfil("tarifa invalida en " + clave);
            }
            if (impuesto.getTarifa().stripTrailingZeros().scale() > 2) {
                throw errorPerfil("tarifa con mas de dos decimales en " + clave);
            }
        }
    }

    private BigDecimal sumarTotales(List<LineaFactura> lineas) {
        BigDecimal total = BigDecimal.ZERO;
        for (LineaFactura linea : lineas) {
            total = total.add(linea.totalBruto());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularDescuentoTotal(BigDecimal subtotal, CuponCliente cuponCliente) {
        if (cuponCliente == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        Cupon cupon = cuponCliente.getCupon();
        if (cupon == null || cupon.getDescuento() == null) {
            throw errorDescuento("cupon sin porcentaje");
        }
        BigDecimal porcentaje = BigDecimal.valueOf(cupon.getDescuento());
        if (porcentaje.signum() < 0 || porcentaje.compareTo(CIEN) > 0) {
            throw errorDescuento("porcentaje fuera de rango");
        }
        return subtotal.multiply(porcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    private void validarTotal(BigDecimal subtotal, BigDecimal descuentoTotal, BigDecimal valorTotal) {
        BigDecimal esperado = subtotal.subtract(descuentoTotal).setScale(2, RoundingMode.HALF_UP);
        if (esperado.compareTo(valorTotal) != 0) {
            throw new ValidationException(
                    FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TOTAL_MISMATCH,
                    "esperado " + formatearMonto(esperado) + " y compra " + formatearMonto(valorTotal));
        }
    }

    private List<BigDecimal> distribuirDescuento(List<LineaFactura> lineas,
                                                 BigDecimal subtotal,
                                                 BigDecimal descuentoTotal) {
        List<BigDecimal> resultado = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i++) {
            resultado.add(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }
        if (descuentoTotal.signum() == 0) {
            return resultado;
        }
        long subtotalCentavos = subtotal.movePointRight(2).longValueExact();
        long descuentoCentavos = descuentoTotal.movePointRight(2).longValueExact();
        BigInteger total = BigInteger.valueOf(subtotalCentavos);
        List<BigInteger> restos = new ArrayList<>();
        long asignado = 0;
        for (int i = 0; i < lineas.size(); i++) {
            long brutoCentavos = lineas.get(i).totalBruto().movePointRight(2).longValueExact();
            BigInteger numerador = BigInteger.valueOf(descuentoCentavos)
                    .multiply(BigInteger.valueOf(brutoCentavos));
            BigInteger[] division = numerador.divideAndRemainder(total);
            long parte = division[0].longValueExact();
            resultado.set(i, BigDecimal.valueOf(parte, 2));
            restos.add(division[1]);
            asignado += parte;
        }
        int pendientes = Math.toIntExact(descuentoCentavos - asignado);
        List<Integer> orden = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i++) {
            orden.add(i);
        }
        orden.sort(Comparator
                .comparing((Integer i) -> restos.get(i), Comparator.reverseOrder())
                .thenComparing(Comparator.naturalOrder()));
        for (int i = 0; i < pendientes; i++) {
            int indice = orden.get(i);
            resultado.set(indice, resultado.get(indice).add(CENTAVO));
        }
        return resultado;
    }

    private List<FactusItem> construirItems(List<LineaFactura> lineas, List<BigDecimal> descuentos) {
        List<FactusItem> items = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i++) {
            items.add(mapearItem(lineas.get(i), descuentos.get(i)));
        }
        return items;
    }

    private FactusItem mapearItem(LineaFactura linea, BigDecimal descuentoLinea) {
        BigDecimal neto = linea.totalBruto().subtract(descuentoLinea).setScale(2, RoundingMode.HALF_UP);
        if (neto.signum() < 0) {
            throw errorDescuento("descuento mayor al total de la linea " + linea.codigoReferencia());
        }
        List<PerfilImpuestoConfig> perfil = linea.perfil();
        BigDecimal base;
        BigDecimal precioBaseUnitario;
        List<FactusTax> impuestos;
        if (perfil.get(0).isExcluido()) {
            base = neto;
            precioBaseUnitario = ajustarPrecioUnitario(linea.precioUnitario(), linea.cantidad(), base);
            impuestos = List.of(new FactusTax(null, null, true));
        } else {
            BigDecimal tasaTotal = perfil.stream()
                    .map(PerfilImpuestoConfig::getTarifa)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            base = buscarBaseConImpuestos(neto, perfil);
            precioBaseUnitario = calcularPrecioBaseUnitario(linea.precioUnitario(), tasaTotal, base, linea.cantidad());
            impuestos = perfil.stream()
                    .map(impuesto -> new FactusTax(
                            impuesto.getCodigo().trim(),
                            formatearMonto(impuesto.getTarifa()),
                            null))
                    .toList();
        }
        BigDecimal totalPrecioBase = precioBaseUnitario.multiply(linea.cantidad())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal descuentoAplicado = totalPrecioBase.subtract(base).setScale(2, RoundingMode.HALF_UP);
        if (descuentoAplicado.signum() < 0) {
            throw errorDescuento("no se pudo representar la base de la linea " + linea.codigoReferencia());
        }
        String textoDescuento = descuentoAplicado.signum() > 0 ? formatearMonto(descuentoAplicado) : null;
        return new FactusItem(
                linea.codigoReferencia(),
                linea.nombre(),
                formatearMonto(linea.cantidad()),
                formatearMonto(precioBaseUnitario),
                textoDescuento,
                UNIDAD_MEDIDA_UNIDAD,
                ESTANDAR_CONTRIBUYENTE,
                impuestos);
    }

    private BigDecimal calcularPrecioBaseUnitario(BigDecimal precioOriginal,
                                                  BigDecimal tasaTotal,
                                                  BigDecimal base,
                                                  BigDecimal cantidad) {
        BigDecimal precio = precioOriginal.multiply(CIEN)
                .divide(CIEN.add(tasaTotal), 2, RoundingMode.CEILING);
        if (precio.signum() <= 0) {
            precio = CENTAVO;
        }
        return ajustarPrecioUnitario(precio, cantidad, base);
    }

    private BigDecimal ajustarPrecioUnitario(BigDecimal precio, BigDecimal cantidad, BigDecimal base) {
        BigDecimal precioAjustado = precio;
        while (precioAjustado.multiply(cantidad).setScale(2, RoundingMode.HALF_UP).compareTo(base) < 0) {
            precioAjustado = precioAjustado.add(CENTAVO);
        }
        return precioAjustado;
    }

    private BigDecimal buscarBaseConImpuestos(BigDecimal neto, List<PerfilImpuestoConfig> impuestos) {
        BigDecimal tasaTotal = impuestos.stream()
                .map(PerfilImpuestoConfig::getTarifa)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal baseIdeal = neto.multiply(CIEN)
                .divide(CIEN.add(tasaTotal), 2, RoundingMode.HALF_EVEN);
        long centavosIdeal = baseIdeal.movePointRight(2).longValueExact();
        for (int delta = 0; delta <= 100; delta++) {
            BigDecimal base = probarBase(centavosIdeal + delta, neto, impuestos);
            if (base != null) {
                return base;
            }
            if (delta > 0) {
                base = probarBase(centavosIdeal - delta, neto, impuestos);
                if (base != null) {
                    return base;
                }
            }
        }
        throw new ValidationException(
                FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TOTAL_MISMATCH,
                "no se pudo desglosar el impuesto de " + formatearMonto(neto));
    }

    private BigDecimal probarBase(long centavos, BigDecimal neto, List<PerfilImpuestoConfig> impuestos) {
        if (centavos < 0) {
            return null;
        }
        BigDecimal base = BigDecimal.valueOf(centavos, 2);
        BigDecimal total = base;
        for (PerfilImpuestoConfig impuesto : impuestos) {
            BigDecimal valor = base.multiply(impuesto.getTarifa())
                    .divide(CIEN, 2, RoundingMode.HALF_EVEN);
            total = total.add(valor);
        }
        return total.compareTo(neto) == 0 ? base : null;
    }

    private FactusPaymentDetail mapearPago(MedioPago medioPago, BigDecimal valorTotal) {
        if (medioPago == null) {
            throw errorPago("sin medio de pago");
        }
        Map<String, String> metodosPago = facturacionConfig.getMetodosPago();
        String codigo = metodosPago == null ? null : metodosPago.get(medioPago.name());
        if (esBlanco(codigo)) {
            throw errorPago("sin codigo configurado para " + medioPago.name());
        }
        return new FactusPaymentDetail(
                FORMA_PAGO_CONTADO,
                codigo.trim(),
                formatearMonto(valorTotal));
    }

    private Map<String, List<PerfilImpuestoConfig>> indexarPerfiles(List<PerfilImpuestoConfig> perfiles) {
        Map<String, List<PerfilImpuestoConfig>> indice = new LinkedHashMap<>();
        if (perfiles == null) {
            return indice;
        }
        for (PerfilImpuestoConfig perfil : perfiles) {
            if (perfil == null || esBlanco(perfil.getTipo())) {
                throw errorPerfil("perfil sin tipo");
            }
            String clave = perfil.getTipo().trim().toLowerCase(Locale.ROOT);
            indice.computeIfAbsent(clave, k -> new ArrayList<>()).add(perfil);
        }
        return indice;
    }

    private BigDecimal convertirMonto(Double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
    }

    private String formatearMonto(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private ValidationException errorCompra(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_PURCHASE_INVALID, detalle);
    }

    private ValidationException errorCliente(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_CUSTOMER_INVALID, detalle);
    }

    private ValidationException errorLinea(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_LINE_INVALID, detalle);
    }

    private ValidationException errorDescuento(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_DISCOUNT_INVALID, detalle);
    }

    private ValidationException errorPerfil(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_TAX_PROFILE_INVALID, detalle);
    }

    private ValidationException errorPago(String detalle) {
        return new ValidationException(FactusErrorCatalog.DOMAIN_FACTUS_VALIDATION_PAYMENT_METHOD_INVALID, detalle);
    }

    // !SECTION
    // SECTION: Estructuras internas

    private record LineaFactura(
            String codigoReferencia,
            String nombre,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            BigDecimal totalBruto,
            List<PerfilImpuestoConfig> perfil) {
    }

    // !SECTION
}
