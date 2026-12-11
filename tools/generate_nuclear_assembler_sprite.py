"""Create the missing assembler sprite without modifying any existing artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
path = Path(__file__).resolve().parents[1] / 'sprites/blocks/production/nuclear-explosive-assembler.png'
if not path.exists():
    im = Image.new('RGBA', (96,96))
    d = ImageDraw.Draw(im)
    d.polygon([(10,2),(85,2),(93,10),(93,85),(85,93),(10,93),(2,85),(2,10)],fill='#26323c',outline='#101c26',width=2)
    d.rectangle((8,8,87,87),fill='#697c83',outline='#b9c2b2',width=2)
    d.rectangle((17,17,78,78),fill='#293c49',outline='#142934',width=3)
    for x in [22,61]:
        d.rectangle((x,25,x+12,70),fill='#9a6761',outline='#e4ac85',width=2)
        for y in [31,42,53,64]:d.line((x+3,y,x+9,y),fill='#3d4047',width=2)
    d.ellipse((33,25,62,72),fill='#172b35',outline='#bfc8b5',width=2)
    d.rectangle((40,33,55,63),fill='#c8594b',outline='#ffb98a',width=2)
    d.rectangle((44,37,51,59),fill='#f7bb83')
    for y in [8,80]:
        d.rectangle((34,y,61,y+7),fill='#22313c')
        d.polygon([(40,y+2),(55,y+2),(48,y+6)],fill='#ff9b6d')
    for x in [11,79]:
        for y in [11,79]:d.rectangle((x,y,x+5,y+5),fill='#d8ddcc')
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('xb') as output:im.save(output,format='PNG')
    print('Created',path.name)
