#!/bin/sh
# Compile and run the Tax Administration Management System (needs a JDK: javac + java).
cd "$(dirname "$0")" || exit 1
mkdir -p bin
javac -d bin $(find src -name '*.java') && java -cp bin com.auca.main.Main
