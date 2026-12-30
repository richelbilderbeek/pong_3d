#!/bin/bash
#
# Adds the game to the website, so that it can be played from 'docs/play.md':
# 'docs/game/pong_3d.html' runs 'pong_3d.pde' in the browser using Processing.js.
#
# Usage, from the project root:
#
#   ./scripts/add_game_to_website.sh

set -e

if [ ! -f pong_3d.pde ]; then
  echo "FATAL ERROR: run this script from the project root, e.g.:"
  echo " "
  echo "  ./scripts/add_game_to_website.sh"
  exit 42
fi

cp pong_3d.pde docs/game/
