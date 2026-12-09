#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
suite="${1:-all}"
case "$suite" in all|functional|security) ;; *) echo 'Suite invalida' >&2; exit 2;; esac
if [[ "$suite" != security ]]; then
  for key in ESHOP_CUSTOMER_PASSWORD ESHOP_MANAGER_PASSWORD ESHOP_EMPLOYEE_PASSWORD; do
    if [[ -z "${!key:-}" ]]; then
      [[ -t 0 ]] || { echo "Falta $key" >&2; exit 2; }
      read -r -s -p "Contrasena de prueba para $key: " value; echo
      export "$key=$value"; unset value
    fi
  done
fi
exec node run-tests.js "$suite"
