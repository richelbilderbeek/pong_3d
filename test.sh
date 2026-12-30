#!/bin/bash
#
# Build and test the game and measure the code coverage.
# Fails if a test fails, or if the code coverage is below 100%.
#
# Needs, on Debian and Ubuntu:
#
#   sudo apt install default-jdk gcc junit4 libgl1 libjacoco-java xauth xvfb
#   ./download_processing.sh
#   ./download_minim.sh
#
# Usage, from the project root:
#
#   ./test.sh
set -e

./build.sh

# The version for the machine, with an Arduino, must build too.
# Reading bytes from the Arduino is the only code that the tests do not run
mkdir -p build/machine/pong_3d
sed 's/standalone = true/standalone = false/' pong_3d.pde > build/machine/pong_3d/pong_3d.pde
grep --quiet 'standalone = false' build/machine/pong_3d/pong_3d.pde
./processing-4.3/processing-java --sketch="${PWD}/build/machine/pong_3d" --output="${PWD}/build/machine/classes" --force --build

jars=/usr/share/java
libraries="build/core.jar:build/gluegen-rt.jar:build/jogl-all.jar:build/serial.jar:build/jssc.jar"
libraries="${libraries}:build/jl1.0.1.jar:build/jsminim.jar:build/minim.jar:build/mp3spi1.9.5.jar:build/tritonus_aos.jar:build/tritonus_share.jar"
libraries="${libraries}:${jars}/junit4.jar:${jars}/hamcrest.jar"
jacoco="${jars}/org.jacoco.core.jar:${jars}/asm.jar:${jars}/asm-commons.jar:${jars}/asm-tree.jar"

mkdir -p build/tests
javac -Xlint:all -d build/tests -cp "build/classes:${libraries}:${jacoco}" tests/*.java

# There may be no graphics card
gcc -Wall -Wextra -Werror -shared -fPIC -o build/software_opengl.so tests/software_opengl.c -ldl

# The agent measures which code is run
(cd build/tests && jar --extract --file "${jars}/org.jacoco.agent.jar" jacocoagent.jar)
xvfb-run --auto-servernum --server-args="-screen 0 1280x800x24" \
  env LD_PRELOAD="${PWD}/build/software_opengl.so" \
  java "-javaagent:build/tests/jacocoagent.jar=destfile=build/jacoco.exec,includes=pong_3d:pong_3d\$Ball" \
  -Djava.library.path=build/lib \
  -cp "build/tests:build/pong_3d.jar:${libraries}:${jacoco}" \
  org.junit.runner.JUnitCore pong_3d_test

java -cp "build/tests:${jacoco}" coverage_report \
  build/jacoco.exec build/classes \
  build/classes/source/pong_3d.java pong_3d.pde build/lcov.info
