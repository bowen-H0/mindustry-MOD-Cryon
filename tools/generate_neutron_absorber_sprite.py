"""Create the missing absorption plate sprite without overwriting existing art."""
from pathlib import Path
from PIL import Image, ImageDraw

path = Path(__file__).resolve().parents[1] / 'sprites/blocks/RBMK/neutron-absorber.png'
if not path.exists():
    image = Image.new('RGBA', (32, 32))
    draw = ImageDraw.Draw(image)
    draw.polygon([(5, 1), (26, 1), (30, 5), (30, 26), (26, 30),
                  (5, 30), (1, 26), (1, 5)], fill='#30343d')
    draw.rectangle((4, 4, 27, 27), fill='#69717c', outline='#a5adba', width=2)
    draw.rectangle((7, 7, 24, 24), fill='#382832', outline='#252730')
    for x in (9, 14, 19):
        draw.rectangle((x, 8, x + 3, 23), fill='#a82f3d')
        draw.line((x, 8, x, 22), fill='#df6870')
        draw.line((x + 3, 9, x + 3, 23), fill='#6b2635')
    for x in (5, 25):
        for y in (5, 25):
            draw.point((x, y), fill='#e0d8c9')
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('xb') as output:
        image.save(output, format='PNG')
    print('Created', path.name)
