"""Draws Temper's textures. Run from the repository root: python3 art/draw_textures.py"""
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path("src/main/resources/assets/temper/textures")

CLEAR = (0, 0, 0, 0)
PANEL = (198, 198, 198, 255)
LIGHT = (255, 255, 255, 255)
SHADE = (85, 85, 85, 255)
SLOT = (139, 139, 139, 255)
SLOT_DARK = (55, 55, 55, 255)
OUTLINE = (0, 0, 0, 255)

PALETTE = {
    ".": CLEAR,
    "k": (28, 22, 40, 255),
    "d": (58, 48, 82, 255),
    "m": (96, 80, 132, 255),
    "l": (146, 124, 188, 255),
    "c": (30, 118, 132, 255),
    "C": (62, 198, 206, 255),
    "w": (255, 255, 255, 255),
    "y": (255, 224, 120, 255),
    "s": (214, 220, 230, 255),
    "S": (142, 150, 166, 255),
    "b": (122, 84, 48, 255),
    "B": (82, 54, 30, 255),
    "g": (118, 206, 66, 255),
    "G": (62, 134, 32, 255),
    "r": (178, 62, 62, 255),
    "R": (120, 36, 44, 255),
    "p": (228, 214, 178, 255),
    "K": (66, 38, 12, 255),
    "o": (168, 104, 24, 255),
    "O": (222, 160, 44, 255),
    "Y": (254, 226, 112, 255),
    "n": (50, 44, 48, 255),
    "N": (104, 92, 98, 255),
}


def from_rows(rows):
    image = Image.new("RGBA", (max(map(len, rows)), len(rows)), CLEAR)
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            image.putpixel((x, y), PALETTE[key])
    return image


def save(image, name):
    path = ASSETS / name
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)


TEMPLATE = [
    "................",
    ".......kk.......",
    "......kClk......",
    ".....kClCdk.....",
    "....kllmmddk....",
    "...kllmccmddk...",
    "...klmcCCcmdk...",
    "..kllmcwCcmddk..",
    "..klmcCwCCcmdk..",
    "..klmcCCCCcmdk..",
    "..kllmcCCcmddk..",
    "...klmmccmmdk...",
    "...kllmmmmddk...",
    "....kdmmmddk....",
    ".....kkkkkk.....",
    "................",
]

GILDED_TEMPLATE = [
    "................",
    ".......KK.......",
    "......KYOK......",
    ".....KYOOoK.....",
    "....KYYOOooK....",
    "...KYYOnnOooK...",
    "...KYOnNnnOoK...",
    "..KYYnNNnnnooK..",
    "..KYOOOnnOOOoK..",
    "..KYOOnNnnOOoK..",
    "..KYYnNNnnnooK..",
    "...KYOOnnOOoK...",
    "...KYYOnnOooK...",
    "....KoOOOooK....",
    ".....KKKKKK.....",
    "................",
]

ECHO_SHARD_SLOT = [
    "................",
    "................",
    "..........SSS...",
    ".........S..S...",
    "........S...S...",
    ".......S...S....",
    "......S....S....",
    "......S...S.....",
    ".....S....S.....",
    ".....S...S......",
    "....S...S.......",
    "....S..S........",
    "...S..S.........",
    "...SSS..........",
    "................",
    "................",
]

FIELD_REPAIR_KIT = [
    "................",
    "...kk..kkkkk....",
    "..ksSkksssssk...",
    "..ksSkkSSSSSk...",
    "..ksSk.kkbBkk...",
    "..kpbkkkkbBkkk..",
    "..kbbbbbbbbbBk..",
    "..kbbbbbbbbbBk..",
    "..kBBBBkkBBBBk..",
    "..kppppywppppk..",
    "..kbbbbyybbbBk..",
    "..kbbbbbbbbbBk..",
    "..kbbbbbbbbBBk..",
    "..kBBBBBBBBBBk..",
    "...kkkkkkkkkk...",
    "................",
]

SWORD = [
    "........w..",
    ".......wyw.",
    ".....ssSw..",
    "....ssS....",
    "...ssS.....",
    "B.ssS......",
    "bBsS.......",
    ".bB........",
    "bBbB.......",
    "B..B.......",
    "...........",
]

PICKAXE = [
    ".........w.",
    "..sss...wyw",
    ".ssSSS...w.",
    "....bSS....",
    "...bBsSS...",
    "..bB..sS...",
    ".bB...sS...",
    "bB.....S...",
    "B..........",
    "...........",
    "...........",
]

CHESTPLATE = [
    ".........w.",
    "........wyw",
    "sss...ssSw.",
    "ssss.sssS..",
    "sssssssSS..",
    "S.sssSS.S..",
    "..ssssS....",
    "..sssSS....",
    "..ssssS....",
    "..sSSSS....",
    "...........",
]

BOOKS = [
    "rr.gg..",
    "rr.gg.y",
    "rp.gp.y",
    "rr.gg.y",
    "rr.gg.p",
    "Rr.Gg.y",
    "RR.GG.y",
]

LEVELS = [
    "..ggg..",
    ".gwggg.",
    "gwgggGg",
    "ggggGGg",
    "gggGGGg",
    ".gGGGg.",
    "..ggg..",
]

GRINDSTONE = [
    "..SSSSS..",
    ".SsssssS.",
    "SsssSsssS",
    "SssSSSssS",
    "BbbSBSbbB",
    "SssSSSssS",
    "SsssSsssS",
    "bSsssssSb",
    "b.SSSSS.b",
]


# White, because the game colours it.
STAR = [
    "...w...",
    "...w...",
    "wwwwwww",
    ".wwwww.",
    "..www..",
    ".ww.ww.",
    ".w...w.",
]


def draw_font():
    pieces = Image.new("RGBA", (64, 7 * 8), CLEAR)
    draw = ImageDraw.Draw(pieces)
    for bits in range(7):
        top = bits * 8 + 3
        draw.rectangle((0, top, (1 << bits) - 1, top + 2), fill=(255, 255, 255, 255))
    save(pieces, "font/progress_bar.png")

    icons = Image.new("RGBA", (33, 11), CLEAR)
    for index, rows in enumerate((SWORD, PICKAXE, CHESTPLATE)):
        icons.paste(from_rows(rows), (index * 11, 0))
    save(icons, "font/pinnacle.png")
    save(from_rows(STAR), "font/star.png")


def draw_slot(draw, x, y):
    """A slot whose item lies at x, y."""
    draw.rectangle((x - 1, y - 1, x + 16, y + 16), fill=SLOT)
    draw.line((x - 1, y - 1, x + 15, y - 1), fill=SLOT_DARK)
    draw.line((x - 1, y - 1, x - 1, y + 15), fill=SLOT_DARK)
    draw.line((x, y + 16, x + 16, y + 16), fill=LIGHT)
    draw.line((x + 16, y, x + 16, y + 16), fill=LIGHT)


def draw_panel():
    width, height = 210, 186
    image = Image.new("RGBA", (256, 256), CLEAR)
    draw = ImageDraw.Draw(image)
    draw.rectangle((2, 0, width - 3, height - 1), fill=OUTLINE)
    draw.rectangle((0, 2, width - 1, height - 3), fill=OUTLINE)
    draw.rectangle((1, 1, width - 2, height - 2), fill=OUTLINE)
    draw.rectangle((2, 1, width - 4, 2), fill=LIGHT)
    draw.rectangle((1, 2, 2, height - 4), fill=LIGHT)
    draw.rectangle((width - 3, 3, width - 2, height - 3), fill=SHADE)
    draw.rectangle((3, height - 3, width - 3, height - 2), fill=SHADE)
    draw.rectangle((3, 3, width - 4, height - 4), fill=PANEL)

    # The list: 122 pixels of rows and the scroll bar, set into the panel.
    left, top, right, bottom = 70, 16, 203, 97
    draw.rectangle((left, top, right, bottom), fill=(43, 34, 58, 255))
    draw.line((left, top, right, top), fill=SLOT_DARK)
    draw.line((left, top, left, bottom), fill=SLOT_DARK)
    draw.line((left + 1, bottom, right, bottom), fill=LIGHT)
    draw.line((right, top + 1, right, bottom), fill=LIGHT)

    draw_slot(draw, 17, 60)
    draw_slot(draw, 39, 60)
    for row in range(3):
        for column in range(9):
            draw_slot(draw, 24 + column * 18, 103 + row * 18)
    for column in range(9):
        draw_slot(draw, 24 + column * 18, 161)
    save(image, "gui/enchanting_table.png")


def draw_row(name, face, light, shade):
    image = Image.new("RGBA", (122, 16), face)
    draw = ImageDraw.Draw(image)
    draw.line((0, 0, 120, 0), fill=light)
    draw.line((0, 0, 0, 14), fill=light)
    draw.line((1, 15, 121, 15), fill=shade)
    draw.line((121, 1, 121, 15), fill=shade)
    save(image, f"gui/sprites/enchanting_table/{name}.png")


def main():
    save(from_rows(TEMPLATE), "item/pinnacle_smithing_template.png")
    save(from_rows(FIELD_REPAIR_KIT), "item/field_repair_kit.png")
    save(from_rows(GILDED_TEMPLATE), "item/gilded_upgrade_smithing_template.png")
    save(from_rows(ECHO_SHARD_SLOT), "gui/sprites/container/slot/shard_outline.png")
    save(from_rows(BOOKS), "gui/sprites/enchanting_table/books.png")
    save(from_rows(LEVELS), "gui/sprites/enchanting_table/levels.png")
    grindstone = from_rows(GRINDSTONE)
    save(grindstone, "gui/sprites/enchanting_table/grindstone.png")
    faded = grindstone.copy()
    faded.putalpha(grindstone.getchannel("A").point(lambda alpha: alpha // 4))
    save(faded, "gui/sprites/enchanting_table/grindstone_missing.png")
    draw_font()
    draw_panel()
    draw_row("row", (88, 70, 118, 255), (128, 106, 164, 255), (56, 44, 78, 255))
    draw_row("row_hovered", (116, 94, 154, 255), (176, 152, 216, 255), (72, 58, 100, 255))
    draw_row("row_disabled", (56, 47, 72, 255), (70, 59, 90, 255), (44, 36, 58, 255))


if __name__ == "__main__":
    main()
