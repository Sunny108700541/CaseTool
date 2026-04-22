#!/bin/bash
# ─── Build Script for CASE Tool ───────────────────────────────────────────────
set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== CASE Tool Build Script ==="
echo ""

# Check Java
if ! command -v javac &>/dev/null; then
  echo "ERROR: javac not found. Please install JDK 17 or later."
  echo "  Ubuntu/Debian: sudo apt install openjdk-21-jdk"
  echo "  macOS:         brew install openjdk@21"
  exit 1
fi

JAVA_VER=$(javac -version 2>&1 | awk '{print $2}' | cut -d. -f1)
echo "Java version: $JAVA_VER"
if [ "$JAVA_VER" -lt 17 ]; then
  echo "ERROR: JDK 17+ required. Found: $JAVA_VER"
  exit 1
fi

# Compile
mkdir -p out
find src -name "*.java" > sources.txt
echo "Compiling sources..."
javac -cp lib/gson-2.10.1.jar -d out @sources.txt
echo "Compilation successful."

# Create JAR
mkdir -p out/META-INF
cat > out/META-INF/MANIFEST.MF << EOF
Manifest-Version: 1.0
Main-Class: com.casetool.view.DiagramApp
Class-Path: lib/gson-2.10.1.jar
EOF

jar cfm CASETool.jar out/META-INF/MANIFEST.MF -C out .
echo "JAR created: CASETool.jar"
echo ""
echo "=== Build complete! Run with: ./run.sh ==="
