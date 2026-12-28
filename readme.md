# Proyecto UniCine

Backend REST para la gestión de una cadena de cines: cartelera, teatros, salas, funciones, compras, pagos, confitería, cupones, imágenes y usuarios.

> [!CAUTION]
> Cualquier similitud con una entidad real es coincidencia. El proyecto no está afiliado a ninguna marca o empresa.

---

## Stack

| Tecnología | Versión / uso |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.15 |
| Spring Security + JWT | Resource server HS256, roles y ownership |
| MySQL | 8.0 |
| Gradle | 8.10.1, multi-módulo (`negocio`) |
| Docker + Compose | Entorno reproducible de backend y MySQL |
| ImageKit | CDN y gestión de imágenes |
| Mercado Pago | Checkout Pro, webhook HMAC y conciliación |
| Springdoc | Swagger UI / OpenAPI |
| JUnit 5 | 760 tests en la suite actual |

---

## Inicio rápido con Docker (recomendado)

### Requisitos

- Docker Desktop en macOS/Windows, o Docker Engine + Compose en Linux.
- 4 GB de RAM libre.
- Puertos libres: `8080` (API), `3306` (MySQL solo localhost) y `8081` (Adminer opcional).

> Si no tienes Docker en macOS, instala Docker Desktop desde [docker.com](https://www.docker.com/products/docker-desktop/) o usa Colima. La guía paso a paso está en **Despliegue con Docker (8.x)** de Notion.

### 1. Configurar variables

```bash
cp .env.example .env
chmod 600 .env
```

Completa `.env` con las credenciales reales. **No lo subas al repositorio.**

### 2. Levantar los servicios

```bash
docker compose up --build -d
docker compose logs -f backend
```

### 3. Abrir

| Recurso | URL |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |
| Adminer (opcional) | `docker compose --profile tools up -d adminer` → http://localhost:8081 |

### 4. Comandos frecuentes

```bash
docker compose ps
docker compose logs -f backend
docker compose restart backend
docker compose down        # conserva la base de datos
docker compose down -v     # borra el volumen y reinicia la base
docker compose build --no-cache
docker compose config      # valida la configuración
```

El perfil `docker` aplica las migraciones de Flyway y carga `data-dev.sql` para demo. **No usar ese perfil como producción.**

---

## Base de datos y migraciones

Flyway es la fuente de verdad del esquema. Las migraciones viven en:

```text
negocio/src/main/resources/db/migration
```

- `V1__baseline.sql` crea las 29 tablas y FKs.
- `V2__indices_login_listados.sql` añade los índices de login y listados.
- Una migración nueva se llama `V3__descripcion.sql`, `V4__...` y **no se edita** después de aplicada.
- `dev`, `docker` y `prod` usan `spring.jpa.hibernate.ddl-auto=validate`.
- Los tests desactivan Flyway (`FLYWAY_ENABLED=false`) y conservan su esquema con `dataset.sql`.
- En producción, backup verificado antes de migrar; rollback por restore o migración correctiva.

Si una base existente no tiene `flyway_schema_history`, se basela una vez después de un backup. El volumen demo de Docker se puede reiniciar con `docker compose down -v`.

---

## Configuración

| Variable | Uso |
|---|---|
| `MYSQL_ROOT_PASSWORD` | Password root del contenedor MySQL |
| `MYSQL_PASSWORD` | Password del usuario `unicine_app` |
| `JWT_SECRET` | Firma HS256, mínimo 32 bytes |
| `SPRING_MAIL_*` | SMTP (host, puerto, usuario, password) |
| `IMAGEKIT_*` | Public key, private key y URL endpoint |
| `MERCADOPAGO_*` | Access token, public key y webhook secret |
| `APP_BASE_URL` | URL pública del backend |

Los secretos locales fuera de Docker viven en:

```text
~/.config/unicine/application-secrets.properties
```

Ese archivo tiene permisos `600` y nunca se empaqueta en el JAR.

---

## API

- Swagger UI: `/swagger-ui.html`
- OpenAPI: `/v3/api-docs`
- Health: `/actuator/health`
- Rutas públicas de catálogo: `GET /api/peliculas`, `/api/funciones`, `/api/ciudades`, `/api/teatros`, `/api/salas`, etc.
- Autenticación: `POST /api/auth/registro`, `POST /api/auth/login`, `POST /api/auth/refresh`.

La matriz de permisos por rol está documentada en Notion: **Matriz de permisos por rol (5.2)**.

---

## Frontend Angular

El frontend vive en `frontend/` y **no** es un módulo Gradle. Stack: Angular 22, PrimeNG 22 (licencia Community) y Tailwind 4.

```bash
cd frontend
npm ci
npm start
```

- App: http://localhost:4200
- Proxy `/api` → http://localhost:8080 (`proxy.conf.json`)
- Node: 24.22.3 (`.node-version` / `.nvmrc`)
- Build: `npm run build`
- Lint: `npm run lint`
- Tests: `npm test -- --watch=false`

La clave de PrimeUI Community se pega en `frontend/.env.local` (`PRIMEUI_LICENSE=`) y no se versiona. El detalle del baseline está en `docs/architecture/ADR-005-frontend-baseline.md`.

## Tests

La suite usa una base separada (`unicinep_test`) para no chocar con los datos demo del backend:

```bash
docker compose --profile test up -d mysql-test
set -a; source .env; set +a

SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3307/unicinep_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota' \
SPRING_DATASOURCE_USERNAME=unicine_app \
SPRING_DATASOURCE_PASSWORD="$MYSQL_PASSWORD" \
./gradlew :negocio:test
```

Si necesitas reiniciar la base de tests:

```bash
docker compose --profile test down -v
```

Resultado de referencia: **760 tests / 0 fallos / 0 errores / 28 skipped**.

---

## Desarrollo nativo (opcional)

Solo si quieres ejecutar Gradle fuera de Docker:

1. Instala JDK 21.
2. Levanta MySQL con `docker compose up -d mysql` (ya no hace falta instalar MySQL manualmente).
3. Crea `~/.config/unicine/application-secrets.properties` con la plantilla `negocio/src/main/resources/application-secrets.example.properties`.
4. Ejecuta:

```bash
./gradlew :negocio:bootRun --args='--spring.profiles.active=dev'
```

El perfil `dev` aplica las migraciones de Flyway y carga datos demo.

---

## Estructura

```text
Cine/
├── Dockerfile
├── compose.yaml
├── .dockerignore
├── .env.example
├── build.gradle / settings.gradle
├── frontend/            ← Angular 22 independiente (no módulo Gradle)
├── docs/
│   └── architecture/    ← ADRs
├── negocio/
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/unicine/
│       │   ├── api/controller/     ← 23 controllers REST
│       │   ├── entity/             ← 26 entidades JPA
│       │   ├── repository/         ← 26 repositorios
│       │   ├── service/            ← servicios de negocio
│       │   ├── security/           ← JWT, principal y conversión
│       │   ├── transfer/           ← DTOs, mappers y projections
│       │   └── util/               ← configuración, validación y soporte
│       └── main/resources/
│           ├── application.properties
│           ├── application-dev.properties
│           ├── application-docker.properties
│           ├── application-prod.properties
│           └── data-dev.sql
└── docs/
```

---

## Producción

Antes de desplegar en un VPS:

- Migraciones versionadas (Flyway/Liquibase) y `ddl-auto=none`.
- Reverse proxy con TLS (Caddy/Nginx).
- Escaneo automático de seguridad en CI (`./scripts/security-scan.sh`, ver `docs/security/README.md`).
- Backups programados fuera del servidor.
- Secretos en variables de entorno o gestor de secretos.
- MySQL sin puerto público.
- Healthchecks y reinicio automático.

Guía completa: **Despliegue con Docker (8.x)** en Notion.

---

## Documentación

- Documentación del proyecto: workspace **Documentacion Proyecto Cine**.
- Guía de despliegue: [Despliegue con Docker (8.x)](https://app.notion.com/p/427fe4bf7d90819090c0cb4b44796634).
- Convenciones de código: `SPEC.md`.
- Reglas para agentes: `AGENTS.md`.
- Seguridad automatizada: `docs/security/README.md`.
- Grafo de dependencias: `graphify-out/GRAPH_REPORT.md`.
