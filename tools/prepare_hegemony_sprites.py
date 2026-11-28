"""Export new imagegen artwork and simple native team/thruster masks; never overwrite an asset."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT = Path(__file__).resolve().parents[1]
CORE = ROOT / 'tools/art-sources/hegemony-core-generated.png'
UNIT = ROOT / 'tools/art-sources/praetor-generated.png'
BASE = ROOT / 'sprites/blocks/storage/aravis'
AIR = ROOT / 'sprites/units/aravis'
OUTPUTS = [BASE / ('core-hegemony' + suffix + '.png') for suffix in ('', '-team', '-thruster1', '-thruster2')]
OUTPUTS += [AIR / ('aravis-praetor' + suffix + '.png') for suffix in ('', '-cell')]

def export(path, size, inset=0):
    image = Image.open(path).convert('RGBA')
    alpha = image.getchannel('A').point(lambda value: 255 if value >= 128 else 0)
    image.putalpha(alpha)
    image = image.crop(alpha.getbbox())
    image.thumbnail((size - 2 * inset, size - 2 * inset), Image.Resampling.NEAREST)
    alpha = image.getchannel('A')
    image = image.convert('RGB').quantize(colors=16, dither=Image.Dither.NONE).convert('RGBA')
    image.putalpha(alpha)
    canvas = Image.new('RGBA', (size, size))
    canvas.alpha_composite(image, ((size-image.width)//2, (size-image.height)//2))
    return canvas

def main():
    for path in OUTPUTS:
        if path.exists():
            raise SystemExit('Refusing to overwrite '+str(path.relative_to(ROOT)))
    BASE.mkdir(parents=True, exist_ok=True); AIR.mkdir(parents=True, exist_ok=True)
    export(CORE,160).save(OUTPUTS[0]); export(UNIT,80,4).save(OUTPUTS[4])
    team = Image.new('RGBA',(160,160)); draw = ImageDraw.Draw(team)
    draw.polygon([(80,68),(92,80),(80,92),(68,80)],fill='white')
    for x in (16,143):
        for y in (16,143):draw.rectangle((x-2,y-2,x+2,y+2),fill='white')
    team.save(OUTPUTS[1])
    for index in (0,1):
        frame=Image.new('RGBA',(256,128));draw=ImageDraw.Draw(frame)
        draw.polygon([(214,25),(224,19),(234,29),(234,99),(224,109),(214,103)],fill='#555964')
        draw.rectangle((216,31,226,97),fill='#92969e' if index==0 else '#b2b5bc')
        draw.rectangle((227,36,231,92),fill='#ffcf87')
        frame.save(OUTPUTS[2+index])
    cell=Image.new('RGBA',(80,80));ImageDraw.Draw(cell).polygon([(40,34),(46,40),(40,46),(34,40)],fill='white');cell.save(OUTPUTS[5])
    for path in OUTPUTS:print(path.relative_to(ROOT))
if __name__=='__main__':main()
