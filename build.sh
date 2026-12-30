#!/bin/bash
#
# Build the game, in the folder 'build'.
# Needs a JDK, Processing and Minim:
# run './download_processing.sh' and './download_minim.sh' first
#
# Usage, from the project root:
#
#   ./build.sh
#   java -Djava.library.path=build/lib -cp "build/*" pong_3d
set -e

for folder in processing-4.3 minim
do
  if [ ! -e "${folder}" ]
  then
    echo "Folder '${folder}' not found, run './download_processing.sh' and './download_minim.sh' first"
    exit 1
  fi
done

# Processing needs the sketch in a folder with the same name.
# Only use the music that the game plays
rm -rf build
mkdir -p build/sketch/pong_3d/data build/lib
cp pong_3d.pde build/sketch/pong_3d/
cp data/EddiesTwister.mp3 build/sketch/pong_3d/data/
./processing-4.3/processing-java --sketch="${PWD}/build/sketch/pong_3d" --output="${PWD}/build/classes" --force --build

# The libraries for Processing, 3D graphics, sound and the Arduino
core=processing-4.3/core/library
cp "${core}/core.jar" "${core}/gluegen-rt.jar" "${core}/jogl-all.jar" minim/library/*.jar \
  processing-4.3/modes/java/libraries/serial/library/*.jar build/
for library in gluegen_rt jogl_desktop nativewindow_awt nativewindow_x11 newt_head
do
  install -m 644 "${core}/linux-amd64/lib${library}.so" build/lib/
done
jar --create --file build/pong_3d.jar --main-class pong_3d \
  -C build/classes pong_3d.class -C build/classes "pong_3d\$Ball.class" -C build/sketch/pong_3d data
