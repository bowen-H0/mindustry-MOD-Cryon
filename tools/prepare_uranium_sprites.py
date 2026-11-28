"""Prepare the new imagegen sprite sheet at native resolution; never overwrite existing art."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'tools/art-sources/uranium-generated.png'
TARGETS = [(ROOT / 'sprites/items/aravis/uranium.png', 22),
           (ROOT / 'sprites/blocks/environment/aravis/ore-uranium1.png', 28)]

def main():
    for path, _ in TARGETS:
        if path.exists():
            raise SystemExit(f'Refusing to overwrite existing texture: {path.relative_to(ROOT)}')
    sheet = Image.open(SOURCE).convert('RGBA')
    palette = Image.new('P', (1, 1))
    colors = ['292c2b', '414b3a', '586540', '7d914e', 'acbe65', 'e2ed9c']
    rgb = [int(c[i:i+2], 16) for c in colors for i in (0, 2, 4)]
    palette.putpalette(rgb + rgb[-3:] * (256 - len(colors)))
    for index, (target, size) in enumerate(TARGETS):
        start = index * sheet.width // 2
        end = (index + 1) * sheet.width // 2
        sprite = sheet.crop((start, 0, end, sheet.height))
        alpha = sprite.getchannel('A').point(lambda value: 255 if value >= 128 else 0)
        sprite.putalpha(alpha)
        sprite = sprite.crop(alpha.getbbox())
        sprite.thumbnail((size, size), Image.Resampling.NEAREST)
        reduced = sprite.convert('RGB').quantize(palette=palette, dither=Image.Dither.NONE).convert('RGBA')
        reduced.putalpha(sprite.getchannel('A'))
        tile = Image.new('RGBA', (32, 32))
        tile.alpha_composite(reduced, ((32 - reduced.width) // 2, (32 - reduced.height) // 2))
        target.parent.mkdir(parents=True, exist_ok=True)
        tile.save(target)
        print(target.relative_to(ROOT))

if __name__ == '__main__':
    main()
