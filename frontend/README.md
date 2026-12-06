# UniCine Frontend

Aplicación Angular 22 para consumir la API REST de UniCine.

## Stack

- Angular 22.3.x, TypeScript 6.0, RxJS 7.8
- PrimeNG 22.1.x + `@primeuix/themes` (Aura) + PrimeIcons
- Tailwind CSS 4.x (CSS-first, sin `tailwind.config.js`)
- Vitest + angular-eslint

## Requisitos

- Node 24.22.3 (ver `.node-version` / `.nvmrc`)
- npm 11

## Comandos

```bash
npm ci             # instala y genera environment.local.ts (postinstall)
npm start          # http://localhost:4200, proxy /api -> http://localhost:8080
npm run build      # build de producción
npm run lint
npm test -- --watch=false
npm run env        # regenera la licencia local sin instalar
```

## Entornos

| Archivo | Uso | API |
|---|---|---|
| `src/environments/environment.ts` | desarrollo (`npm start`) | `/api` vía proxy |
| `src/environments/environment.production.ts` | producción (`npm run build`) | `/api` mismo origen |

`apiBaseUrl` es relativo a propósito: ningún servicio hardcodea host. En producción el reverse proxy enruta `/api` al backend.

## Estructura

```text
src/app/
├── core/       # servicios singleton: api, auth, guards, interceptors
├── shared/     # UI reutilizable sin dependencias de features
└── features/   # páginas y rutas lazy por dominio
```

Los servicios de API viven en `core/api/` y consumen `environment.apiBaseUrl`.

## Tema y estilos

- **PrimeNG:** preset Aura personalizado con primario teal en `src/app/core/theme/unicine-preset.ts`.
- **Modo oscuro:** `darkModeSelector: '.app-dark'` y clase `app-dark` en `<html>`; `color-scheme: dark`.
- **Tokens:** `--color-brand` y `--color-brand-contrast` en `styles.css` mapean `--p-primary-color` y `--p-primary-contrast-color`; quedan disponibles como utilidades Tailwind (`bg-brand`, `text-brand`).
- **PrimeFlex no se instala:** Tailwind 4 cubre layout y utilidades; mantener ambos duplicaría responsabilidades.
- **Componente de referencia:** `src/app/shared/ui/page-header/` combina `p-tag` de PrimeNG con utilidades Tailwind y tiene test en Vitest.

## Proxy

`proxy.conf.json` redirige `/api` al backend local. Para producción, el frontend se sirve detrás del mismo origen que la API.

## Licencia PrimeUI

1. Copia `.env.example` a `.env.local`.
2. Pega la clave Community en `PRIMEUI_LICENSE=`.
3. Ejecuta `npm ci`, `npm start` o `npm run build`; el script `scripts/generate-env.mjs` genera `src/environments/environment.local.ts`. `npm run env` lo regenera sin instalar.

`environment.local.ts` solo exporta la licencia; los entornos de desarrollo y producción la importan. `.env.local` y `environment.local.ts` están ignorados por Git. No publiques la clave.

## Baseline

Ver `docs/architecture/ADR-005-frontend-baseline.md` en la raíz del repositorio.
