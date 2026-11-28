"""Enlarge the original accelerator PNG on disk; the game uses its normal unscaled region.

Only the explicitly requested accelerator texture is replaced. Other sprites are untouched.
"""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
source = root / 'tools/art-sources/interplanetary-accelerator.png'
target = root / 'sprites/blocks/effect/intergalactic-accelerator.png'
with Image.open(source) as image:
    original = image.convert('RGBA')
    enlarged = original.resize((15 * 32, 15 * 32), Image.Resampling.NEAREST)
    assert set(enlarged.getdata()).issubset(set(original.getdata())), 'Unexpected new pixel colors'
    target.parent.mkdir(parents=True, exist_ok=True)
    enlarged.save(target)
    print(f'{source.name}: {original.width}x{original.height} -> {enlarged.width}x{enlarged.height}; RGBA, nearest-neighbor')
