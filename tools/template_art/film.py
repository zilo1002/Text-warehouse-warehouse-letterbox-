from common import *
W,H=416,480
def lg(id,stops,x2=0,y2=1):
    st=''.join(f'<stop offset="{o}" stop-color="{c}"/>' for o,c in stops)
    return f'<linearGradient id="{id}" x1="0" y1="0" x2="{x2}" y2="{y2}">{st}</linearGradient>'
# 1: coffee by the rainy window
r=random.Random(1)
d=lg('sky',[(0,'#5d6b78'),(1,'#9aa6ad')])+lg('sill',[(0,'#a77b55'),(1,'#7a5538')])
b='<rect width="416" height="480" fill="url(#sky)"/>'
# blurred city lights
for _ in range(40):
    b+=f'<circle cx="{r.uniform(0,416):.0f}" cy="{r.uniform(150,330):.0f}" r="{r.uniform(4,16):.0f}" fill="{r.choice(["#e9c98a","#f1dcb0","#c9d3d6"])}" opacity="{r.uniform(.15,.45):.2f}"/>'
for _ in range(70):
    x=r.uniform(0,416); y=r.uniform(0,330); l=r.uniform(8,30)
    b+=f'<line x1="{x:.0f}" y1="{y:.0f}" x2="{x-2:.0f}" y2="{y+l:.0f}" stroke="#e8eef0" stroke-width="1.6" opacity=".55" stroke-linecap="round"/>'
    b+=f'<circle cx="{x-2:.0f}" cy="{y+l:.0f}" r="2.2" fill="#eef3f4" opacity=".6"/>'
b+='<rect x="0" y="0" width="416" height="480" fill="none" stroke="#e9e1d4" stroke-width="28"/>'
b+='<rect x="200" y="0" width="16" height="340" fill="#e9e1d4"/><rect x="0" y="160" width="416" height="12" fill="#e9e1d4"/>'
b+='<rect x="0" y="330" width="416" height="150" fill="url(#sill)"/><rect x="0" y="330" width="416" height="10" fill="#c79c72"/>'
# cup
b+='<ellipse cx="208" cy="452" rx="92" ry="16" fill="#5e4029" opacity=".5"/>'
b+='<ellipse cx="208" cy="446" rx="80" ry="14" fill="#f3efe7"/>'
b+='<path d="M150 360 L266 360 L256 432 Q208 450 160 432 Z" fill="#f6f2ea"/><path d="M266 375 q34 4 24 30 q-8 18 -30 14" fill="none" stroke="#f6f2ea" stroke-width="10"/>'
b+='<ellipse cx="208" cy="360" rx="58" ry="11" fill="#6b4124"/><ellipse cx="208" cy="360" rx="58" ry="11" fill="none" stroke="#f6f2ea" stroke-width="3"/>'
b+='<path d="M150 360 L160 432" stroke="#d9d2c6" stroke-width="5"/>'
for k,x in enumerate([190,210,230]):
    b+=f'<path d="M{x} 345 q-12 -22 0 -40 q12 -18 0 -40" fill="none" stroke="#ffffff" stroke-width="4" opacity=".45" stroke-linecap="round"/>'
render(svg(W,H,b,d),W,H,'film1.webp',grain=7,blur=.6)
# 2: car parked in the sun
r=random.Random(2)
d=lg('wall',[(0,'#e9c38f'),(1,'#d9a46c')])+lg('road',[(0,'#8d7f72'),(1,'#5f544a')])
b='<rect width="416" height="480" fill="url(#wall)"/>'
for i in range(3):
    x=40+i*130
    b+=f'<rect x="{x}" y="40" width="80" height="120" fill="#b8835a"/><rect x="{x+6}" y="46" width="68" height="108" fill="#5b4a43"/><line x1="{x+40}" y1="46" x2="{x+40}" y2="154" stroke="#b8835a" stroke-width="4"/>'
b+='<polygon points="0,0 416,0 416,120 0,300" fill="#7a5a44" opacity=".28"/>'
b+='<rect x="0" y="300" width="416" height="180" fill="url(#road)"/><rect x="0" y="292" width="416" height="12" fill="#cdb79c"/>'
b+='<polygon points="40,410 380,410 300,470 0,470" fill="#3e352e" opacity=".45"/>'
# car body
b+='<path d="M50 390 Q52 350 90 345 L130 300 Q140 290 160 290 L270 290 Q290 290 300 302 L335 345 Q372 350 372 390 L372 405 L50 405 Z" fill="#4f8a86"/>'
b+='<path d="M142 305 L162 298 L215 298 L215 345 L120 345 Z" fill="#cfe0dc"/><path d="M225 298 L272 298 Q285 300 292 310 L318 345 L225 345 Z" fill="#cfe0dc"/>'
b+='<rect x="50" y="368" width="322" height="8" fill="#3c6e6a"/>'
for cx in [120,300]:
    b+=f'<circle cx="{cx}" cy="405" r="30" fill="#2b2622"/><circle cx="{cx}" cy="405" r="13" fill="#c9c2b8"/>'
b+='<rect x="340" y="352" width="22" height="10" rx="3" fill="#f4e3b0"/><rect x="52" y="356" width="14" height="10" rx="3" fill="#d8644a"/>'
b+='<path d="M150 300 L215 300 L215 340 L130 340 Z" fill="#ffffff" opacity=".25"/>'
render(svg(W,H,b,d),W,H,'film2.webp',grain=7,blur=.5)
# 3: end of the pier at dusk
d=lg('sky',[(0,'#3d4a72'),(.45,'#c9707a'),(.72,'#f0a66a'),(1,'#f6cf8f')])+lg('sea',[(0,'#e7a271'),(1,'#3b3f5c')])
b='<rect width="416" height="290" fill="url(#sky)"/><circle cx="270" cy="270" r="34" fill="#fbe2a6"/>'
b+='<rect y="282" width="416" height="198" fill="url(#sea)"/>'
r=random.Random(3)
for _ in range(60):
    y=r.uniform(290,470); x=r.uniform(0,416); l=r.uniform(10,40)
    b+=f'<line x1="{x:.0f}" y1="{y:.0f}" x2="{x+l:.0f}" y2="{y:.0f}" stroke="#fbe2a6" stroke-width="2" opacity="{.15+.4*(1-(y-290)/190):.2f}"/>'
b+='<polygon points="198,284 218,284 330,480 86,480" fill="#4a3426"/>'
for i in range(12):
    t=i/11; y=284+t*196; xl=198-112*t; xr=218+112*t
    b+=f'<line x1="{xl:.0f}" y1="{y:.0f}" x2="{xr:.0f}" y2="{y:.0f}" stroke="#2f2119" stroke-width="{1+3*t:.1f}"/>'
for i in range(7):
    t=(i+1)/7; y=284+t*196; xl=198-112*t; xr=218+112*t; h=8+60*t
    b+=f'<line x1="{xl:.0f}" y1="{y:.0f}" x2="{xl:.0f}" y2="{y-h:.0f}" stroke="#2f2119" stroke-width="{1+4*t:.1f}"/><line x1="{xr:.0f}" y1="{y:.0f}" x2="{xr:.0f}" y2="{y-h:.0f}" stroke="#2f2119" stroke-width="{1+4*t:.1f}"/>'
b+='<path d="M60 120 q10 -8 20 0 q10 -8 20 0" fill="none" stroke="#2e2a3a" stroke-width="3"/><path d="M110 90 q7 -6 14 0 q7 -6 14 0" fill="none" stroke="#2e2a3a" stroke-width="2.4"/>'
render(svg(W,H,b,d),W,H,'film3.webp',grain=7,blur=.5)
# 4: fallen leaves along the street
d=lg('sky',[(0,'#f3e3c4'),(1,'#e6cfa4')])+lg('road',[(0,'#a28f78'),(1,'#7c6a58')])
b='<rect width="416" height="480" fill="url(#sky)"/>'
b+='<polygon points="190,200 226,200 416,480 0,480" fill="url(#road)"/>'
b+='<polygon points="0,200 190,200 0,480" fill="#b8a184"/><polygon points="226,200 416,200 416,480" fill="#b8a184"/>'
r=random.Random(4)
for side in (-1,1):
    for i in range(6):
        t=i/5; x=208+side*(30+190*t); y=205+t*150; h=40+200*t
        b+=f'<rect x="{x-2-4*t:.0f}" y="{y-h*0.4:.0f}" width="{4+8*t:.0f}" height="{h*0.4+20*t:.0f}" fill="#5a4030"/>'
        for _ in range(int(14+30*t)):
            rr=6+22*t*r.random()
            b+=f'<circle cx="{x+r.uniform(-1,1)*(20+70*t):.0f}" cy="{y-h*0.4-r.uniform(0,1)*(20+80*t):.0f}" r="{rr:.0f}" fill="{r.choice(["#e0a33a","#d4822e","#e9c15a","#c76a2c"])}" opacity=".85"/>'
for _ in range(260):
    y=r.uniform(210,480); t=(y-200)/280; x=208+r.uniform(-1,1)*(30+220*t); s=2+6*t
    b+=f'<ellipse cx="{x:.0f}" cy="{y:.0f}" rx="{s:.1f}" ry="{s*.55:.1f}" transform="rotate({r.uniform(0,180):.0f} {x:.0f} {y:.0f})" fill="{r.choice(["#e0a33a","#d4822e","#e9c15a","#b8572a"])}"/>'
render(svg(W,H,b,d),W,H,'film4.webp',grain=7,blur=.5)
