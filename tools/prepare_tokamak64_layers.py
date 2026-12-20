"""Extract native 64px layers from the generated atlas; never overwrite existing artwork.

The generated source is retained in tools/tokamak-art. Plasma masks are 64px copies
of the existing deuterium reactor masks, whose source files are never modified.
"""
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1]
destination = root / 'sprites/blocks/tokamak'
atlas = Image.open(root / 'tools/tokamak-art/tokamak64-atlas.png').convert('RGBA')


def save_missing(name, image):
    path = destination / (name + '.png')
    if path.exists():
        return
    with path.open('xb') as output:
        image.save(output, format='PNG')
    print('Created', path.name)


def extract(column, row):
    # Exclude separator lines. Keep original opaque structural pixels, remove
    # translucent generation residue, and quantize RGB to a compact pixel palette.
    bounds = (round(column * atlas.width / 4) + 2,
              round(row * atlas.height / 4) + 2,
              round((column + 1) * atlas.width / 4) - 2,
              round((row + 1) * atlas.height / 4) - 2)
    cell = atlas.crop(bounds).resize((64, 64), Image.Resampling.NEAREST)
    alpha = cell.getchannel('A').point(lambda value: 255 if value >= 180 else 0)
    rgb = cell.convert('RGB').quantize(colors=24, dither=Image.Dither.NONE).convert('RGBA')
    rgb.putalpha(alpha)
    return rgb


chambers = ['vacuum-segment', 'tf-vacuum-segment', 'divertor-segment']
tops, bottoms = {}, {}
for column, name in enumerate(chambers):
    top = extract(column, 0)
    # The entire central octagonal observation window is intentionally empty.
    alpha = top.getchannel('A')
    ImageDraw.Draw(alpha).polygon([(23, 13), (40, 13), (51, 24), (51, 39),
                                  (40, 50), (23, 50), (12, 39), (12, 24)], fill=0)
    top.putalpha(alpha)
    bottom = extract(column, 2)
    tops[name], bottoms[name] = top, bottom
    save_missing(name + '-top', top)
    save_missing(name + '-bottom', bottom)

# Keep only the rightward arm from the atlas; the renderer rotates it by 90 degrees.
arm = extract(3, 0)
arm_alpha = arm.getchannel('A')
arm_draw = ImageDraw.Draw(arm_alpha)
arm_draw.rectangle((0, 0, 41, 63), fill=0)
arm_draw.rectangle((42, 0, 63, 18), fill=0)
arm_draw.rectangle((42, 45, 63, 63), fill=0)
arm_draw.rectangle((42, 25, 63, 38), fill=0)
arm.putalpha(arm_alpha)
save_missing('tokamak-vacuum-arm-64', arm)
arm_bottom = Image.new('RGBA', (64, 64))
draw = ImageDraw.Draw(arm_bottom)
draw.rectangle((42, 20, 63, 43), fill='#292d3a')
draw.rectangle((42, 24, 63, 39), fill='#161c29')
save_missing('tokamak-vacuum-arm-bottom', arm_bottom)

for name in chambers:
    icon = bottoms[name].copy()
    for degrees in (0, 90, 180, 270):
        icon.alpha_composite(arm_bottom.rotate(degrees))
        icon.alpha_composite(arm.rotate(degrees))
    icon.alpha_composite(tops[name])
    save_missing(name + '-full', icon)

support = ['pf-field-coil', 'central-solenoid', 'vacuum-fuel-injector', 'radiofrequency-heater']
foundation = extract(3, 2)
for column, name in enumerate(support):
    top = extract(column, 1)
    save_missing(name + '-top', top)
    save_missing(name + '-bottom', foundation)
    icon = foundation.copy()
    icon.alpha_composite(top)
    save_missing(name + '-full', icon)

for index in range(4):
    reference = root / f'sprites/blocks/power/deuterium-reactor-plasma-{index}.png'
    mask = Image.open(reference).convert('RGBA').resize((64, 64), Image.Resampling.NEAREST)
    save_missing(f'tokamak-plasma-{index}', mask)
