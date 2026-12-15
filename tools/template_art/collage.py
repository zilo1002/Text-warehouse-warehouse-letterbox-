from common import *
F='font-family="DejaVu Serif"'
FS='font-family="DejaVu Sans"'
def rot(x,y,a,inner): return f'<g transform="rotate({a} {x} {y})">{inner}</g>'
def shadow(x,y,w,h,op=.22): return f'<rect x="{x+4}" y="{y+6}" width="{w}" height="{h}" fill="#3b2d1f" opacity="{op}" filter="url(#bl)"/>'
def paper_bg(W,H,r,base,spots):
    s=f'<rect width="{W}" height="{H}" fill="{base}"/>'
    for _ in range(140):
        s+=f'<circle cx="{r.uniform(0,W):.0f}" cy="{r.uniform(0,H):.0f}" r="{r.uniform(10,60):.0f}" fill="{r.choice(spots)}" opacity="{r.uniform(.05,.18):.2f}"/>'
    return s
def leaf(cx,cy,l,a,col,vein='#e8efd8'):
    s=f'<path d="M0 0 Q{l*.35} {-l*.22} {l} 0 Q{l*.35} {l*.22} 0 0 Z" fill="{col}"/><line x1="0" y1="0" x2="{l}" y2="0" stroke="{vein}" stroke-width="1.6"/>'
    for k in range(1,6):
        x=l*k/6.5; s+=f'<line x1="{x:.0f}" y1="0" x2="{x+l*.08:.0f}" y2="{-l*.12:.0f}" stroke="{vein}" stroke-width="1"/><line x1="{x:.0f}" y1="0" x2="{x+l*.08:.0f}" y2="{l*.12:.0f}" stroke="{vein}" stroke-width="1"/>'
    return f'<g transform="translate({cx} {cy}) rotate({a})">{s}</g>'
def fern(cx,cy,l,a,col):
    s=f'<path d="M0 0 Q{l*.5} {-l*.08} {l} 0" stroke="{col}" stroke-width="2.4" fill="none"/>'
    for k in range(1,14):
        x=l*k/14; w=l*.16*(1-k/15)
        s+=f'<ellipse cx="{x:.0f}" cy="{-w*.6:.0f}" rx="{w*.35:.1f}" ry="{w*.8:.1f}" transform="rotate(30 {x:.0f} {-w*.6:.0f})" fill="{col}"/><ellipse cx="{x:.0f}" cy="{w*.6:.0f}" rx="{w*.35:.1f}" ry="{w*.8:.1f}" transform="rotate(-30 {x:.0f} {w*.6:.0f})" fill="{col}"/>'
    return f'<g transform="translate({cx} {cy}) rotate({a})">{s}</g>'
def ticket(x,y,w,h,a,fill,ink,t1,t2,num):
    s=shadow(x,y,w,h)+f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{fill}"/>'
    s+=f'<rect x="{x+6}" y="{y+6}" width="{w-12}" height="{h-12}" fill="none" stroke="{ink}" stroke-width="1.5"/>'
    s+=f'<text x="{x+w/2}" y="{y+h*.42}" text-anchor="middle" font-size="{h*.2:.0f}" {F} font-weight="bold" fill="{ink}">{t1}</text>'
    s+=f'<text x="{x+w/2}" y="{y+h*.66}" text-anchor="middle" font-size="{h*.12:.0f}" {FS} fill="{ink}">{t2}</text>'
    s+=f'<text x="{x+w/2}" y="{y+h*.86}" text-anchor="middle" font-size="{h*.1:.0f}" {FS} fill="{ink}">No {num}</text>'
    return rot(x+w/2,y+h/2,a,s)
def stamp(x,y,w,h,a,fill,inner,val):
    s=shadow(x,y,w,h,.18)+f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#f7f2e6"/>'
    for k in range(int(w/8)):
        s+=f'<circle cx="{x+4+k*8}" cy="{y}" r="2.6" fill="#d9cdb6"/><circle cx="{x+4+k*8}" cy="{y+h}" r="2.6" fill="#d9cdb6"/>'
    s+=f'<rect x="{x+7}" y="{y+7}" width="{w-14}" height="{h-14}" fill="{fill}"/>'+inner
    s+=f'<text x="{x+w-10}" y="{y+h-12}" text-anchor="end" font-size="{h*.14:.0f}" {F} fill="#f7f2e6">{val}</text>'
    return rot(x+w/2,y+h/2,a,s)
def tape(cx,cy,w,h,a,col,op=.65):
    return rot(cx,cy,a,f'<rect x="{cx-w/2}" y="{cy-h/2}" width="{w}" height="{h}" fill="{col}" opacity="{op}"/>')
DEFS='<filter id="bl"><feGaussianBlur stdDeviation="3"/></filter>'
def green():
    r=random.Random(9); W,H=900,840
    b=paper_bg(W,H,r,'#e9e2cf',['#c9bb98','#f6f1e2','#b7c2a0'])
    # big sheet of botanical paper
    b+=rot(450,420,-3,shadow(80,60,520,660)+'<rect x="80" y="60" width="520" height="660" fill="#f3eedf"/>'+rough_lines(120,560,120,700,22,'#cfc6ae',1.2,r,1,.9))
    b+=leaf(170,560,330,-58,'#4f7a52')+leaf(240,620,260,-80,'#6f9466')+fern(560,760,420,-120,'#3f6847')
    # green paper block
    b+=rot(690,240,6,shadow(560,90,280,300)+'<rect x="560" y="90" width="280" height="300" fill="#5f8a6a"/>'+rough_lines(580,820,120,370,18,'#7fa486',1,r,1,.7))
    # lace doily
    s=''
    for k in range(24):
        a=k*15; s+=f'<ellipse cx="0" cy="-92" rx="16" ry="26" fill="#fbf8f0" transform="rotate({a})"/>'
    s+='<circle r="92" fill="#fbf8f0"/>'
    for k in range(3): s+=f'<circle r="{78-k*20}" fill="none" stroke="#d9d0bd" stroke-width="2" stroke-dasharray="4 5"/>'
    b+=f'<g transform="translate(250 230)" opacity=".95">{s}</g>'
    b+=leaf(220,260,150,-20,'#88a878')
    b+=ticket(600,450,250,120,-8,'#9cb58f','#2f4d36','ADMIT ONE','BOTANIC GARDEN','0427')
    b+=ticket(470,640,230,110,10,'#e4ddb8','#3f5a3c','NATURE','FIELD NOTES','1215')
    # stamp with a deer
    deer='<path d="M0 30 L4 8 Q6 -2 14 -2 L24 -8 L22 -16 L26 -10 L30 -18 L30 -8 Q34 -4 30 0 L26 2 L28 30 L24 30 L22 10 L10 10 L8 30 Z" fill="#f2ecd9"/>'
    b+=stamp(110,610,130,160,-6,'#3f6b4e','<path d="M140 700 Q175 640 210 700 Z" fill="#f2ecd9"/><rect x="168" y="698" width="14" height="40" fill="#f2ecd9"/><circle cx="160" cy="688" r="5" fill="#3f6b4e"/><circle cx="188" cy="680" r="4" fill="#3f6b4e"/>','25')
    b+=stamp(700,40,110,130,8,'#86a37a',leaf(735,120,60,-60,'#e8efd8','#86a37a'),'8')
    b+=tape(450,70,160,34,-8,'#cfe0c4')+tape(700,440,140,30,20,'#e9e1b8')+tape(160,600,120,28,-30,'#cfe0c4')
    # small round label
    b+=rot(380,520,0,'<circle cx="380" cy="520" r="52" fill="#f6efd9" stroke="#3f6847" stroke-width="3"/>'+f'<text x="380" y="516" text-anchor="middle" font-size="18" {F} fill="#3f6847">FERN</text><text x="380" y="540" text-anchor="middle" font-size="12" {FS} fill="#3f6847">No. 18</text>')
    return svg(W,H,b,DEFS)
def travel():
    r=random.Random(10); W,H=900,700
    b=paper_bg(W,H,r,'#e4d7bd',['#c7b28a','#f3ead6','#b9a37c'])
    # map
    m='<rect x="40" y="40" width="560" height="430" fill="#dfe3d2"/>'
    for k in range(11):
        y0=70+k*38; ph=r.uniform(0,6); amp=r.uniform(6,16)
        pts=' '.join(f'{40+i*10},{y0+amp*math.sin(ph+i*.18):.0f}' for i in range(57))
        m+=f'<polyline points="{pts}" fill="none" stroke="#c4b48f" stroke-width="1.6"/>'
    for k in range(6):
        x0=90+k*95
        m+=f'<line x1="{x0}" y1="40" x2="{x0+r.uniform(-40,40):.0f}" y2="470" stroke="#d1c3a2" stroke-width="2.4"/>'
    m+='<path d="M40 300 Q160 240 260 300 T470 260 T600 320" fill="none" stroke="#8fb3c4" stroke-width="14" opacity=".8"/>'
    m+='<path d="M100 470 L180 380 L300 360 L380 220 L520 120" fill="none" stroke="#b5523b" stroke-width="3" stroke-dasharray="10 7"/>'
    for x,y in [(180,380),(300,360),(380,220),(520,120)]: m+=f'<circle cx="{x}" cy="{y}" r="7" fill="#b5523b"/>'
    m+=f'<text x="60" y="80" font-size="22" {F} fill="#6f6049">CARTE DU VOYAGE</text>'
    b+=rot(320,255,-4,shadow(40,40,560,430)+m)
    # postcard with mountain
    pc='<rect x="520" y="230" width="330" height="230" fill="#fbf6ea"/><rect x="535" y="245" width="300" height="200" fill="#a9c3c8"/>'
    pc+='<polygon points="535,445 640,320 700,380 760,300 835,400 835,445" fill="#5e7f7a"/><polygon points="640,320 660,345 622,342" fill="#fbf6ea"/><polygon points="760,300 782,330 740,326" fill="#fbf6ea"/>'
    pc+='<circle cx="790" cy="280" r="20" fill="#f3d9a2"/>'
    b+=rot(685,345,6,shadow(520,230,330,230)+pc)
    b+=ticket(90,470,300,140,-7,'#f0e3c2','#7a3d2e','TICKET','EXPRESS · CAR 07','0312')
    b+=ticket(440,500,280,130,5,'#d9b59a','#5a2f24','BOARDING','GATE 12 · 07:40','2611')
    b+=stamp(700,40,130,150,10,'#b5523b','<polygon points="730,150 765,80 800,150" fill="#f3e3c6"/><circle cx="790" cy="90" r="10" fill="#f3e3c6"/>','40')
    b+=stamp(40,360,110,130,-10,'#4f6f8a','<path d="M60 430 Q95 380 130 430" stroke="#f3e3c6" stroke-width="6" fill="none"/>','12')
    # compass
    c='<circle cx="0" cy="0" r="62" fill="#f6eedb" stroke="#6f6049" stroke-width="3"/><polygon points="0,-52 9,0 0,52 -9,0" fill="#b5523b"/><polygon points="0,-52 9,0 -9,0" fill="#6f6049"/>'
    c+=f'<text x="0" y="-36" text-anchor="middle" font-size="14" {FS} fill="#6f6049">N</text>'
    b+=f'<g transform="translate(790 600)">{c}</g>'
    b+='<path d="M0 640 Q200 600 380 650 T900 620" stroke="#a88a5c" stroke-width="3" fill="none"/>'
    b+=tape(330,40,150,32,-6,'#e9c9c0')+tape(600,230,130,30,30,'#e9e1b8')+tape(240,470,120,28,-20,'#e9c9c0')
    return svg(W,H,b,DEFS)
render(green(),900,840,'collage_green.webp',grain=6,blur=.4)
render(travel(),900,700,'collage_travel.webp',grain=6,blur=.4)
