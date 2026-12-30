#!/usr/bin/env python3
"""Play the browser version of the game on the 'Play' page of a built website.

Usage: test_play_page.py <URL of the play page>

The arena must be visible, fit in the game and rotate.
The players must move when pressing their keys.
"""
import sys
import time

import cv2
import numpy
from playwright.sync_api import sync_playwright

TIMEOUT_SECS = 60
WIDTH = 1000
HEIGHT = 500


def get_arena(shot):
    """Get the arena as seen from above, without its rotation.

    None if there is no arena or if it has rotated too much.
    """
    is_visible = (shot.max(axis=2) > 30).astype(numpy.uint8)
    points = cv2.findNonZero(is_visible)
    if points is None or len(points) < 1000:
        return None
    corners = cv2.boxPoints(cv2.minAreaRect(points))
    total = corners.sum(axis=1)
    difference = corners[:, 0] - corners[:, 1]
    corners = numpy.array([corners[total.argmin()],
                           corners[difference.argmax()],
                           corners[total.argmax()],
                           corners[difference.argmin()]], numpy.float32)
    goal = numpy.array([(0, 0), (WIDTH, 0), (WIDTH, HEIGHT), (0, HEIGHT)],
                       numpy.float32)
    transform = cv2.getPerspectiveTransform(corners, goal)
    return cv2.warpPerspective(is_visible, transform, (WIDTH, HEIGHT))


def find_players(shot):
    """Get the y coordinate of the left and right player."""
    arena = get_arena(shot)
    if arena is None:
        return None
    ys = []
    # Just inside the edge of the arena
    for x in (40, WIDTH - 40):
        rows = numpy.flatnonzero(arena[30:-30, x]) + 30
        if len(rows) < 20:
            return None
        ys.append(int(rows.mean()))
    return ys


def is_in_the_game(shot):
    """Is there something to see and are the edges of the game black?"""
    is_visible = shot.max(axis=2) > 30
    edges = (is_visible[0], is_visible[-1], is_visible[:, 0],
             is_visible[:, -1])
    return is_visible.sum() > 1000 and not any(edge.any() for edge in edges)


def main():
    url = sys.argv[1]
    errors = []
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(
            args=["--use-gl=swiftshader", "--ignore-gpu-blocklist"])
        # High enough to not have the header of the website over the game
        page = browser.new_page(viewport={"width": 1600, "height": 2000})
        page.on("pageerror", lambda error: errors.append(str(error)))
        page.goto(url)
        frame = page.locator("iframe")

        def screenshot():
            data = numpy.frombuffer(frame.screenshot(), numpy.uint8)
            image = cv2.imdecode(data, cv2.IMREAD_COLOR)
            return cv2.resize(image, (WIDTH, HEIGHT),
                              interpolation=cv2.INTER_NEAREST)

        def wait_for(what, read, is_good):
            print(f"Waiting for {what}")
            deadline = time.time() + TIMEOUT_SECS
            value = read(screenshot())
            while time.time() < deadline:
                if value is not None and is_good(value):
                    print(f"  {value}")
                    return value
                time.sleep(0.05)
                value = read(screenshot())
            raise AssertionError(f"No {what}, but {value}")

        wait_for("the arena", is_in_the_game, lambda is_good: is_good)
        wait_for("both players in the middle", find_players,
                 lambda ys: all(200 < y < 300 for y in ys))
        assert not errors, errors
        frame.click()
        for _ in range(3):
            page.keyboard.press("w")
            page.keyboard.press("ArrowDown")
        wait_for("the left player going up and the right player going down",
                 find_players, lambda ys: ys[0] < 200 and ys[1] > 300)
        for _ in range(20):
            assert is_in_the_game(screenshot()), "The arena does not fit"
            time.sleep(0.2)
        assert not errors, errors
        browser.close()
    print("OK: the game can be played")


if __name__ == "__main__":
    main()
