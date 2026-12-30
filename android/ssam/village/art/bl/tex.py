from PIL import Image,ImageDraw,ImageFont,ImageFilter
import random,numpy as np,os
os.makedirs('t',exist_ok=True);F='/home/claude/ssam/android/ssam/app/src/main/res/font/gothic_medium.ttf';random.seed(4)
f=lambda s:ImageFont.truetype(F,s)
# 문제집 쪽: 우리가 지어낸 문제
Q=['다음 식을 전개하시오.','x의 값을 구하시오.','두 직선이 만나는 점은?','다음 중 옳은 것을 고르시오.','넓이가 가장 큰 것은?','규칙을 찾아 쓰시오.','원의 둘레를 구하시오.','기울기를 구하시오.']
E=['(x + 3)(x - 2)','2x + 5 = 17','y = 3x - 4','a² + 2ab + b²','x² - 7x + 12 = 0','(2a - 1)(a + 6)','y = -x + 9','3(x - 4) = 2x + 1']
def page(n,bg,ink,ac):
    W,H=1024,1448;im=Image.new('RGB',(W,H),bg);d=ImageDraw.Draw(im);d.rectangle((60,60,W-60,70),fill=ac);d.text((60,86),f'유형 {n}',font=f(40),fill=ac);d.line((W/2,150,W/2,H-80),fill=(190,185,178),width=2)
    k=0
    for c in range(2):
        y=170
        while y<H-240:
            x=70+c*480;d.text((x,y),f'{n*8+k:02d}',font=f(38),fill=ac);d.text((x+62,y+6),random.choice(Q),font=f(25),fill=ink);d.text((x+62,y+48),random.choice(E),font=f(34),fill=ink)
            if random.random()<.5:
                for i in range(5):d.text((x+62+i%3*120,y+100+i//3*38),f'{"①②③④⑤"[i]} {random.randint(-9,19)}',font=f(25),fill=ink)
                y+=70
            elif random.random()<.6:
                a,b=x+90,y+100;d.line((a,b+110,a+190,b+110),fill=ink,width=3);d.line((a,b+110,a+60,b),fill=ink,width=3);d.line((a+60,b,a+190,b+110),fill=ink,width=3);y+=110
            y+=160+random.randint(0,40);k+=1
    im.save(f't/page{n}.png')
page(1,(250,245,232),(38,36,46),(214,84,70));page(2,(247,246,240),(34,40,56),(58,120,160));page(3,(252,240,222),(48,38,42),(224,150,50))
# 모눈, 줄공책
im=Image.new('RGB',(1024,1024),(244,247,240));d=ImageDraw.Draw(im)
for i in range(0,1024,32):
    c=(150,196,190) if i%160 else (96,160,160);w=2 if i%160 else 4;d.line((i,0,i,1024),fill=c,width=w);d.line((0,i,1024,i),fill=c,width=w)
im.save('t/grid.png')
im=Image.new('RGB',(1024,1024),(251,248,238));d=ImageDraw.Draw(im)
for i in range(40,1024,56):d.line((0,i,1024,i),fill=(142,176,214),width=4)
d.line((120,0,120,1024),fill=(226,120,120),width=5);im.save('t/line.png')
# 자
im=Image.new('RGB',(4096,410),(242,190,70));d=ImageDraw.Draw(im)
for i in range(0,205):
    x=20+i*20;h=150 if i%10==0 else 105 if i%5==0 else 66;d.line((x,0,x,h),fill=(74,52,40),width=5)
    if i%10==0:d.text((x+8,150),str(i//10),font=f(70),fill=(74,52,40))
im.save('t/ruler.png')
# 불 켜진 책장 창
for n in range(3):
    W,H=512,640;a=np.zeros((H,W,3),float);yy,xx=np.mgrid[0:H,0:W];g=np.clip(1.15-np.hypot((xx-W*.5)/W,(yy-H*.2)/H)*.95,.25,1);a[:]=np.stack([255*g,190*g**1.25,96*g**1.7],-1);im=Image.fromarray(a.astype('uint8'));d=ImageDraw.Draw(im)
    for r in range(3):
        y=(r+1)*H//3-8;d.rectangle((0,y,W,y+12),fill=(74,34,22));x=6
        while x<W-26:
            w=random.randint(16,38);h=random.randint(90,160);q=random.random()
            if q<.86:c=random.choice([(120,44,34),(60,60,74),(146,84,34),(50,86,84),(96,40,64),(176,112,52)]);d.rectangle((x,y-h,x+w,y),fill=c);d.rectangle((x+3,y-h+18,x+w-3,y-h+24),fill=(230,180,110))
            x+=w+2
    im.filter(ImageFilter.GaussianBlur(1.6)).save(f't/win{n}.png')
# 나무, 골판지
r=np.random.default_rng(3)
def wood(c,n):
    a=np.zeros((1024,512,3));g=r.normal(0,1,(1,512));g=np.repeat(g,1024,0);g=np.asarray(Image.fromarray(((g-g.min())/(np.ptp(g))*255).astype('uint8')).filter(ImageFilter.GaussianBlur(1.4))).astype(float)/255;w=np.asarray(Image.fromarray(r.integers(0,255,(16,8),dtype='uint8')).resize((512,1024),3)).astype(float)/255
    a[:]=np.array(c);a*=(.72+.4*g+.16*w)[...,None];Image.fromarray(np.clip(a,0,255).astype('uint8')).save(f't/{n}.png')
wood((206,160,106),'wood');wood((120,78,54),'dwood')
