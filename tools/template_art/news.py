from common import *
W,H=912,570
r=random.Random(5)
d='<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1d1f24"/><stop offset="1" stop-color="#4a4d55"/></linearGradient><radialGradient id="lamp" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>'
b='<rect width="912" height="570" fill="url(#sky)"/>'
# alley walls (perspective)
b+='<polygon points="0,0 330,150 330,400 0,570" fill="#3a3c42"/><polygon points="912,0 590,150 590,400 912,570" fill="#2f3136"/>'
b+='<polygon points="330,150 590,150 590,400 330,400" fill="#55585f"/>'
# roofs with snow
b+='<polygon points="0,0 330,150 330,130 0,-30" fill="#e9e9e9"/><polygon points="912,0 590,150 590,130 912,-30" fill="#dcdcdc"/>'
b+='<polygon points="330,150 590,150 600,138 320,138" fill="#f2f2f2"/>'
# windows lit
for i in range(4):
    t=i/4; x=40+t*250; y0=120+t*70; h=90-50*t; w=40-22*t
    b+=f'<polygon points="{x},{y0} {x+w},{y0+w*0.45} {x+w},{y0+w*0.45+h} {x},{y0+h}" fill="#bdbdbd"/>'
    x2=912-40-t*250
    b+=f'<polygon points="{x2},{y0} {x2-w},{y0+w*0.45} {x2-w},{y0+w*0.45+h} {x2},{y0+h}" fill="#8e8e8e"/>'
b+='<rect x="400" y="230" width="40" height="60" fill="#c8c8c8"/><rect x="480" y="210" width="60" height="80" fill="#6c6e74"/>'
# ground snow
b+='<polygon points="0,570 330,400 590,400 912,570" fill="#e4e4e4"/>'
b+='<path d="M380 570 Q440 470 460 400" stroke="#c9c9c9" stroke-width="10" fill="none"/><path d="M520 570 Q480 470 470 400" stroke="#c9c9c9" stroke-width="8" fill="none"/>'
# lamp post
b+='<rect x="652" y="170" width="8" height="330" fill="#1b1c1f"/><rect x="640" y="160" width="32" height="18" fill="#1b1c1f"/><circle cx="656" cy="185" r="120" fill="url(#lamp)"/><circle cx="656" cy="182" r="9" fill="#fff"/>'
b+='<ellipse cx="656" cy="500" rx="120" ry="22" fill="#fff" opacity=".35"/>'
# snowflakes
for _ in range(420):
    x=r.uniform(0,912); y=r.uniform(0,570); rr=r.choice([1,1.2,1.6,2,2.6,3.2])
    b+=f'<circle cx="{x:.0f}" cy="{y:.0f}" r="{rr}" fill="#fff" opacity="{r.uniform(.5,.95):.2f}"/>'
render(svg(W,H,b,d),W,H,'news.webp',grain=9,blur=.7,gray=True)
