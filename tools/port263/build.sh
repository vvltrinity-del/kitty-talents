#!/bin/sh
# Compile the 26.3 port and summarise errors per file.
cd "$(dirname "$0")/../.."
export JAVA_HOME="C:/Users/VivianV/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2"
./gradlew compileJava --no-configuration-cache -q > build/port.log 2>&1
echo "exit=$? errors=$(grep -c ': error:' build/port.log)"
grep -oE "kittytalents.[^:]+\.java:[0-9]+: error" build/port.log | sed -E 's/:[0-9]+: error//; s/.*kittytalents.//' | sort | uniq -c | sort -rn | head -${1:-40}
