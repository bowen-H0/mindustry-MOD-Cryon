"""Create only missing unit-missile artwork; existing sprites are never replaced."""
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / 'sprites/units/aravis/siege'
root.mkdir(parents=True, exist_ok=True)
for name, w, h in [('aravis-usurp-missile', 64, 112), ('aravis-overbear-missile', 80, 144)]:
    image=Image.new('RGBA',(w,h)); d=ImageDraw.Draw(image)
    def points(values): return [(round(x*w),round(y*h)) for x,y in values]
    d.polygon(points([(.5,.025),(.68,.22),(.68,.76),(.60,.89),(.40,.89),(.32,.76),(.32,.22)]),
              fill='#9ba9a4',outline='#282333',width=3)
    d.polygon(points([(.5,.07),(.59,.24),(.59,.69),(.41,.69),(.41,.24)]),fill='#5b6a70')
    for y in (.29,.47,.65):
        d.rectangle((round(w*.34),round(h*y),round(w*.66),round(h*(y+.035))),fill='#d5aa72')
    d.polygon(points([(.43,.77),(.57,.77),(.59,.93),(.41,.93)]),fill='#303c47',outline='#282333')
    d.rectangle((round(w*.46),round(h*.86),round(w*.54),round(h*.92)),fill='#ffe2ab')
    fin=Image.new('RGBA',(24,40)); f=ImageDraw.Draw(fin)
    f.polygon([(9,2),(15,7),(22,31),(7,24),(2,13)],fill='#7d8990',outline='#282333',width=2)
    f.line((9,9,17,27),fill='#d5aa72',width=3)
    for suffix,asset in [('',image),('-fin',fin)]:
        path=root/(name+suffix+'.png')
        if path.exists(): print('Preserved',path.name)
        else:
            with path.open('xb') as stream: asset.save(stream,format='PNG')
            print('Created',path.name)
