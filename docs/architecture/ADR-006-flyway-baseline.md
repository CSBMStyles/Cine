# ADR-006: Migraciones de base de datos con Flyway

- **Estado:** Aceptado
- **Fecha:** 2026-12-06
- **Tarea:** 8.0 — Definir configuración de despliegue y migraciones
- **Decisores:** Cristian Barrera
- **Contexto:** UniCine, Spring Boot 3.5.15, MySQL 8.0, VPS único.

## Contexto

Hasta 7.x el esquema lo generaba Hibernate: `create-drop` en dev, `update` en Docker y `none` en producción. No existía historial de cambios ni una forma reproducible de crear la base desde cero. La suite de tests usa su propio esquema y `dataset.sql`.

La tabla `cliente` no tenía índice sobre `correo`; el login hacía un full scan en `cliente`, `administrador` y `administrador_teatro`. `EXPLAIN` mostraba `type=ALL` y `possible_keys=NULL`.

## Decisión

| Área | Decisión |
|---|---|
| Herramienta | **Flyway 11.7.2** (versión gestionada por Spring Boot) |
| Módulos | `flyway-core` + `flyway-mysql` |
| Ubicación | `negocio/src/main/resources/db/migration` |
| Baseline | `V1__baseline.sql` con las 29 tablas y FKs; `V2__indices_login_listados.sql` con los índices |
| Dev / Docker / Prod | `spring.jpa.hibernate.ddl-auto=validate` |
| Tests | `FLYWAY_ENABLED=false`; conservan su esquema y `dataset.sql` |
| Seeds | `data-dev.sql` solo en dev/docker; producción sin datos demo |
| Rollback | Forward-only: restaurar backup o desplegar una migración correctiva |

### Política de migraciones

- Los nombres siguen `V{n}__snake_case.sql`; una migración aplicada no se edita.
- Cada cambio de esquema se acompaña de su migración y de la anotación JPA equivalente cuando aplique.
- Antes de migrar producción: backup verificado y ventana de mantenimiento.
- No se usa `clean` ni `baseline` automático en producción.
- Una base existente sin `flyway_schema_history` se basela una sola vez después de un backup; el volumen demo de Docker se reinicia.

### Índices incluidos en V2

- `UNIQUE (correo)` en `cliente`, `administrador` y `administrador_teatro`.
- `sesion_refresh (cedula)`.
- `horario (fecha_inicio)`.
- `compra (fecha_compra)` y `compra (cliente_cedula, fecha_compra)`.
- `cupon (fecha_vencimiento)`.
- `UNIQUE (nombre)` en `pelicula`; `UNIQUE (teatro_id, nombre)` en `sala`; `UNIQUE (ciudad_id, direccion)` en `teatro`.
- `pelicula_disposicion (ciudad_id, estado_pelicula, pelicula_id)`.
- `confiteria (categoria)`.
- `comentario (pelicula_id, fecha)`.
- `cupon_cliente (cliente_cedula, estado)`.

## Consecuencias

- El esquema es reproducible desde cero y queda versionado.
- Hibernate ya no crea ni altera tablas en dev/Docker/prod; solo valida.
- El login pasa de `type=ALL` a `type=const` en la prueba con MySQL.
- Los tests no dependen de Flyway y conservan su velocidad; a cambio, su esquema no se valida contra V1.
- Una base existente con datos requiere backup y baseline manual antes de la primera migración.

## Verificación

- `V1__baseline.sql` y `V2__indices_login_listados.sql` aplicados en una base scratch: 29 tablas + `flyway_schema_history`.
- Arranque con `dev` y `ddl-auto=validate` sin errores; `EXPLAIN` del login usa `uk_cliente_correo` con `type=const`.
- Suite completa: 760 tests, 0 fallos, 0 errores, 28 skipped.
