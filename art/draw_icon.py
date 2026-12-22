"""Draws Temper's icon: a diamond sword resting on an anvil, with a pinnacle sparkle.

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
FLOOR_LIGHT, FLOOR, FLOOR_DARK = "#7d7488", "#655d70", "#4d4657"
IRON_LIGHT, IRON, IRON_DARK, IRON_DEEP = "#8b8f98", "#62666f", "#44474f", "#2a2c33"
BLADE_LIGHT, BLADE, BLADE_DARK = "#b8fff0", "#4fe0cf", "#229b93"
GUARD, GUARD_DARK = "#2f7f78", "#1c4f4b"
GRIP, GRIP_DARK, POMMEL = "#8a5a2b", "#5f3c1a", "#35d6c4"
SPARK, SPARK_SOFT = "#ffffff", "#f3a8ff"
GLOW = "#c56bff"

icon = Image.new("RGBA", (GRID, GRID))
draw = ImageDraw.Draw(icon)


def box(left, top, right, bottom, color):
    """Fills a rectangle, both corners included."""
    draw.rectangle((left, top, right, bottom), fill=color)


def dot(x, y, color):
    icon.putpixel((x, y), Image.new("RGBA", (1, 1), color).getpixel((0, 0)))


def background():
    box(0, 0, 31, 31, FRAME)
    for band, color in enumerate(WALL):
        box(1, 1 + band * 7, 30, 7 + band * 7, color)
    box(1, 28, 30, 30, FLOOR)
    box(1, 28, 30, 28, FLOOR_LIGHT)
    for x in (7, 15, 24):
        box(x, 29, x, 30, FLOOR_DARK)
    for corner in ((0, 0), (31, 0), (0, 31), (31, 31)):
        icon.putpixel(corner, (0, 0, 0, 0))


def anvil():
    # Face and horn.
    box(6, 17, 26, 20, IRON)
    box(6, 17, 26, 17, IRON_LIGHT)
    box(6, 20, 26, 20, IRON_DARK)
    box(3, 18, 5, 19, IRON)
    box(3, 18, 5, 18, IRON_LIGHT)
    box(2, 18, 2, 18, IRON_DARK)
    # Waist.
    box(11, 21, 21, 23, IRON_DARK)
    box(12, 21, 12, 23, IRON)
    box(21, 21, 21, 23, IRON_DEEP)
    # Foot.
    box(8, 24, 24, 27, IRON)
    box(8, 24, 24, 24, IRON_LIGHT)
    box(8, 27, 24, 27, IRON_DEEP)
    box(24, 25, 24, 27, IRON_DARK)


def sword():
    # The blade runs from the upper right down to the anvil face, one step per row.
    for step in range(11):
        x, y = 24 - step, 5 + step
        dot(x, y, BLADE)
        dot(x + 1, y, BLADE_LIGHT)
        dot(x - 1, y, BLADE_DARK)
    dot(26, 4, BLADE_LIGHT)
    dot(25, 4, BLADE)
    # Guard, across the blade.
    for offset in range(-2, 3):
        dot(12 + offset, 14 + offset, GUARD)
    dot(10, 12, GUARD_DARK)
    dot(14, 16, GUARD_DARK)
    # Grip and pommel.
    dot(11, 16, GRIP)
    dot(10, 17, GRIP)
    dot(11, 17, GRIP_DARK)
    dot(9, 18, GRIP_DARK)
    dot(9, 17, POMMEL)


def sparkle(x, y, arm):
    """A four-pointed star centred on x, y."""
    for reach in range(1, arm + 1):
        color = SPARK if reach < arm else SPARK_SOFT
        for dx, dy in ((reach, 0), (-reach, 0), (0, reach), (0, -reach)):
            dot(x + dx, y + dy, color)
    dot(x, y, SPARK)
    if arm > 1:
        for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            dot(x + dx, y + dy, GLOW)


background()
anvil()
sword()
sparkle(8, 7, 3)
sparkle(27, 13, 1)
sparkle(16, 3, 1)

target = Path(sys.argv[1]) if len(sys.argv) > 1 else TARGET
icon.resize((GRID * SCALE, GRID * SCALE), Image.NEAREST).save(target)
