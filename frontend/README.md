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
npm ci
npm start          # http://localhost:4200, proxy /api -> http://localhost:8080
npm run build
npm run lint
npm test -- --watch=false
```

## Proxy

`proxy.conf.json` redirige `/api` al backend local. Para producción, el frontend se sirve detrás del mismo origen que la API.

## Licencia PrimeUI

1. Copia `.env.example` a `.env.local`.
2. Pega la clave Community en `PRIMEUI_LICENSE=`.
3. Ejecuta `npm start` o `npm run build`; el script `scripts/generate-env.mjs` genera `src/environments/environment.local.ts`.

`.env.local` y `environment.local.ts` están ignorados por Git. No publiques la clave.

## Baseline

Ver `docs/architecture/ADR-005-frontend-baseline.md` en la raíz del repositorio.
