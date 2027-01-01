# 조각 굽기: python3 bake.py 마을 나올폴더 [이름,이름...]  (STEP=i/n 이면 나눠 굽는다)
import os,sys;THEME=sys.argv[1];OUT=sys.argv[2];H_=os.path.dirname(os.path.abspath(__file__))
def load(theme):
    g=globals();rd=lambda p:compile(open(os.path.join(H_,p)).read(),p,'exec')
    exec(rd('../toy/kit.py'),g);exec(rd('core.py'),g);g['PIECE']={}
    def piece(f):PIECE[f.__name__]=f;return f
    g['piece']=piece;was=dict(g);exec(rd(theme+'.py'),g);mine={k:v for k,v in g.items() if was.get(k) is not v};exec(rd('../toy/pieces.py'),g);g.update(mine);g['PIECES']();common()
def common():
    '''모든 마을이 함께 고쳐 쓰는 조각'''
    PIECE['i_robot']=lambda:(disc(.06,0,.62,'maple2'),tube0([(.42*a,.42*b,.062) for a,b in circ(1,40)],.022,'yellow',True))
    def pool1():
        # 가장자리를 넘어 떨어지는 물: 결마다 길이와 굽이가 다르다
        rods=globals()['rod'];globals()['rod']=lambda a,b,*k,**q:None if V(a).x>.94 and V(b).z<-1 else rods(a,b,*k,**q)
        try:pool_(1)
        finally:globals()['rod']=rods
        random.seed(4);n=15
        for i in range(n):
            y=-.72+1.44*i/(n-1);L=4.5+random.uniform(-.5,.7);ph=i*1.3;m=('water','blue','water','white','water')[i%5];P=[(.965+.07*min(1,t*3)+.018*math.sin(t*9+ph),y+.022*math.sin(t*11+ph),.03-L*t**1.25) for t in(k/26 for k in range(27))]
            if THEME=='yarn':sweep(P,.050,m,6)
            else:w=.056;grid(lambda u,v:V(P[min(26,int(v*26))])+V((.016*math.cos((2*u-1)*1.5),(2*u-1)*w*(1-.55*v**6),0)),4,26,m,so=.012)
            ball0(*P[-1],.055,'white' if i%2 else m,(1,1,1.2),10)
    PIECE['pool1']=pool1
load(THEME)
import json,OpenEXR,traceback,zlib
PPU=int(os.environ.get('PPU','84'));SPP=int(os.environ.get('SPP','40'))
RT=V((1,1,0)).normalized();DR=V((1,-1,1)).normalized();UP=DR.cross(RT).normalized()
s=open(os.path.join(H_,'../toy/bake.py')).read();exec(compile(s[s.index('def bounds'):s.index("if __name__")],'bake','exec'),globals())
if __name__=='__main__':
    os.makedirs(OUT,exist_ok=True);ks=sys.argv[3].split(',') if len(sys.argv)>3 else sorted(PIECE);a,n=map(int,os.environ.get('STEP','0/1').split('/'));OUT_=OUT+f'/_{a}';os.makedirs(OUT_,exist_ok=True)
    for k in ks[a::n]:
        if os.environ.get('SKIP') and os.path.exists(f'{OUT}/{k}.npz'):continue
        reset();random.seed(zlib.crc32(k.encode()))
        try:PIECE[k]();z=shoot(k,OUT_);os.replace(f'{OUT_}/{k}.npz',f'{OUT}/{k}.npz');print('DONE',k,*z,flush=True)
        except Exception:print('FAIL',k,traceback.format_exc()[-900:],flush=True)
