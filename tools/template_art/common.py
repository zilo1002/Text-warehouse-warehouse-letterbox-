import cairosvg, io, random, math
from PIL import Image, ImageFilter
import numpy as np
def render(svg, w, h, out, grain=6, blur=0, quality=84, gray=False):
    png = cairosvg.svg2png(bytestring=svg.encode(), output_width=w, output_height=h)
    im = Image.open(io.BytesIO(png)).convert('RGB')
    if blur: im = im.filter(ImageFilter.GaussianBlur(blur))
    if grain:
        a = np.asarray(im).astype(np.int16)
        n = np.random.default_rng(3).normal(0, grain, a.shape[:2])[..., None]
        a = np.clip(a + n, 0, 255).astype(np.uint8); im = Image.fromarray(a)
    if gray: im = im.convert('L').convert('RGB')
    im.save(out, 'WEBP', quality=quality, method=6)
    im.save(out.replace('.webp', '.png'))
    return im
def svg(w, h, body, defs=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}"><defs>{defs}</defs>{body}</svg>'
def rough_lines(x0, x1, y0, y1, pitch, color, width, rnd, op=1.0, minlen=0.4):
    s = ''
    y = y0
    while y < y1:
        l = (x1 - x0) * (minlen + (1 - minlen) * rnd.random())
        s += f'<line x1="{x0}" y1="{y:.1f}" x2="{x0 + l:.1f}" y2="{y:.1f}" stroke="{color}" stroke-width="{width}" opacity="{op}"/>'
        y += pitch
    return s
def concrete(w, h, rnd, base='#B9B8B4'):
    s = f'<rect width="{w}" height="{h}" fill="{base}"/>'
    for _ in range(int(w*h/900)):
        x, y = rnd.random()*w, rnd.random()*h; r = rnd.random()*2.2+.3
        c = rnd.choice(['#a5a4a0', '#cfcecb', '#9a9995', '#d8d7d3'])
        s += f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r:.1f}" fill="{c}" opacity="{.25+rnd.random()*.4:.2f}"/>'
    for _ in range(int(w*h/40000)+3):
        x, y = rnd.random()*w, rnd.random()*h
        pts = ' '.join(f'{x+i*rnd.uniform(4,14):.0f},{y+rnd.uniform(-4,4)+i*rnd.uniform(-3,3):.0f}' for i in range(rnd.randint(4,9)))
        s += f'<polyline points="{pts}" fill="none" stroke="#8f8e8a" stroke-width=".8" opacity=".5"/>'
    return s
