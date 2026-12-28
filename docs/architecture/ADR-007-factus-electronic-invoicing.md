# ADR-007: Contrato técnico y credenciales de Factus (3.B.1)

- **Estado:** Aceptado
- **Fecha:** 2026-12-27
- **Tarea:** 3.B.1 — Definir contrato y credenciales del sandbox Factus
- **Requerimiento:** RF-FAC-001 (Propuesto, Should)
- **Decisores:** Cristian Barrera
- **Contexto:** UniCine, backend Spring Boot 3.5.15, MySQL 8.0, VPS único, sin Kafka ni servicios auxiliares.
- **Documentación oficial consultada:** 2026-12-27, API Factus v2.

> Este documento es el baseline de discovery de la integración Factus. No implementa clientes HTTP, entidades ni migraciones; esas tareas corresponden a 3.B.2–3.B.6. Las decisiones fiscales deben validarse con el área contable o legal antes de pasar a producción.

## Alcance

- Confirmar autenticación, ambientes, payload mínimo, límites y estados de Factus API v2.
- Definir el modelo de emisión: síncrono vs post-commit, reintentos e idempotencia.
- Documentar credenciales requeridas, almacenamiento seguro y prerrequisitos externos.
- Registrar fuentes oficiales y preguntas abiertas para 3.B.2–3.B.6.

Fuera de alcance: solicitar o almacenar secretos reales, activar producción, comprar paquetes de documentos, implementar la facturación o modificar el checkout actual.

## Resumen de la API Factus v2

Factus es una plataforma colombiana de facturación electrónica que expone una API HTTP sincrónica contra la DIAN. La API v2 es la única documentación vigente; las rutas `/v1/` no se usan.

### Ambientes

| Ambiente | URL base | Características |
|---|---|---|
| Sandbox compartido | `https://api-sandbox.factus.com.co` | Gratis, ilimitado en pruebas, espejo de producción. Es **público**: otros integradores pueden ver los documentos. `send_email` está deshabilitado. |
| Sandbox privado | `https://api-sandbox.factus.com.co` | Se activa con un paquete comprado; usa datos reales del facturador y no consume documentos del paquete. |
| Producción | `https://api.factus.com.co` | Consume documentos del paquete o bolsa contratada; cada documento validado por la DIAN descuenta cupo. Requiere activación del NIT, certificado digital y rango de numeración DIAN. |

- Las credenciales son **únicas por NIT/facturador** y por ambiente; no hay una credencial de aliado compartida ni un identificador de empresa por request.
- La activación de empresas y la compra de paquetes no tienen API: se gestionan por el panel de aliados o correo. La activación tarda en promedio 24 horas (máximo 3 días hábiles) una vez entregados pago y documentos del NIT.
- Documentos de activación: Cámara de Comercio del representante legal, cédula del representante legal, RUT y rango de numeración autorizado por la DIAN.
- En sandbox solo funcionan los números de identificación de prueba fijos de la DIAN; para datos reales se necesita producción.

Fuentes: [Introducción](https://developers.factus.com.co/), [Sitio Factus](https://www.factus.com.co/), [Preguntas frecuentes](https://developers.factus.com.co/buenas-practicas/preguntas-frecuentes/), [Primeros pasos](https://developers.factus.com.co/buenas-practicas/primeros-pasos/).

### Autenticación

- Esquema OAuth2 con grant `password`.
- Endpoint documentado: `POST https://api-sandbox.factus.com.co/oauth/token` y `POST https://api.factus.com.co/oauth/token` (ver pregunta abierta sobre la ruta bajo `/v2`).
- Body `application/x-www-form-urlencoded` o form-data con:
  - `grant_type=password`
  - `client_id`
  - `client_secret`
  - `username` (correo)
  - `password`
- Respuesta 200: `token_type: Bearer`, `expires_in: 3600`, `access_token`, `refresh_token`.
- El token caduca en 1 hora. La renovación usa `POST /oauth/token` con `grant_type=refresh_token`, `client_id`, `client_secret` y `refresh_token`.
- Todas las peticiones a recursos protegidos llevan `Authorization: Bearer <access_token>`, `Accept: application/json` y `Content-Type: application/json`.

Fuentes: [Introducción a la autenticación](https://developers.factus.com.co/autenticacion/introduccion/), [Autenticación](https://developers.factus.com.co/autenticacion/auth/), [Refresh Token](https://developers.factus.com.co/autenticacion/refresh-token/).

### Endpoints mínimos necesarios (v2)

| Método | Ruta relativa | Uso previsto en UniCine |
|---|---|---|
| `POST` | `/oauth/token` | Obtener y refrescar token. |
| `GET` | `/v2/numbering-ranges` | Consultar rangos de numeración disponibles y obtener `numbering_range_id`. Solo obligatorio si hay más de un rango activo. |
| `POST` | `/v2/bills/validate` | Crear y validar factura electrónica estándar (tipo `01`, operación `10`). |
| `GET` | `/v2/bills/:number` | Consultar estado y `is_validated`. |
| `GET` | `/v2/bills` | Listar/filtrar por `reference_code`, número o estado. Útil para recuperar una factura tras timeout. |
| `GET` | `/v2/bills/:number/download-pdf` | Descargar PDF en Base64 (`pdf_base_64_encoded`). |
| `GET` | `/v2/bills/:number/download-xml/` | Descargar XML en Base64 (`xml_base_64_encoded`). |
| `GET` | `/v2/bills/:number/download-attached-document-xml` | Descargar XML AttachedDocument en Base64. |
| `POST` | `/v2/bills/:number/send-email` | Reenviar factura por correo (body `{"email": "..."}`). |
| `DELETE` | `/v2/bills/destroy/reference/:reference_code` | Eliminar una factura **no validada** (por ejemplo, rechazada) antes de corregir y reintentar. |

No usar webhooks: Factus no ofrece notificaciones push ni página de estado. La validación DIAN es sincrónica dentro de `POST /v2/bills/validate` (promedio ~2.5 segundos para pocos ítems). Para estados pendientes se consulta `GET /v2/bills/:number` o el listado filtrado.

Fuentes: [Referencia de endpoints](https://developers.factus.com.co/endpoints/), [Obtener rangos](https://developers.factus.com.co/rangos-de-numeracion/facturacion/obtener-rangos/), [Crear y validar](https://developers.factus.com.co/facturas/crear-y-validar/), [Ver](https://developers.factus.com.co/facturas/ver/), [Listar](https://developers.factus.com.co/facturas/listar-y-filtrar/), [Descargar PDF](https://developers.factus.com.co/facturas/descargar-pdf/), [Descargar XML](https://developers.factus.com.co/facturas/descargar-xml/), [Descargar AttachedDocument](https://developers.factus.com.co/facturas/descargar-xml-attacheddocument/), [Enviar correo](https://developers.factus.com.co/facturas/enviar-correo/), [Eliminar no validada](https://developers.factus.com.co/facturas/eliminar/).

### Payload mínimo de factura estándar

El body de `POST /v2/bills/validate` es JSON. Para el flujo de UniCine se usan la factura estándar (`document: "01"`, `operation_type: "10"`) y los campos mínimos siguientes:

| Bloque | Campo | Obligatorio | Nota |
|---|---|---|---|
| Raíz | `reference_code` | Sí | Único por factura; base de idempotencia. |
| Raíz | `numbering_range_id` | Condicional | Obligatorio solo si hay más de un rango activo. Guardar el ID para evitar consultas repetidas. |
| Raíz | `document` | No | Default `"01"` (factura electrónica de venta). |
| Raíz | `operation_type` | No | Default `"10"` (estándar). |
| Raíz | `payment_details` | Sí | Array con `payment_form`, `payment_method_code`, `amount`; `due_date` si es crédito (`payment_form: "2"`). La suma de `amount` debe concordar con el total de la factura. |
| Raíz | `send_email` | No | Default `true`; en sandbox está deshabilitado. |
| `customer` | `identification_document_code`, `identification` | Sí | Código DIAN (13 cédula, 31 NIT) y número sin DV ni guion. `dv` opcional para NIT. |
| `customer` | `legal_organization_code` | Sí | `1` persona jurídica, `2` persona natural. |
| `customer` | `company` o `names` | Condicional | `company` obligatorio si organización `1`; `names` obligatorio si organización `2`. |
| `customer` | `tribute_code`, `responsibilities`, `municipality_code`, `address`, `email`, `phone`, `country_code` | No | Códigos desde tablas de referencia DIAN; por defecto `tribute_code` `ZZ` y responsabilidades `["R-99-PN"]`. |
| `items` | `code_reference`, `name`, `quantity`, `price`, `unit_measure_code`, `standard_code`, `taxes` | Sí | Valores numéricos como string con máximo dos decimales. `price` es precio unitario sin impuestos ni descuentos. |
| `items.taxes` | `code`, `rate` | Sí | Ejemplo IVA: `code: "01"`. |
| `items` | `discount_rate` o `discount_amount` | No | Usar uno de los dos, no ambos. |

Los campos opcionales de tipo objeto o array, cuando se envían, exigen todos sus campos internos. El ejemplo oficial mínimo usa `taxes` por ítem; si un ítem está excluido o exento se debe representar según las tablas de referencia y la definición contable.

Ejemplo sintético (sin datos reales):

```json
{
  "reference_code": "UNICINE-COMPRA-123",
  "document": "01",
  "numbering_range_id": 8,
  "operation_type": "10",
  "payment_details": [
    {
      "payment_form": "1",
      "payment_method_code": "42",
      "reference_code": "pago-123",
      "amount": "11900"
    }
  ],
  "customer": {
    "identification_document_code": "13",
    "identification": "1009000011",
    "legal_organization_code": "2",
    "names": "Pepe Rodriguez",
    "email": "pepe@example.com",
    "country_code": "CO",
    "municipality_code": "05001"
  },
  "items": [
    {
      "code_reference": "ENTRADA-FUNCION-1",
      "name": "Entrada función 1",
      "quantity": "1.00",
      "price": "10000.00",
      "unit_measure_code": "94",
      "standard_code": "999",
      "taxes": [
        { "code": "01", "rate": "19.00" }
      ]
    }
  ]
}
```

Este ejemplo es ilustrativo: los códigos fiscales definitivos de entradas, confitería, descuentos y cupones requieren validación contable/legal (ver preguntas abiertas).

Fuentes: [Campos de la factura](https://developers.factus.com.co/facturas/descripcion-de-campos/), [Crear y validar](https://developers.factus.com.co/facturas/crear-y-validar/), [Tablas de referencia](https://developers.factus.com.co/tablas-de-referencia/tablas/), [Guía crear y validar (skill oficial)](https://developers.factus.com.co/skills/facturas-crear-y-validar.md).

### Respuesta, estados y errores

Respuesta exitosa `201 Created`:

- `data.reference_code`, `data.number` (consecutivo oficial), `data.is_validated` (true/false), `data.validated_at`, `data.cufe`.
- `data.errors` con advertencias/errores de reglas DIAN (puede estar vacío; no implica rechazo por sí solo).
- `data.links.qr`, `data.links.public_url`.
- `data.totals` (`gross_amount`, `taxable_amount`, `tax_amount`, `total`, etc.).

Códigos HTTP documentados: `200`, `201`, `204`, `400`, `401`, `402`, `403`, `404`, `409`, `422`, `429`, `500`, `503`.

- `401/403`: token ausente/inválido o sin permisos.
- `409`: conflicto; puede indicar factura pendiente por enviar a la DIAN.
- `422`: errores de validación del payload (campos requeridos/totales incoherentes).
- `429`: límite de 80 solicitudes por minuto por NIT; responde con `Retry-After` y `X-RateLimit-*`.
- `500/503` o timeout: fallo de Factus/DIAN; no significa que la factura no exista.

Reglas de comportamiento oficiales:

- Si se reenvía un `reference_code` ya validado, Factus responde con la factura existente (idempotencia), aunque el payload sea distinto; no es un mecanismo para corregir datos.
- Si hay timeout o queda pendiente, se reintenta con el **mismo** `reference_code` para confirmar el estado; no crear una referencia nueva.
- Si la DIAN la rechaza (`is_validated=false` con errores de rechazo), se debe eliminar la factura no validada con `DELETE /v2/bills/destroy/reference/:reference_code` y reenviarla corregida; el `reference_code` puede reutilizarse tras eliminar.
- La fecha de validación DIAN es la del día de emisión; no se puede retrofechar. En contingencia DIAN se emite documento tipo `03` con resolución de talonario; Factus no reenvía pendientes por su cuenta.
- Factus conserva XML/PDF 5 años mientras se renueven paquetes, pero no hay exportación masiva; UniCine debe conservar su copia o metadatos.
- No hay webhooks; el estado se consulta por API.

Fuentes: [Respuestas del API](https://developers.factus.com.co/respuestas-del-api/), [Límite de request](https://developers.factus.com.co/limite-de-request/), [Crear y validar](https://developers.factus.com.co/facturas/crear-y-validar/), [Preguntas frecuentes (skill oficial)](https://developers.factus.com.co/skills/preguntas-frecuentes-factus.md), [Preguntas frecuentes](https://developers.factus.com.co/buenas-practicas/preguntas-frecuentes/), [Glosario](https://developers.factus.com.co/glosario/).

### Contradicción detectada sobre `409` y facturas pendientes

La página de crear/validar dice que ante `409` ("Se encontró una factura pendiente por enviar a la DIAN") se debe eliminar la factura y crear una nueva. Las preguntas frecuentes dicen que una factura pendiente **nunca** se debe eliminar ni generar una referencia nueva, sino reintentar con el mismo `reference_code` y consultar el estado.

Decisión conservadora para UniCine: no borrar automáticamente por un `409`; primero consultar `GET /v2/bills?filter[reference_code]=...` o `GET /v2/bills/:number` para conocer `is_validated` y los errores. Solo eliminar cuando la factura esté confirmada como no validada/rechazada y se haya decidido corregirla. Confirmar el flujo exacto con soporte Factus y en sandbox (3.B.6).

## Credenciales y configuración

Credenciales necesarias por ambiente:

| Variable propuesta | Descripción | Sensible |
|---|---|---|
| `FACTUS_BASE_URL` | `https://api-sandbox.factus.com.co` o `https://api.factus.com.co` | No |
| `FACTUS_CLIENT_ID` | Client ID OAuth2 de Factus | Sí |
| `FACTUS_CLIENT_SECRET` | Client secret OAuth2 de Factus | Sí |
| `FACTUS_USERNAME` | Usuario/correo del facturador | Sí |
| `FACTUS_PASSWORD` | Contraseña del facturador | Sí |
| `FACTUS_NUMBERING_RANGE_ID` | ID del rango de facturación (opcional si hay un único rango activo) | No |
| `FACTUS_ENABLED` | Activa la integración; por defecto `false` en local/test | No |

Reglas de almacenamiento:

- Los secretos viven fuera de Git: variables de entorno del entorno de despliegue o `~/.config/unicine/application-secrets.properties` (permisos `600`) cargado con `spring.config.import` y `UNICINE_SECRETS_FILE`, siguiendo el patrón ya usado por MySQL, correo, ImageKit y Mercado Pago.
- Nunca escribir credenciales, tokens, refresh tokens ni payloads con datos personales en logs, Swagger, documentación, Notion o commits. En logs se redactan `Authorization`, `access_token`, `refresh_token`, `client_secret` y `password`.
- Sandbox y producción usan credenciales y URL distintas; no debe existir un valor por defecto que apunte a producción.
- En sandbox compartido se usan únicamente datos sintéticos/de prueba; no enviar PII real porque los documentos son visibles para otros integradores.
- El token se mantiene en memoria/cache del adaptador (no se persiste el access token en la base), con margen de renovación antes de los 3600 segundos; el refresh token se solicita solo si es necesario.
- La suite de tests unitarios no llama a Factus: usa dobles HTTP. Las pruebas contra sandbox quedan separadas y opt-in (3.B.6).
- Prerrequisito manual: solicitar credenciales sandbox a Factus (no están en el repositorio). Para producción, contratar paquete, activar el NIT y asociar el rango de numeración DIAN.

## Decisiones de integración

| Área | Decisión |
|---|---|
| Frontera arquitectónica | Adaptador de infraestructura Factus detrás de un puerto propio del dominio (estilo hexágono, coherente con `PagoServicio`); DTOs Factus propios y mapper desde `Compra`; dominio sin imports de Factus. |
| Errores externos | Traducir fallos de Factus a `ExternalServiceException` con catálogo de dominio; no ocultar errores ni revertir compra/pago. |
| Disparador | Escuchar `PagoConfirmadoEvent` (publicado por `PagoServicioImp` dentro de la transacción de confirmación de pago) con `@TransactionalEventListener(phase = AFTER_COMMIT)` y procesamiento asíncrono/reintentable. El checkout y el webhook de Mercado Pago no esperan a Factus ni a la DIAN. |
| Emisión | **Post-commit, asíncrona y reintentable**, no síncrona dentro del webhook de pago. Al confirmarse el pago se persiste la intención de factura (`Factura`) con estado pendiente y `reference_code` estable; un ejecutor asíncrono o job programado la envía. Un barrido programado recupera facturas pendientes y compras pagadas sin factura tras un reinicio/caída. |
| Idempotencia | Una factura por compra con restricción única en base (`compra_codigo`) y `reference_code` único estable (`UNICINE-COMPRA-<compraCodigo>` o UUID persistido antes de la primera llamada). Los reintentos reutilizan el mismo `reference_code`; nunca se crea una segunda factura para la misma compra. |
| Estados propuestos | `PENDIENTE` (intención guardada), `EN_PROCESO`/`PENDIENTE_DIAN` (timeout o `is_validated=false` sin rechazo definitivo), `VALIDADA` (`is_validated=true` + `number`, `cufe`, `validated_at`, links), `RECHAZADA` (rechazo/validación corregible, con detalle), `ERROR_REINTENTABLE` (red/5xx/429/timeout). La máquina exacta se implementa en 3.B.4. |
| Reintentos | Backoff exponencial con jitter y tope de intentos configurable; respetar `Retry-After` en 429; un solo reintento de refresh de token ante 401; `400/422` no se reintentan a ciegas sino que pasan a error/rechazo corregible; `409` se investiga consultando la factura antes de cualquier eliminación; el reenvío manual se expone en 3.B.5. |
| Consulta y documentos | Guardar `number`, `cufe`, estado y vínculo a la compra; PDF/XML/AttachedDocument se descargan por endpoints Factus (Base64) y se decide en 3.B.4/3.B.5 si se cachean en UniCine para no depender de la retención de Factus. |
| Observabilidad | Logs estructurados con `compraCodigo`, `referenceCode`, `intento` y estado, sin secretos; métricas de pendientes/fallidas/edad; timeout HTTP explícito; sin llamadas externas en tests unitarios. |
| Fiscalidad | No se asume tratamiento de IVA ni códigos fiscales: se modela y valida con contador/legal antes de emitir en producción. |

### Modelo fiscal pendiente antes de emitir

El estado actual de UniCine no alcanza para construir el payload fiscal completo:

- `Cliente`/`Persona` solo tienen cédula, nombre, apellido, correo y teléfonos; faltan datos como tipo de documento DIAN, NIT/DV, razón social, dirección, municipio, país, régimen/tributo y responsabilidades fiscales. Se propone modelar los datos fiscales necesarios o una instantánea fiscal por factura en 3.B.2–3.B.4.
- `Compra.valorTotal` es un total calculado con entradas, confitería y descuento de cupón; no discrimina base gravable, IVA, descuentos por ítem ni impuestos. Se requiere definir el desglose fiscal de entradas y confitería, y cómo representar cupones/descuentos en `items`/`allowance_charges`.
- `MedioPago` de UniCine (`NEQUI`, `VISA`, `MASTERCARD`, `DAVIPLATA`, `MERCADOPAGO`, etc.) no tiene mapeo directo a `payment_details.payment_form` / `payment_method_code`; se define en 3.B.3 usando tablas de referencia oficiales.
- Los ítems de la factura no tienen `code_reference`, `unit_measure_code`, `standard_code` ni `taxes` definidos por producto; se definen en 3.B.3 tras validación contable.
- Los campos `municipality_code`, `country_code` y `identification_document_code` deben salir de tablas de referencia oficiales; no inventar códigos.

## Preguntas abiertas y riesgos

1. **Credenciales sandbox:** aún no están disponibles en el repositorio; solicitar credenciales de sandbox a Factus para ejecutar 3.B.6. Bloquea pruebas sandbox, no el diseño ni los dobles HTTP.
2. **Ruta exacta de autenticación:** la página de auth muestra `/oauth/token` sin `/v2`, mientras la referencia de endpoints lista `oauth/token` bajo la base `/v2/`. Verificar con las credenciales sandbox y fijar una sola ruta en el adaptador.
3. **Contradicción 409/pendiente:** crear-y-validar indica eliminar y recrear; preguntas frecuentes indica no eliminar un pendiente y reintentar con la misma referencia. Confirmar con Factus y cubrir con prueba sandbox.
4. **Tratamiento fiscal:** definir con contabilidad/legal la obligación de facturación, IVA/impuestos de entradas y confitería, exenciones/exclusiones, descuentos y cupones, y el tratamiento de consumidor final. Factus no define las obligaciones tributarias del facturador.
5. **Datos fiscales del cliente:** decidir cómo capturar y validar NIT/razón social/dirección/municipio/régimen sin fricción en el checkout y sin romper clientes históricos. El sandbox compartido solo acepta identificaciones de prueba.
6. **Numeración y sucursales:** obtener y guardar `numbering_range_id` por rango activo; definir si UniCine tendrá un único rango o múltiples establecimientos (`establishment`) más adelante.
7. **Retención y almacenamiento:** Factus guarda 5 años sin exportación masiva; definir si UniCine guarda PDF/XML/AttachedDocument propios y cómo se protegen datos personales.
8. **Producción y costos:** paquete/bolsa, certificado digital por NIT, contrato de alianza, activación (24 h–3 días hábiles) y compra de documentos son procesos manuales sin API; no forman parte de 3.B.1.
9. **Correo:** en sandbox `send_email` está deshabilitado; en producción el envío por Factus viene activo por defecto. Definir si UniCine usa el correo de Factus o el propio y cómo se registra el envío.
10. **Notificaciones:** al no existir webhooks, el estado de facturas pendientes requiere polling programado (`GET /v2/bills/:number` o filtro por `reference_code`); dimensionar frecuencia y límite de 80 req/min por NIT.

## Trazabilidad y siguientes tareas

- **RF-FAC-001:** una compra pagada puede generar una factura válida; emisión asíncrona/reintentable; errores de Factus no revierten la compra; factura consultable/reenviable.
- **3.B.2:** cliente OAuth2 con cache de token/refresh, timeouts y configuración externa usando este contrato.
- **3.B.3:** mapper `Compra` → DTOs Factus y validación de payload (incluye modelo fiscal pendiente).
- **3.B.4:** persistencia de `Factura`, listener `PagoConfirmadoEvent` y job de emisión/reintento idempotente.
- **3.B.5:** endpoints autenticados de consulta, descarga y reenvío.
- **3.B.6:** dobles HTTP + pruebas sandbox controladas, reintentos y errores externos.

## Criterios de aceptación de 3.B.1

- [x] Sandbox y producción están diferenciados (URLs, credenciales, activación, consumo y privacidad).
- [x] Credenciales requeridas y almacenamiento seguro están documentados.
- [x] Existe una decisión sobre emisión post-commit, reintento e idempotencia.
- [x] Hay documento técnico con enlaces oficiales y preguntas abiertas registradas.
