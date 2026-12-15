from common import *
W,H=912,570
r=random.Random(5)
d='<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1d1f24"/><stop offset="1" stop-color="#4a4d55"/></linearGradient><radialGradient id="lamp" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>'
b='<rect width="912" height="570" fill="url(#sky)"/>'
VX,VY=470,250
# buildings on both sides, in perspective
def facade(side):
    s=''
    xo=0 if side<0 else 912
    for k in range(5):
        t0=k/5; t1=(k+1)/5
        x0=xo+(VX-xo)*t0*0.85; x1=xo+(VX-xo)*t1*0.85
        top0=-40+(VY-120+40)*t0; top1=-40+(VY-120+40)*t1
        bot0=570+(VY+40-570)*t0; bot1=570+(VY+40-570)*t1
        shade=['#2b2d32','#33363c','#2e3035','#373a40','#30333a'][k]
        s+=f'<polygon points="{x0:.0f},{top0:.0f} {x1:.0f},{top1:.0f} {x1:.0f},{bot1:.0f} {x0:.0f},{bot0:.0f}" fill="{shade}"/>'
        s+=f'<polygon points="{x0:.0f},{top0:.0f} {x1:.0f},{top1:.0f} {x1:.0f},{top1+8:.0f} {x0:.0f},{top0+14:.0f}" fill="#e6e6e6"/>'
        for j in range(3):
            fy=0.25+j*0.2; wx=x0+(x1-x0)*0.3; ww=(x1-x0)*0.35
            y0=top0+(bot0-top0)*fy; y1=top1+(bot1-top1)*fy
            h0=(bot0-top0)*0.1; h1=(bot1-top1)*0.1
            lit='#d8d2b8' if (k+j+side)%3==0 else '#55585e'
            s+=f'<polygon points="{wx:.0f},{y0+(y1-y0)*0.3:.0f} {wx+ww:.0f},{y0+(y1-y0)*0.65:.0f} {wx+ww:.0f},{y0+(y1-y0)*0.65+h1:.0f} {wx:.0f},{y0+(y1-y0)*0.3+h0:.0f}" fill="{lit}"/>'
    return s
b+=facade(-1)+facade(1)
b+=f'<polygon points="0,570 {VX-60},{VY+40} {VX+60},{VY+40} 912,570" fill="#d9d9d9"/>'
b+=f'<polygon points="260,570 {VX-12},{VY+40} {VX+12},{VY+40} 650,570" fill="#bdbdbd"/>'
# street lamps on the right
for k,(x,y,h) in enumerate([(700,170,330),(600,210,190),(545,232,110)]):
    b+=f'<rect x="{x-3}" y="{y}" width="{6-k}" height="{h}" fill="#151618"/><circle cx="{x}" cy="{y}" r="{60-k*16}" fill="url(#lamp)"/><circle cx="{x}" cy="{y}" r="{8-k*2}" fill="#fff"/>'
    b+=f'<ellipse cx="{x}" cy="{y+h}" rx="{70-k*20}" ry="{12-k*3}" fill="#fff" opacity=".3"/>'
# a person with an umbrella
px,py=560,470
b+=f'<path d="M{px-46} {py-118} Q{px} {py-170} {px+46} {py-118} Z" fill="#141518"/><line x1="{px}" y1="{py-150}" x2="{px}" y2="{py-80}" stroke="#141518" stroke-width="3"/>'
b+=f'<path d="M{px-14} {py-104} L{px+14} {py-104} L{px+20} {py-30} L{px-20} {py-30} Z" fill="#1c1d21"/><circle cx="{px}" cy="{py-112}" r="10" fill="#1c1d21"/>'
b+=f'<rect x="{px-14}" y="{py-32}" width="9" height="34" fill="#1c1d21"/><rect x="{px+4}" y="{py-32}" width="9" height="30" fill="#1c1d21"/>'
b+=f'<ellipse cx="{px+30}" cy="{py+2}" rx="44" ry="6" fill="#555" opacity=".35"/>'
for k in range(9):
    b+=f'<ellipse cx="{px-6+(k%2)*14}" cy="{py+20+k*12}" rx="4" ry="2" fill="#9a9a9a" opacity=".6"/>'
for _ in range(480):
    x=r.uniform(0,912); y=r.uniform(0,570); rr=r.choice([1,1.2,1.6,2,2.6,3.2])
    b+=f'<circle cx="{x:.0f}" cy="{y:.0f}" r="{rr}" fill="#fff" opacity="{r.uniform(.5,.95):.2f}"/>'
render(svg(W,H,b,d),W,H,'news.webp',grain=9,blur=.7,gray=True)
