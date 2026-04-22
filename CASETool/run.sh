#!/bin/bash
# ─── Run Script for CASE Tool ─────────────────────────────────────────────────
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

if [ ! -f CASETool.jar ]; then
  echo "CASETool.jar not found. Building first..."
  bash build.sh
fi

echo "Starting CASE Tool..."
java -jar CASETool.jar
