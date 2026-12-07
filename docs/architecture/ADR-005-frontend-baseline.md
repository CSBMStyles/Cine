# ADR-005: Baseline del frontend Angular

- **Estado:** Aceptado
- **Fecha:** 2026-11-29
- **Tarea:** 7.0 — Definir baseline Angular y contrato de integración
- **Decisores:** Cristian Barrera
- **Contexto:** proyecto personal UniCine, backend Spring Boot 3.5.15, API REST con JWT y MySQL 8.0.

## Contexto

El repositorio contiene solo el módulo Gradle `negocio`. No existe `package.json`, `angular.json` ni código TypeScript. El frontend debe consumir la API de UniCine sin acoplarse al ciclo de compilación Java y sin repetir DTOs a mano.

La licencia **PrimeUI Community** está activa: 4 asientos, válida hasta 2027-11-29. Eso desbloquea PrimeNG 22, que ya no se distribuye bajo MIT.

## Decisión

| Área | Decisión |
|---|---|
| Framework | **Angular 22.3.x** (última estable) |
| Runtime | **Node 24.22.3** (Angular 22 exige `^22.22.3 || ^24.15.0 || >=26`) |
| Package manager | **npm** (incluido con Node; lockfile `package-lock.json`) |
| Lenguaje | TypeScript 6.0.x, RxJS 7.8.x |
| UI | **PrimeNG 22.1.x** + `@primeuix/themes` (Aura) + `primeicons` |
| Estilos | **Tailwind CSS 4.3.x**, configuración CSS-first; **PrimeFlex descartado** |
| Estado | Signals + `resource()`; **Signal Forms** para formularios nuevos |
| HTTP | `provideHttpClient` + interceptores de autenticación y errores |
| Routing | Rutas standalone, lazy loading y guards por rol |
| Tests | Vitest para unitarios; Playwright para E2E |
| Ubicación | Carpeta **`frontend/`** independiente, fuera de `settings.gradle` |
| Licencia | PrimeUI Community, 4 asientos, renovación 2027-11-29 |

### Por qué no un módulo Gradle `front`

El frontend tiene su propio ciclo de vida (`npm`, Angular CLI, bundler y tests). Incluirlo como submódulo Gradle obligaría a mezclar dos toolchains y a compilar Node dentro de Gradle. Se mantiene separado y se integra en CI con comandos explícitos (`npm ci`, `npm run build`, `npm test`). El prototipo de 7.0 se creó en `frontend/`; la tarea **7.1** formaliza entornos, estructura y contrato sobre ese workspace.

## Contrato de integración

### Base URL y proxy

- Desarrollo: Angular corre en `http://localhost:4200` y usa `proxy.conf.json` para `/api` → `http://localhost:8080`.
- Producción: mismo origen detrás de Caddy/Nginx; el frontend llama a `/api` sin host hardcodeado.
- CORS: solo si frontend y backend quedan en orígenes distintos; permitir el origen exacto, nunca `*` con credenciales.

### Entornos

| Archivo | Uso | `production` | `apiBaseUrl` |
|---|---|---|---|
| `environment.ts` | desarrollo | `false` | `/api` |
| `environment.production.ts` | build de producción | `true` | `/api` |

`angular.json` reemplaza `environment.ts` por `environment.production.ts` en la configuración de producción. Ambos importan la licencia PrimeUI desde `environment.local.ts`, generado por `scripts/generate-env.mjs` e ignorado por Git. Sin `.env.local` el build funciona con licencia vacía.

### Tema y estilos

- Preset Aura con primario teal en `src/app/core/theme/unicine-preset.ts`, aplicado desde `providePrimeNG`.
- Modo oscuro por clase: `darkModeSelector: '.app-dark'` y `class="app-dark"` en `<html>`; `color-scheme: dark`.
- Puente de tokens en `styles.css`: `--color-brand` y `--color-brand-contrast` referencian `--p-primary-color` y `--p-primary-contrast-color`, por lo que `bg-brand` y `text-brand` siguen al tema de PrimeNG.
- PrimeFlex no se instala: Tailwind 4 cubre layout y utilidades; dos sistemas de clases solapados encarecen el mantenimiento.
- Componente de referencia: `src/app/shared/ui/page-header/` (`p-tag` + Tailwind) con test en Vitest.

### Errores

El backend devuelve `ApiError`:

```json
{
  "timestamp": "2026-11-29T10:15:30",
  "status": 404,
  "error": "Not Found",
  "code": "DOMAIN_USER_ENTITY_ADMIN_NOT_FOUND",
  "message": "El administrador no existe",
  "path": "/api/administradores/123",
  "details": [{ "field": "correo", "message": "..." }]
}
```

El interceptor debe:

- `401`: intentar refresh una sola vez; si falla, limpiar sesión y redirigir a login.
- `403`: mostrar estado “sin permisos”, sin reintentar.
- `400` con `details`: mapear `field` a controles del formulario.
- Errores de red/5xx: mensaje genérico y opción de reintentar.

### Autenticación

- `POST /api/auth/login` devuelve `accessToken` y `refreshToken`.
- Access token en memoria (signal); refresh token en almacenamiento de sesión, nunca en `localStorage`.
- Renovación con `POST /api/auth/refresh`; logout con `POST /api/auth/logout`.
- Guards por rol: `ROLE_CLIENTE`, `ROLE_ADMINISTRADOR`, `ROLE_ADMINISTRADOR_TEATRO`.
- **Deuda:** evaluar mover el refresh token a cookie `HttpOnly` en una tarea posterior; requiere cambio de backend.

### Fechas y montos

- El backend usa `LocalDateTime` sin zona; el frontend lo interpreta como `America/Bogota`.
- Mostrar fechas con `Intl.DateTimeFormat('es-CO', { timeZone: 'America/Bogota' })`.
- Montos en COP con `Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 })`.
- Los formularios envían ISO-8601; no enviar fechas formateadas localmente.

### Modelos y paginación

- Generar tipos desde `/v3/api-docs` con `openapi-typescript`; salida en `src/app/core/api/schema.d.ts`. No duplicar DTOs manualmente.
- Listados: `page` (base 0), `size` (máximo 100), `sort` y `direction`; el backend devuelve un `PageResponse<T>` con `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last` y `sort`.
- `sort` se valida contra una lista blanca por recurso; un campo no permitido responde 400, no 500.
- Filtros opcionales y paginación se combinan en la misma consulta; no se pagina en memoria.
- IDs numéricos; códigos de dominio como strings.

## Estructura

```text
frontend/
├── src/app/
│   ├── core/          # api, auth, guards, interceptors
│   ├── shared/        # ui, pipes, directivas
│   └── features/      # auth, cartelera, compras, admin
├── src/environments/  # environment.ts, environment.production.ts y environment.local.ts
├── proxy.conf.json
├── .node-version
├── .nvmrc
└── package.json
```

Las carpetas `shared/` y `features/` se crean en 7.1 con marcadores; el código real llega en 7.3–7.7. `core/api/` ya contiene `CiudadesService`.

## Comandos

```bash
# Node 24.22.3 (Homebrew keg-only)
export PATH="/opt/homebrew/opt/node@24/bin:$PATH"

npm ci
npm start -- --proxy-config proxy.conf.json
npm run build
npm test -- --watch=false
npm run lint
```

## Consecuencias

- **Positivas:** Angular 22 + PrimeNG 22 + Tailwind 4 es un stack moderno y cubierto por la licencia Community; tipos generados desde OpenAPI; workspace independiente y reproducible.
- **Costos:** Node 24.15+ obligatorio; la licencia Community tiene 4 asientos y vence en 2027; PrimeNG 22 es comercial; Tailwind 4 no usa `tailwind.config.js`.
- **Riesgos:** la clave de licencia no debe quedar en un repositorio público; el refresh token en sesión es una deuda de seguridad; la fecha sin zona del backend debe congelarse en el contrato.

## Alternativas descartadas

- **Angular 21 + PrimeNG 21 MIT:** gratis, pero Angular 21 está en LTS y PrimeNG 21 está congelado; no se justifica teniendo Community.
- **Angular 22 + Angular Material:** buena opción libre, pero cambia la tarea 7.2 y pierde componentes avanzados de PrimeNG.
- **React/Vue:** descarta el roadmap y las skills Angular del proyecto.

## Validación (prototipo mínimo)

Workspace creado en `frontend/` con Angular CLI 22.3.0 y Node 24.22.3:

- `ng build` de producción: OK.
- `ng lint`: OK.
- Vitest: 2/2 tests.
- `ng serve --proxy-config proxy.conf.json`: `GET /api/ciudades` responde 200 con las 5 ciudades demo.
- Tailwind 4 con `@import 'tailwindcss'` y PrimeNG 22 con tema Aura; el prototipo usa un `p-button`.
- Playwright: la app carga sin errores; el botón “Probar API” muestra Armenia, Pereira, Cali, Bogotá y Choco. Único warning: `PrimeUI license is not configured`.
- La clave PrimeUI Community se pega en `frontend/.env.local` (`PRIMEUI_LICENSE=`); `scripts/generate-env.mjs` genera `src/environments/environment.local.ts` y `app.config.ts` la consume. Ambos archivos locales están ignorados por Git.

## Referencias

- `https://angular.dev/reference/versions`
- `https://primeng.org/installation`
- `https://primeui.dev/pricing`
- Tarea Notion 7.0 y 7.1.
