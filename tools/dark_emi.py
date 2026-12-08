"""Recolor EMI's GUI textures to Skyblock Dark UI's palette. Usage: dark_emi.py <emi gui dir> <out dir>"""
import sys, os
from PIL import Image
PTS = [(0, 0), (55, 6), (85, 28), (139, 28), (153, 33), (198, 40), (255, 67)]
def grey(v):
    for (a, x), (b, y) in zip(PTS, PTS[1:]):
        if v <= b:
            return round(x + (y - x) * (v - a) / (b - a))
    return 67
src, dst = sys.argv[1], sys.argv[2]
for f in os.listdir(src):
    if not f.endswith('.png') or f == 'microfont.png':
        continue
    im = Image.open(os.path.join(src, f)).convert('RGBA')
    px = im.load()
    for x in range(im.width):
        for y in range(im.height):
            r, g, b, a = px[x, y]
            if a and max(r, g, b) - min(r, g, b) < 12:
                v = grey((r + g + b) // 3)
                px[x, y] = (v, v, v, a)
    im.save(os.path.join(dst, f))
