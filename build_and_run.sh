#!/usr/bin/env bash

set -e

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

echo "=============================================================================="
echo "  MediChain: Smart Pharmaceutical Inventory & Redistribution System"
echo "  Compiling Java source files to bin/..."
echo "=============================================================================="

mkdir -p bin data

SOURCES=$(find src -name "*.java")

javac -cp "lib/*" -d bin -encoding UTF-8 $SOURCES

echo "[OK] Compilation successful."
echo "=============================================================================="
echo "  Launching MediChain Console Application (Main)..."
echo "=============================================================================="

java -cp "bin:lib/*" com.medichain.main.Main
