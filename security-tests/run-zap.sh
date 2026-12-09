#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
exec node run-zap.js "$@"
