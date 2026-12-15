#!/usr/bin/env bash
# Build + run without Maven.  Usage:  JAVAFX_LIB=/path/to/javafx-sdk/lib ./run.sh [test]
set -e
cd "$(dirname "$0")"
: "${JAVAFX_LIB:?Set JAVAFX_LIB to the lib folder of your JavaFX SDK}"
rm -rf build && mkdir -p build
javac -encoding UTF-8 -cp "$JAVAFX_LIB/*" -d build $(find src/main/java -name "*.java")
cp -r src/main/resources/* build/
if [ "$1" = "test" ]; then
  javac -encoding UTF-8 -cp build -d build src/test/java/pk/edu/cui/wah/studyhub/SelfTest.java
  java -cp build pk.edu.cui.wah.studyhub.SelfTest
else
  java -cp "build:$JAVAFX_LIB/*" pk.edu.cui.wah.studyhub.app.Launcher
fi
