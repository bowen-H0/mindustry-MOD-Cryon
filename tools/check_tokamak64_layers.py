"""Verify native size, open observation windows, hollow masks and untouched references."""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
sprites = root / 'sprites/blocks/tokamak'
chambers = ['vacuum-segment', 'tf-vacuum-segment', 'divertor-segment']
devices = chambers + ['pf-field-coil', 'central-solenoid', 'vacuum-fuel-injector', 'radiofrequency-heater']
for name in devices:
    for suffix in ('top', 'bottom', 'full'):
        image = Image.open(sprites / f'{name}-{suffix}.png')
        assert image.mode == 'RGBA' and image.size == (64, 64), (name, suffix, image.size)
        assert image.getchannel('A').getextrema() == (0, 255), (name, suffix, 'alpha')
for name in chambers:
    upper = Image.open(sprites / f'{name}-top.png').getchannel('A')
    bottom = Image.open(sprites / f'{name}-bottom.png').getchannel('A')
    for y in range(21, 43):
        for x in range(21, 43):
            assert upper.getpixel((x, y)) == 0, (name, 'observation window is filled')
    assert bottom.getpixel((32, 32)) == 255, (name, 'missing cavity bottom')
for index in range(4):
    actual = Image.open(sprites / f'tokamak-plasma-{index}.png').convert('RGBA')
    expected = Image.open(root / f'sprites/blocks/power/deuterium-reactor-plasma-{index}.png').convert('RGBA')
    expected = expected.resize((64, 64), Image.Resampling.NEAREST)
    assert actual.tobytes() == expected.tobytes(), ('plasma reference', index)
    assert actual.getpixel((32, 32))[3] == 0, ('plasma is not hollow', index)
    assert actual.getchannel('A').getbbox() is not None, ('empty plasma mask', index)
for name in ['tokamak-vacuum-arm-64', 'tokamak-vacuum-arm-bottom']:
    assert Image.open(sprites / f'{name}.png').size == (64, 64), name
print('PASS: 27 native 64px layers/icons, transparent observation windows, cavity bottoms and exact hollow plasma masks')
