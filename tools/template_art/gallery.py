from common import *
W,H=824,1024
r=random.Random(8)
d='''<linearGradient id="wall" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#c9cfbf"/><stop offset="1" stop-color="#b5bcab"/></linearGradient>
<linearGradient id="floor" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#9c7a58"/><stop offset="1" stop-color="#7d5e42"/></linearGradient>
<linearGradient id="chair" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#b3ab9f"/><stop offset="1" stop-color="#8f877c"/></linearGradient>
<clipPath id="c"><rect width="824" height="1024"/></clipPath><clipPath id="ch"><path d="M150 520 Q140 450 200 440 L470 440 Q520 445 515 520 L520 600 Q575 600 560 640 L550 760 L545 800 Q335 815 125 800 L120 760 L110 640 Q95 600 140 600 Z"/></clipPath>'''
b='<g clip-path="url(#c)"><rect width="824" height="1024" fill="url(#wall)"/>'
# corner and side wall
b+='<polygon points="600,0 824,0 824,1024 600,880" fill="#bfc6b4"/><line x1="600" y1="0" x2="600" y2="880" stroke="#a9b09f" stroke-width="3"/>'
# window on side wall
b+='<polygon points="650,40 800,10 800,600 650,560" fill="#e6dcc4"/>'
b+='<polygon points="668,62 784,40 784,560 668,530" fill="#f4ecd6"/>'
for i in range(40):
    y=62+i*12.2; y2=40+i*12.8
    b+=f'<line x1="668" y1="{y:.0f}" x2="784" y2="{y2:.0f}" stroke="#c9a77d" stroke-width="5"/>'
b+='<polygon points="640,560 810,600 810,620 640,580" fill="#ddd2bb"/>'
# baseboard + floor
b+='<polygon points="0,840 600,840 824,980 824,1024 0,1024" fill="url(#floor)"/>'
b+='<rect x="0" y="815" width="600" height="25" fill="#d8dccd"/><polygon points="600,815 824,950 824,975 600,840" fill="#cfd4c4"/>'
for i in range(9):
    b+=f'<line x1="{-200+i*120}" y1="1024" x2="{80+i*70}" y2="842" stroke="#6d5139" stroke-width="2" opacity=".6"/>'
# rug
b+='<polygon points="110,890 720,890 824,1024 20,1024" fill="#a98d63" opacity=".9"/>'
for _ in range(500):
    x=r.uniform(40,800); y=r.uniform(895,1020)
    b+=f'<line x1="{x:.0f}" y1="{y:.0f}" x2="{x+r.uniform(-5,5):.0f}" y2="{y+4:.0f}" stroke="#8c7350" stroke-width="1.4" opacity=".6"/>'
# light stripes on back wall (from blinds)
for i in range(14):
    y=140+i*26
    b+=f'<polygon points="80,{y} 470,{y-60} 470,{y-48} 80,{y+12}" fill="#fbf4df" opacity=".55"/>'
# armchair
b+='<path d="M150 520 Q140 450 200 440 L470 440 Q520 445 515 520 L520 640 L140 640 Z" fill="url(#chair)"/>'  # back
b+='<path d="M110 640 Q95 600 130 585 Q170 575 190 610 L190 760 L120 760 Z" fill="#a39b8f"/>'  # left arm
b+='<path d="M560 640 Q575 600 540 585 Q500 575 480 610 L480 760 L550 760 Z" fill="#9a9286"/>'  # right arm
b+='<path d="M180 625 Q330 600 490 625 L500 725 Q330 705 170 725 Z" fill="#b9b1a5"/>'  # seat
b+='<path d="M120 720 L550 720 L545 800 Q335 815 125 800 Z" fill="#8f877b"/>'  # front
for x,y2 in [(150,880),(520,880),(210,830),(470,830)]:
    b+=f'<path d="M{x-8} 795 L{x+8} 795 L{x+4} {y2} L{x-3} {y2} Z" fill="#5a4636"/>'
# folded blanket
b+='<path d="M230 650 Q330 615 440 640 L445 690 Q335 670 228 698 Z" fill="#f1ebdd"/><path d="M228 698 Q335 670 445 690 L440 705 Q335 690 232 712 Z" fill="#e0d7c4"/>'
b+='<path d="M235 668 Q335 642 440 662" stroke="#d6ccb6" stroke-width="3" fill="none"/>'
# light stripes across chair
b+='<g clip-path="url(#ch)">'
for i in range(12):
    x=150+i*36
    b+=f'<polygon points="{x},450 {x+14},450 {x+110},800 {x+96},800" fill="#fff6dc" opacity=".3"/>'
b+='</g>'
# brush texture
for _ in range(700):
    x=r.uniform(0,824); y=r.uniform(0,840); l=r.uniform(10,40)
    b+=f'<line x1="{x:.0f}" y1="{y:.0f}" x2="{x+l:.0f}" y2="{y-l*.3:.0f}" stroke="{r.choice(["#d9ddd0","#a7ae9d","#c3c9b8"])}" stroke-width="2" opacity=".35"/>'
b+='</g>'
render(svg(W,H,b,d),W,H,'gallery.webp',grain=6,blur=.8)
