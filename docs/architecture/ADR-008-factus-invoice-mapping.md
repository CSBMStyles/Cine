# ADR-008: Mapeo fiscal de Compra a payload Factus (3.B.3)

- **Estado:** Aceptado
- **Fecha:** 2026-12-28
- **Tarea:** 3.B.3 — Mapear compra a DTOs Factus y validar payload
- **Dependencia:** 3.B.3-A — Política de precios finales con impuestos incluidos
- **Requerimiento:** RF-FAC-001 (Propuesto, Should)
- **Contexto:** UniCine, Spring Boot 4.2.1, Java 21, Factus API v2.

## Alcance

Construir el contrato JSON de factura electrónica a partir de una `Compra` persistida y validarlo antes de llamar a Factus. No persiste la factura, no escucha pagos y no llama al proveedor; eso corresponde a 3.B.4.

## Decisión aprobada

Los precios de entradas y confitería son **precios finales al público con impuestos incluidos**. El mapper desglosa la base gravable y los impuestos desde el precio cobrado y valida que la suma de líneas menos descuento coincida con `Compra.valorTotal` antes de devolver el payload.

### Tratamiento fiscal por línea

| Concepto | Tratamiento | Evidencia |
|---|---|---|
| Entradas a cine | Excluidas de IVA; sin IVA ni INC. Factus recibe `taxes: [{"is_excluded": true}]`. | ET art. 476 num. 18; DIAN Concepto 17680 de 2026; Ley 2646 de 2026 no cambió la exclusión. |
| Confitería en cine | INC 8% (código Factus `04`), excluida de IVA. Aplica a preparados, empacados y combos; incluye bebidas como el agua. Si hay franquicia, IVA 19%. | DIAN Concepto 10492 de 2026; ET art. 512-1. |
| Bebidas ultraprocesadas azucaradas (IBUA) | Tarifa por cada 100 ml según azúcar añadido (Ley 2646 de 2026, art. 61). Responsable: productor o importador, no el cine. El agua sin azúcares añadidos no paga este impuesto. | Ley 2646 de 2026; ET arts. 513-1 a 513-5. |
| ICUI | Responsable: productor o importador. No se discrimina en la factura de venta al consumidor del cine. | Ley 2277 de 2022; tablas Factus (código `35`). |

La decisión fiscal definitiva debe validarse con contador o área legal antes de producción. Los precios actuales de prueba son ficticios y se revisan en la tarea 3.B.3-A.

## Diseño técnico

### DTOs externos

En `com.unicine.service.factus.dto`:

- `FactusBillRequest`: cabecera y bloques `customer`, `items` y `payment_details`.
- `FactusCustomer`: identificación, tipo de persona, nombres y campos opcionales preparados para NIT/razón social (`dv`, `company`, `tribute_code`, `responsibilities`, `address`, `municipality_code`).
- `FactusItem`, `FactusTax`, `FactusPaymentDetail`.

Los DTOs usan `@JsonInclude(NON_NULL)`, no exponen entidades JPA ni campos sensibles, y los importes/cantidades se serializan como texto con dos decimales.

### Configuración externa

`FactusFacturacionConfig` (`factus.facturacion.*`) define:

- `impuestos`: lista de perfiles por `tipo`; cada entrada es un impuesto. Para confitería se busca primero `confiteria_<categoria>` y luego `confiteria`.
- `metodos-pago`: mapeo `MedioPago` (nombre del enum) a código DIAN/Factus.
- `enviar-correo`: se traduce a `send_email`.

Valores por defecto en `application.properties`:

```properties
factus.facturacion.impuestos[0].tipo = entrada
factus.facturacion.impuestos[0].excluido = true

factus.facturacion.impuestos[1].tipo = confiteria
factus.facturacion.impuestos[1].codigo = 04
factus.facturacion.impuestos[1].tarifa = 8.00
factus.facturacion.impuestos[1].excluido = false

factus.facturacion.metodos-pago.NEQUI = 47
factus.facturacion.metodos-pago.DAVIPLATA = 47
factus.facturacion.metodos-pago.VISA = 48
factus.facturacion.metodos-pago.MASTERCARD = 48
factus.facturacion.metodos-pago.MERCADOPAGO = ZZZ
```

Una entrada `excluido = true` no requiere código ni tarifa. Si falta el perfil de una línea, el mapper rechaza el payload.

### Reglas del mapper

1. **Referencia:** `UNICINE-COMPRA-<codigoCompra>`, `document = "01"`, `operation_type = "10"`, `numbering_range_id` desde `FACTUS_NUMBERING_RANGE_ID` si existe; `send_email` desde configuración.
2. **Cliente:** persona natural con cédula (`13`, organización `2`), nombres, correo, primer teléfono y país `CO`. El mapeo queda aislado para agregar persona jurídica/NIT sin cambiar el DTO.
3. **Líneas:** una por `Entrada` (cantidad `1.00`) y una por `CompraConfiteria` (cantidad = unidades). `unit_measure_code = "94"` y `standard_code = "999"`.
4. **Precio con impuesto incluido:** con tasa `r`, el precio unitario base se calcula como `precio_final / (1 + r/100)` redondeado hacia arriba a dos decimales para no perder centavos. Para cada línea el mapper busca la base en centavos tal que `base + impuestos = neto`; cada impuesto se calcula por separado con redondeo bancario (`HALF_EVEN`). Si el precio unitario por cantidad no alcanza la base, se ajusta al centavo superior.
5. **Descuento del cupón:** se calcula sobre el subtotal y se distribuye proporcionalmente por línea con el método del mayor residuo (en centavos). El mapper envía `discount_amount` por línea (nunca `discount_rate` y `discount_amount` juntos). El ajuste de redondeo de centavos también se absorbe en `discount_amount`. La suma de líneas netas debe ser igual a `Compra.valorTotal`.
6. **Pago:** `payment_form = "1"` (contado), código configurado para `Compra.medioPago` y `amount` igual al total validado.
7. **Validaciones antes de llamar a Factus:** compra con código y vigente, cliente válido, al menos una línea, precios y cantidades positivos, perfil de impuesto existente y válido, cupón entre 0 y 100, total exacto y medio de pago configurado. Cualquier fallo lanza `ValidationException` con código `DOMAIN_FACTUS_VALIDATION_*`; no hay llamadas de red.

## Fuentes consultadas

- DIAN Concepto 10492 de 2026: <https://normograma.dian.gov.co/dian/compilacion/docs/oficio_dian_10492_2026.htm>
- DIAN Concepto 17680 de 2026: <https://normograma.dian.gov.co/dian/compilacion/docs/oficio_dian_17680_2026.htm>
- Ley 2646 de 2026 y análisis del Estatuto Tributario: <https://estatuto.co/reforma>
- Factus API v2, descripción de campos: <https://developers.factus.com.co/facturas/descripcion-de-campos/>
- Factus API v2, ejemplo de impuesto excluido: <https://developers.factus.com.co/facturas/ejemplos/estandar-impuesto-excluido/>
- Factus API v2, tablas de referencia: <https://developers.factus.com.co/tablas-de-referencia/tablas/>
- Factus API v2, preguntas frecuentes (redondeo e impuestos): <https://developers.factus.com.co/skills/preguntas-frecuentes-factus.md>

## Verificación

```bash
./gradlew :negocio:test --tests "com.unicine.test.service.factus.FactusFacturaMapperTest" \
  --tests "com.unicine.test.service.factus.FactusFacturacionConfigTest"
```

## Fuera de alcance

- Persistir `Factura`, escuchar `PagoConfirmadoEvent` o enviar el payload a Factus (3.B.4).
- Endpoints de consulta, descarga o reenvío (3.B.5).
- Agregar campos NIT/razón social/dirección/municipio a `Cliente`.
- Cambiar el cálculo de totales del checkout.
