#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
rm -rf out; mkdir -p out
javac -encoding UTF-8 --release 11 -Xlint:-options -d out src/app/myluxcar/lyrics/*.java test/LrcTest.java
java -Dfile.encoding=UTF-8 -cp out LrcTest
