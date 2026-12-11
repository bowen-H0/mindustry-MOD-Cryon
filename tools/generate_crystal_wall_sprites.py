"""Create only missing crystal wall sprites; preserve all existing artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
root = Path(__file__).resolve().parents[1] / 'sprites/blocks/walls'
for kind in ['gamma-crystal', 'perfect-lattice']:
    for size in [1, 2]:
        path = root / (kind + '-wall' + ('-large' if size == 2 else '') + '.png')
        if path.exists():
            continue
        n = size * 32
        im = Image.new('RGBA', (n, n))
        d = ImageDraw.Draw(im)
        d.rectangle((1, 1, n-2, n-2), fill='#263c43', outline='#18272f', width=2)
        d.rectangle((4, 4, n-5, n-5), fill='#547c72' if kind == 'gamma-crystal' else '#628f91', outline='#8ab4a6', width=2)
        if kind == 'gamma-crystal':
            for x in range(8, n-4, 16):
                for y in range(8, n-4, 16):
                    d.polygon([(x,y-3),(x+8,y),(x+8,y+8),(x+2,y+12),(x-3,y+6)],fill='#276d50',outline='#90edb8')
                    d.polygon([(x,y-2),(x+6,y+1),(x+2,y+5)],fill='#b9f5d5')
                    d.line((x+2,y+5,x+2,y+10),fill='#56ca8e',width=2)
        else:
            for x in range(7, n-5, 8):
                d.line((x,5,x,n-6),fill='#b6f2de',width=1)
                d.line((5,x,n-6,x),fill='#b6f2de',width=1)
            for x in range(7,n-5,8):
                for y in range(7,n-5,8):
                    d.rectangle((x-1,y-1,x+1,y+1),fill='#e5fff1')
            d.polygon([(n//2,5),(n-6,n//2),(n//2,n-6),(5,n//2)],outline='#83e3cb',width=2)
        for x in [3,n-6]:
            for y in [3,n-6]:d.rectangle((x,y,x+2,y+2),fill='#c6ded5')
        path.parent.mkdir(parents=True, exist_ok=True)
        im.save(path)
        print('Created', path.name)
