"""Legacy 32px placeholders only; native 64px layers use prepare_tokamak64_layers.py.

Existing user art is never changed.
"""
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / 'sprites'


def save_missing(path, image):
    if path.exists():
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('xb') as output:
        image.save(output, format='PNG')
    print('Created', path.relative_to(root))


def blank():
    image = Image.new('RGBA', (32, 32))
    return image, ImageDraw.Draw(image)


def housing(draw):
    draw.polygon([(5, 1), (26, 1), (30, 5), (30, 26), (26, 30),
                  (5, 30), (1, 26), (1, 5)], fill='#262d3a')
    draw.rectangle((4, 4, 27, 27), fill='#596779', outline='#9ba8b8', width=2)
    for x in (5, 25):
        for y in (5, 25):
            draw.rectangle((x, y, x + 1, y + 1), fill='#dae2ea')


for name, accent in [('vacuum-segment', '#9aacbf'),
                     ('tf-vacuum-segment', '#73d7ec'),
                     ('divertor-segment', '#ebaf6a')]:
    center, d = blank()
    d.rounded_rectangle((5, 5, 26, 26), radius=5, fill='#293544', outline=accent, width=2)
    d.ellipse((9, 9, 22, 22), fill='#141b2d', outline='#697e99', width=2)
    if name.startswith('tf-'):
        for y in (7, 22):
            d.rectangle((10, y, 21, y + 2), fill='#be7e5e')
    if name.startswith('divertor'):
        d.rectangle((12, 11, 19, 20), fill='#a07250')
        d.polygon([(13, 13), (18, 13), (16, 18)], fill='#f1d4a2')
    arm, a = blank()
    # Right-facing arm; drawn four times at cardinal rotations where connected.
    a.rectangle((20, 9, 31, 22), fill='#26303d')
    a.rectangle((21, 10, 31, 21), fill='#64758b')
    a.line((21, 10, 31, 10), fill=accent, width=2)
    a.rectangle((21, 13, 31, 18), fill='#172235')
    a.line((21, 21, 31, 21), fill='#3d485d', width=2)
    icon, _ = blank()
    for angle in (0, 90, 180, 270):
        icon.alpha_composite(arm.rotate(angle))
    icon.alpha_composite(center)
    for suffix, image in [('', icon), ('-center', center), ('-arm', arm)]:
        save_missing(root / 'blocks/tokamak' / (name + suffix + '.png'), image)

for name in ['pf-field-coil', 'central-solenoid', 'vacuum-fuel-injector', 'radiofrequency-heater']:
    image, d = blank()
    housing(d)
    if name == 'pf-field-coil':
        d.ellipse((7, 7, 24, 24), fill='#25334b', outline='#7ed8ee', width=3)
        for y in (9, 14, 19):
            d.line((9, y, 22, y), fill='#bb805a', width=2)
        d.ellipse((13, 12, 18, 19), fill='#1a2335')
    elif name == 'central-solenoid':
        d.rectangle((9, 6, 22, 25), fill='#283245', outline='#c69af5', width=2)
        for y in (8, 12, 16, 20):
            d.line((10, y, 21, y + 2), fill='#d29f67', width=2)
        d.rectangle((14, 7, 17, 24), fill='#e7d0fc')
    elif name == 'vacuum-fuel-injector':
        d.rectangle((6, 9, 12, 22), fill='#b4a0d8', outline='#e5d4fb')
        d.polygon([(13, 9), (23, 13), (23, 18), (13, 22)], fill='#788dad', outline='#bacce3')
        d.rectangle((23, 13, 31, 18), fill='#c4b4e8')
        d.polygon([(19, 13), (23, 16), (19, 19)], fill='#eef0fa')
    else:
        d.rectangle((7, 8, 15, 23), fill='#37314e', outline='#cda5eb', width=2)
        for x in (9, 12):
            d.line((x, 10, x, 21), fill='#f1d1ff')
        d.polygon([(17, 13), (24, 8), (24, 23), (17, 18)], fill='#9e86bf')
        d.line((25, 13, 28, 16, 25, 19), fill='#e5c4ff', width=2)
        d.line((28, 11, 31, 16, 28, 21), fill='#afecff')
    save_missing(root / 'blocks/tokamak' / (name + '.png'), image)

image, d = blank()
d.polygon([(8, 6), (22, 5), (28, 15), (24, 25), (12, 28), (4, 20)],
          fill='#756784', outline='#d3c0e0', width=2)
d.polygon([(9, 9), (19, 8), (24, 16), (15, 22), (7, 18)], fill='#b9a4ca')
d.line((11, 11, 19, 10, 22, 15), fill='#e6d9ed', width=2)
save_missing(root / 'items/helium-ash.png', image)
