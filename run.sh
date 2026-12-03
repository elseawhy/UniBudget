#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

mkdir -p bin

echo "Compiling UniBudget..."
javac -cp "lib/*" -d bin $(find src -name "*.java")

echo "Launching UniBudget..."
java -cp "bin:lib/*" com.unibudget.Main
