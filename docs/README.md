# Pong 3D

Pong 3D is Pong in 3D, for two players.
It is one of [Richèl Bilderbeek's games](https://richelbilderbeek.github.io/games).

![Pong 3D, version 1.1](screenshots/pong_3d_1_1.png)

- [Play it in your browser](play.md)
  or at [itch.io](https://richelbilderbeek.itch.io/pong3d)
- [Download the Windows version](https://richelbilderbeek.github.io/pong_3d/pong_3d_windows.zip): unzip it and run `pong_3d.exe`
- [Download the Debian package](https://richelbilderbeek.github.io/pong_3d/pong_3d.deb), for Debian 13 and Ubuntu 24.04 or newer:
  see [how to install it](#install-on-debian-and-ubuntu)

Pong 3D is written in Processing and Arduino.

## How to play

The goal is to get the ball past the other player.

Player|Up            |Down
------|--------------|----------------
Left  |`W`           |`S`
Right |Up arrow key  |Down arrow key

## Install on Debian and Ubuntu

Download and install the package:

```bash
wget https://richelbilderbeek.github.io/pong_3d/pong_3d.deb
sudo apt install ./pong_3d.deb
```

Then start Pong 3D from the menu, or run `pong_3d`.
Press Escape to quit.
To remove it again, run `sudo apt remove pong-3d`.

Pong 3D needs a graphics card. On Linux computers without one,
such as virtual machines, it may stop at once, due to a bug in Mesa.

## Machine

The game was made for an arcade machine:

- Arduino coding: Richel Bilderbeek
- Processing coding: Richel Bilderbeek
- Machine building: Carmen IJsebaart
- Machine painting: Carmen IJsebaart
- Machine schematics: Richel Bilderbeek
- Putting machine schematics into Fritzing: Carmen IJsebaart

On the machine, the players turn a knob.
Its Arduino runs [this code](https://github.com/richelbilderbeek/pong_3d/blob/main/Arduino/pong_3d/pong_3d.ino)
and sends the places of the players to the game.
To let the game use this,
change `standalone = true` in `pong_3d.pde` to `standalone = false`
and build the game.

![Machine 5](screenshots/Machine5.jpg)

![Machine 6](screenshots/Machine6.jpg)

![Machine 7](screenshots/Machine7.jpg)

![Machine 8](screenshots/Machine8.jpg)

## Fritzing schematics

![Breadboard view](screenshots/Breadboard.png)

![Schematic view](screenshots/Schematic.png)

![PCB view](screenshots/PCB.png)

## Music

From [openmusicarchive.org](https://www.openmusicarchive.org/browse_tag.php?tag=Eddie%20Lang):

- Eddie Lang
- Eddie's Twister
- Written by Eddie Lang (1904 - 1933)
- Performed by Ed Lang (guitar solo with piano)
- Recording date: n/a
- Cat Number: Okeh 40807
- Duration: 02'53"
- License: Public Domain

## Machine before adding paint

![Machine 1](screenshots/Machine1.jpg)

![Machine 2](screenshots/Machine2.jpg)

![Machine 3](screenshots/Machine3.jpg)

![Machine 4](screenshots/Machine4.jpg)
