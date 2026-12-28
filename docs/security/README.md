# Seguridad automatizada

Controles de seguridad que se ejecutan en CI y que se pueden reproducir en local antes de abrir un pull request.

## Controles

| Control | Herramienta | Detecta | Bloquea cuando |
| --- | --- | --- | --- |
| SAST | Semgrep 1.190.0 (`p/java`, `p/owasp-top-ten`, `p/typescript`, `p/secrets`) | Patrones inseguros en backend y frontend | Cualquier hallazgo (`--error`) |
| Secretos | Gitleaks 8.30.1 | Tokens, claves y credenciales en el historial de Git | Secreto confirmado (`--exit-code 1`) |
| SCA backend | OWASP Dependency-Check 13.1.0 | Dependencias Java con CVE conocido | CVSS >= 7 (`failBuildOnCVSS`) |
| SCA frontend | `npm audit` | Dependencias npm vulnerables | Severidad `high` o `critical` |
| Dependencias | Dependabot | Actualizaciones de Gradle, npm y GitHub Actions | No bloquea; abre PRs |

El pipeline vive en `.github/workflows/security.yml` y se ejecuta en `pull_request`, `push` a `main`/`develop` y de forma manual (`workflow_dispatch`).

## Ejecución local

Requisitos:

- Java 21 para Gradle.
- Node/npm para `npm audit`.
- `semgrep` (`pipx install semgrep==1.190.0` o `brew install semgrep`).
- `gitleaks` (`brew install gitleaks`).
- `NVD_API_KEY` recomendado: solicitar en <https://nvd.nist.gov/developers/request-an-api-key>. Sin la clave, la actualización de la base NVD puede tardar mucho.

```bash
# Todos los controles
./scripts/security-scan.sh

# Omitir OWASP Dependency-Check (útil para una verificación rápida)
SKIP_DEPENDENCY_CHECK=1 ./scripts/security-scan.sh
```

Los reportes locales quedan en `build/security/` (Semgrep SARIF y Gitleaks JSON) y en `build/reports/dependency-check/` (HTML y SARIF). En GitHub Actions se publican como artefactos de cada job.

## Configuración en GitHub

1. Crear el secreto `NVD_API_KEY` en **Settings → Secrets and variables → Actions** del repositorio.
2. Activar **Dependabot alerts** y **security updates** en **Settings → Code security and analysis** (el archivo `.github/dependabot.yml` solo configura las actualizaciones de versión).
3. Mantener la rama `develop`/`main` protegida y exigir los cuatro jobs de `security` antes de mergear.

## Estado conocido

- `npm audit` reporta 7 vulnerabilidades moderadas en dependencias de desarrollo de la cadena `typescript-eslint@8.72.2`; el umbral de CI es `high`, así que no bloquean. Actualizar cuando Angular ESLint publique una versión compatible.
- Dependency-Check suprime temporalmente `CVE-2026-144292` y `CVE-2026-140391` (DOMPurify 3.4.17 embebido en `swagger-ui` 5.36.0, última versión disponible) hasta el 2027-02-28 mediante `config/dependency-check-suppressions.xml`. Swagger UI está deshabilitado en producción y su uso de DOMPurify no activa `SAFE_FOR_TEMPLATES`; retirar la supresión al publicar un `swagger-ui` con DOMPurify ≥ 3.5.0.
- Spring Boot DevTools se retiró de las dependencias para evitar el falso positivo de CPE `CVE-2022-31691` (afecta a Spring Tools/IDE, no a DevTools) y porque no se usa en producción.
- Gitleaks ignora la clave fija de prueba de `JwtServicioTest` mediante `.gitleaks.toml`; no es un secreto real.
- `.agents/` (scripts de skills de terceros) y `.github/workflows/opencode.yml` (acción `@latest` preexistente) quedan excluidos del SAST en `.semgrepignore`.
- La revisión manual de código sigue en `security-review`; estos controles la complementan, no la reemplazan.

## Tareas planificadas

En Notion, base **Tareas Proyecto Cine**:

- [8.6. Añadir DAST con OWASP ZAP contra staging](https://app.notion.com/p/442fe4bf7d90810abe97cdb89675efc8)
- [8.7. Endurecer cabeceras HTTP y CSP en producción](https://app.notion.com/p/442fe4bf7d90813c98c3df1243e90158)
- [8.8. Añadir rate limiting y bloqueo de fuerza bruta en login](https://app.notion.com/p/442fe4bf7d908177ac48da58766c4c0a)
- [8.9. Evaluar migración del refresh token a cookie HttpOnly](https://app.notion.com/p/442fe4bf7d908115a1a6f326cd0362d4)
- [8.10. Publicar política de privacidad y tratamiento de datos (Ley 1581)](https://app.notion.com/p/442fe4bf7d9081e38f71ead5d2b3ef63)
- [8.11. Definir alcance y contratar pentest externo pre-salida](https://app.notion.com/p/442fe4bf7d9081adb40bcce8947069af)
