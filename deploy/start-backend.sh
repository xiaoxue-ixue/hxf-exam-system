#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$APP_DIR"

: "${EXAM_DB_PASSWORD:?请先设置 EXAM_DB_PASSWORD}"
: "${EXAM_JWT_SECRET:?请先设置 EXAM_JWT_SECRET（至少 32 字节）}"

mkdir -p logs
exec java -jar exam-backend.jar \
  --spring.config.additional-location=file:./config/ \
  --spring.profiles.active=prod \
  "$@"
