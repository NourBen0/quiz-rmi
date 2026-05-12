#!/bin/bash
# build.sh
set -e
echo "🛠  Compilation du projet Quiz RMI..."
mkdir -p out
find src -name "*.java" > /tmp/sources.txt
javac -d out @/tmp/sources.txt
echo "✅ Compilation réussie → out/"