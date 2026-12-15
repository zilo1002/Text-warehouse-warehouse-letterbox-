from common import *
FONT='font-family="DejaVu Sans" letter-spacing="2"'
def figure(x,y,w,h,r):
    """A stylised portrait: woman in a leather jacket, arm raised over her head (greys)."""
    s=f'<svg x="{x}" y="{y}" width="{w}" height="{h}" viewBox="0 0 100 140" preserveAspectRatio="xMidYMid slice">'
    s+='<rect width="100" height="140" fill="#e8e8e6"/><rect x="60" width="40" height="140" fill="#d2d2cf"/>'
    s+='<path d="M32 96 Q32 60 34 50 Q38 30 52 30 Q68 30 70 50 Q72 70 70 96 Z" fill="#2a2622"/>'  # hair behind
    s+='<path d="M18 140 Q18 98 40 88 L62 88 Q86 98 86 140 Z" fill="#1c1c1c"/>'  # jacket
    s+='<path d="M41 88 L51 112 L61 88 Z" fill="#d6d3cf"/><path d="M46 92 L50 124 L38 140" fill="none" stroke="#444" stroke-width="1.3"/>'
    s+='<rect x="46" y="68" width="10" height="22" fill="#c4bdb5"/>'  # neck
    s+='<ellipse cx="51" cy="57" rx="11.5" ry="14.5" fill="#d3ccc4"/>'  # face
    s+='<path d="M39 56 Q40 40 52 40 Q64 40 63 56 Q58 46 50 47 Q44 48 39 56 Z" fill="#2a2622"/>'  # fringe
    s+='<path d="M45 57 l4 0 M54 57 l4 0" stroke="#3a3530" stroke-width="1.3"/><path d="M48.5 66 q2.5 1.4 5 0" stroke="#8a6f6a" stroke-width="1.5" fill="none"/>'
    s+='<path d="M66 94 Q84 72 78 44 Q74 28 60 26 L44 28 Q38 30 42 34 L58 34 Q68 38 68 50 Q70 70 60 90 Z" fill="#232323"/>'  # raised arm
    s+='<ellipse cx="42" cy="31" rx="6" ry="4.5" fill="#d3ccc4"/>'
    s+='</svg>'
    return s
def text_block(x,y,w,n,r,pitch=7,col='#9a9a98',wd=1.6):
    return rough_lines(x,x+w,y,y+n*pitch,pitch,col,wd,r,1,.6)
def page(x,y,w,h,fill='#efefed',shade='left'):
    g='pgL' if shade=='left' else 'pgR'
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{fill}"/><rect x="{x}" y="{y}" width="{w}" height="{h}" fill="url(#{g})"/>'
DEFS='<linearGradient id="pgL" x1="1" y1="0" x2="0" y2="0"><stop offset="0" stop-color="#000" stop-opacity=".22"/><stop offset=".12" stop-color="#000" stop-opacity="0"/></linearGradient><linearGradient id="pgR" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#000" stop-opacity=".22"/><stop offset=".12" stop-color="#000" stop-opacity="0"/></linearGradient><pattern id="dots" width="6" height="6" patternUnits="userSpaceOnUse"><circle cx="3" cy="3" r="1.1" fill="#8a8a88"/></pattern>'
def about_page(x,y,w,h,r):
    s=page(x,y,w,h,'#f1f1ef','right')
    cx=x+w/2
    s+=f'<line x1="{x+20}" y1="{y+28}" x2="{x+w-20}" y2="{y+28}" stroke="#555" stroke-width="1"/>'
    s+=f'<text x="{cx}" y="{y+52}" text-anchor="middle" font-size="{w*.07:.0f}" {FONT} fill="#222">ABOUT US</text>'
    s+=f'<text x="{cx}" y="{y+68}" text-anchor="middle" font-size="{w*.035:.0f}" {FONT} fill="#777">THE LOOKBOOK PROJECT</text>'
    s+=f'<line x1="{x+20}" y1="{y+80}" x2="{x+w-20}" y2="{y+80}" stroke="#555" stroke-width="1"/>'
    s+=text_block(x+22,y+96,w-44,8,r,7)
    s+=f'<path d="M{cx-30} {y+180} q10 -14 18 0 q8 14 16 -2 q8 -12 16 2 q6 8 12 0" stroke="#333" fill="none" stroke-width="1.4"/>'
    s+=f'<rect x="{x+20}" y="{y+h*.6}" width="{w*.45}" height="{h*.16}" fill="url(#dots)"/>'
    s+=f'<rect x="{x+w*.3}" y="{y+h*.7}" width="{w*.58}" height="{h*.14}" fill="#141414"/>'
    s+=f'<text x="{x+w*.59}" y="{y+h*.76}" text-anchor="middle" font-size="{w*.04:.0f}" {FONT} fill="#eee">PARK AVENUE NY.</text>'
    s+=f'<line x1="{x+w*.45}" y1="{y+h*.79}" x2="{x+w*.73}" y2="{y+h*.79}" stroke="#ddd" stroke-width="1.4"/>'
    return s
def photo_page(x,y,w,h,r):
    s=page(x,y,w,h,'#121212','left')
    s+=f'<rect x="{x+w*.18}" y="{y+h*.18}" width="{w*.6}" height="{h*.64}" fill="#f2f2f0"/>'
    s+=figure(x+w*.22,y+h*.21,w*.52,h*.58,r)
    s+=f'<rect x="{x+w*.52}" y="{y+h*.18}" width="{w*.26}" height="{h*.06}" fill="#121212"/>'
    s+=f'<text x="{x+w*.85}" y="{y+h*.92}" font-size="{w*.04:.0f}" {FONT} fill="#bbb">POR+</text>'
    return s
def spread():
    r=random.Random(6); W,H=1000,602
    b=concrete(W,H,r)
    # left magazine (cropped)
    b+=f'<rect x="-10" y="112" width="364" height="336" fill="#000" opacity=".18" transform="translate(4 6)"/>'
    b+=page(-10,112,180,336,'#ececea','left')
    for k in range(8): b+=f'<circle cx="0" cy="282" r="{70-k*8}" fill="none" stroke="#111" stroke-width="4"/>'
    b+=figure(-18,262,34,40,r)
    b+=page(170,112,180,336,'#f0f0ee','right')
    b+=f'<text x="260" y="160" text-anchor="middle" font-size="8" {FONT} fill="#222">CONTENT</text><line x1="190" y1="142" x2="330" y2="142" stroke="#555"/><line x1="190" y1="170" x2="330" y2="170" stroke="#555"/>'
    for k in range(3):
        yy=190+k*45
        b+=text_block(190,yy,55,3,r,6)+text_block(275,yy,55,3,r,6)
    b+='<line x1="260" y1="176" x2="260" y2="320" stroke="#666"/>'
    for i in range(22): b+=f'<rect x="{180+i*7.5:.1f}" y="330" width="3.6" height="114" fill="#111"/>'
    # middle magazine
    b+=f'<rect x="372" y="112" width="460" height="336" fill="#000" opacity=".2" transform="translate(4 6)"/>'
    b+=photo_page(372,112,236,336,r)+about_page(608,112,224,336,r)
    b+=page(842,112,170,336,'#efefed','left')+text_block(860,170,130,10,r,8)
    return svg(W,H,b,DEFS)
def open_mag():
    r=random.Random(7); W,H=600,1500
    b=concrete(W,H,r)
    b+='<rect x="-10" y="355" width="640" height="730" fill="#000" opacity=".25" transform="translate(6 8)"/>'
    b+=page(-10,355,300,730,'#ececea','left')
    b+='<rect x="-10" y="470" width="280" height="510" fill="#111"/><rect x="0" y="480" width="250" height="490" fill="#f4f4f2"/>'
    b+=figure(4,486,240,476,r)
    b+='<rect x="0" y="480" width="22" height="40" fill="#111"/><rect x="0" y="930" width="22" height="40" fill="#111"/>'
    b+=f'<text x="200" y="1010" font-size="13" {FONT} fill="#666">POR+</text><text x="200" y="1028" font-size="13" {FONT} fill="#666">ON</text>'
    b+=f'<text transform="translate(268 780) rotate(-90)" font-size="10" {FONT} fill="#888">SPRING / SUMMER</text>'
    b+=about_page(290,355,330,730,r)
    return svg(W,H,b,DEFS)
render(spread(),1000,602,'mag_spread.webp',grain=5,blur=.3)
render(open_mag(),600,1500,'mag_open.webp',grain=5,blur=.3)
