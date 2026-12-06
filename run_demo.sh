#!/bin/sh
# Replays DEMO_INPUT.txt (registrations, obligation, declaration, penalty, assessment, payments,
# refund, clearance - including deliberate invalid entries), then hands the keyboard back to you.
cd "$(dirname "$0")" || exit 1
[ -d bin ] || { mkdir -p bin && javac -d bin $(find src -name '*.java'); }
cat DEMO_INPUT.txt - | java -cp bin com.auca.main.Main
