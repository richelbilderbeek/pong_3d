#!/bin/bash
#
# Download the sound library Minim, to the folder 'minim',
# and install it for Processing
#
# Usage, from the project root:
#
#   ./download_minim.sh
set -e

# The latest version in December 2026
commit=e294e2881a20340603ee0156cb9188c15b5915c2

if [ ! -e minim ]
then
  mkdir -p minim/library
  for file in library.properties license.txt library/{jl1.0.1,jsminim,minim,mp3spi1.9.5,tritonus_aos,tritonus_share}.jar
  do
    curl --fail --silent --show-error --location --output "minim/${file}" \
      "https://raw.githubusercontent.com/ddf/Minim/${commit}/${file}"
  done
fi

mkdir -p ~/sketchbook/libraries
rm -rf ~/sketchbook/libraries/minim
cp -R minim ~/sketchbook/libraries/
