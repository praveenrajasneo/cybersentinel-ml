#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p build/classes
find src/main/java src/test/java -name '*.java' > build/sources.txt
javac --release 21 -encoding UTF-8 -d build/classes @build/sources.txt
command="${1:-evaluate}"
if [ "$#" -gt 0 ]; then shift; fi
if [ "$command" = test ]; then
  java -cp build/classes io.github.praveenrajasneo.cybersentinel.TestSuite "$PWD"
else
  java -cp build/classes io.github.praveenrajasneo.cybersentinel.Main "$command" "$@"
fi
