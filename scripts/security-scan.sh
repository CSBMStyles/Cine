#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REPORT_DIR="$ROOT_DIR/build/security"
mkdir -p "$REPORT_DIR"

cd "$ROOT_DIR"

echo "==> Semgrep (SAST)"
if ! command -v semgrep >/dev/null 2>&1; then
  echo "Falta semgrep. Instala con: pipx install semgrep==1.190.0 (o brew install semgrep)." >&2
  exit 1
fi
semgrep scan \
  --metrics=off \
  --config p/java \
  --config p/owasp-top-ten \
  --config p/typescript \
  --config p/secrets \
  --exclude frontend/node_modules \
  --exclude frontend/dist \
  --exclude build \
  --exclude graphify-out \
  --sarif \
  --output "$REPORT_DIR/semgrep.sarif" \
  --error

echo "==> Gitleaks (secretos)"
if ! command -v gitleaks >/dev/null 2>&1; then
  echo "Falta gitleaks. Instala con: brew install gitleaks." >&2
  exit 1
fi
gitleaks git --config .gitleaks.toml --redact --no-banner \
  --report-format json \
  --report-path "$REPORT_DIR/gitleaks.json" \
  --exit-code 1 .

echo "==> npm audit (frontend)"
npm --prefix frontend audit --package-lock-only --audit-level=high

if [[ "${SKIP_DEPENDENCY_CHECK:-0}" == "1" ]]; then
  echo "==> OWASP Dependency-Check omitido (SKIP_DEPENDENCY_CHECK=1)"
else
  echo "==> OWASP Dependency-Check (SCA)"
  ./gradlew :negocio:dependencyCheckAnalyze --no-daemon --console=plain
fi

echo "OK: controles de seguridad completados"
