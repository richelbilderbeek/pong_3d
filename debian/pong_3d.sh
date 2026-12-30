#!/bin/sh
exec java -Djava.library.path=/usr/lib/pong-3d -cp "/usr/share/pong-3d/*" pong_3d "$@"
