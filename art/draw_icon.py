"""Draws Temper's icon: an enchanting table with its book, a levelling bar and pinnacle sparkles.

Usage: python3 art/draw_icon.py

Needs Pillow. The picture is drawn on a 32 by 32 grid and written four times as large to
src/main/resources/assets/temper/icon.png.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw

GRID = 32
SCALE = 4
TARGET = Path(__file__).resolve().parent.parent / "src/main/resources/assets/temper/icon.png"

FRAME = "#1b1326"
WALL = ["#4a2f6e", "#432a65", "#3c255c", "#352053"]
STONE_LIGHT, STONE, STONE_DARK, STONE_DEEP = "#4b3b63", "#2b2140", "#1d162e", "#120d1e"
CLOTH_LIGHT, CLOTH, CLOTH_DARK = "#e0575c", "#b23e3e", "#78242c"
GEM_LIGHT, GEM, GEM_DARK = "#b8fff0", "#4fe0cf", "#229b93"
PAGE_LIGHT, PAGE, PAGE_DARK, INK = "#fff8e2", "#e4d6b2", "#b9a67c", "#8f7b9c"
COVER, COVER_DARK = "#7a5430", "#52361e"
BAR_FRAME, BAR_EMPTY = "#120d1e", "#2b2140"
BAR_LIGHT, BAR, BAR_DARK = "#c8f58a", "#76ce42", "#3e8620"
SPARK, SPARK_CORE, SPARK_SOFT = "#ffffff", "#ffe078", "#f3a8ff"

icon = Image.new("RGBA", (GRID, GRID))
draw = ImageDraw.Draw(icon)


def box(left, top, right, bottom, color):
    """Fills a rectangle, both corners included."""
    draw.rectangle((left, top, right, bottom), fill=color)


def dot(x, y, color):
    draw.point((x, y), fill=color)


def background():
    box(0, 0, 31, 31, FRAME)
    for band, color in enumerate(WALL):
        box(1, 1 + band * 7, 30, 7 + band * 7, color)
    box(1, 29, 30, 30, WALL[3])
    for corner in ((0, 0), (31, 0), (0, 31), (31, 31)):
        icon.putpixel(corner, (0, 0, 0, 0))


def table():
    # Cloth top, overhanging the block a little at the front.
    box(6, 16, 25, 18, CLOTH)
    box(6, 16, 25, 16, CLOTH_LIGHT)
    box(6, 18, 25, 18, CLOTH_DARK)
    for x in (9, 15, 16, 22):
        dot(x, 19, CLOTH_DARK)
    # Dark stone block.
    box(6, 19, 25, 25, STONE)
    box(6, 19, 6, 25, STONE_LIGHT)
    box(25, 19, 25, 25, STONE_DEEP)
    box(6, 25, 25, 25, STONE_DEEP)
    for x, y in ((9, 21), (13, 23), (19, 21), (22, 23), (11, 24), (17, 20)):
        dot(x, y, STONE_DARK)
    for x, y in ((10, 22), (20, 24), (14, 20)):
        dot(x, y, STONE_LIGHT)
    # Gems set in the corners and the middle of the face.
    for x, y in ((7, 20), (23, 20), (7, 23), (23, 23)):
        box(x, y, x + 1, y + 1, GEM)
        dot(x, y, GEM_LIGHT)
        dot(x + 1, y + 1, GEM_DARK)
    box(15, 21, 16, 23, GEM)
    dot(15, 21, GEM_LIGHT)
    dot(16, 23, GEM_DARK)


def book():
    # An open book hanging above the table, pages lifting towards the outer edges.
    for side in (-1, 1):
        for step in range(6):
            x = 15 + (side > 0) + side * (step + 1)
            top = 8 - step // 2
            box(x, top, x, top + 3, PAGE if side < 0 else PAGE_LIGHT)
            dot(x, top + 3, PAGE_DARK)
            dot(x, top + 4, COVER if step < 5 else COVER_DARK)
            if step in (1, 3):
                dot(x, top + 1, INK)
            if step in (2, 4):
                dot(x, top + 2, INK)
    box(15, 9, 16, 12, COVER_DARK)
    dot(15, 13, COVER_DARK)
    dot(16, 13, COVER_DARK)


def progress_bar():
    box(3, 27, 28, 29, BAR_FRAME)
    box(4, 28, 27, 28, BAR_EMPTY)
    box(4, 28, 22, 28, BAR)
    for x in (4, 5, 11, 17):
        dot(x, 28, BAR_DARK)
    dot(21, 28, BAR_LIGHT)
    dot(22, 28, BAR_LIGHT)


def sparkle(x, y, arm):
    """The pinnacle mark: white arms around a gold heart. Longer arms taper to a soft tip."""
    for reach in range(1, arm + 1):
        color = SPARK_SOFT if reach == arm and arm > 2 else SPARK
        for dx, dy in ((reach, 0), (-reach, 0), (0, reach), (0, -reach)):
            dot(x + dx, y + dy, color)
    dot(x, y, SPARK_CORE)
    if arm > 2:
        for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            dot(x + dx, y + dy, SPARK_CORE)


background()
table()
book()
progress_bar()
sparkle(27, 5, 3)
sparkle(6, 5, 2)
sparkle(15, 2, 1)
sparkle(4, 12, 1)
sparkle(28, 13, 1)
sparkle(23, 28, 1)

target = Path(sys.argv[1]) if len(sys.argv) > 1 else TARGET
icon.resize((GRID * SCALE, GRID * SCALE), Image.NEAREST).save(target)
