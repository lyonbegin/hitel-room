# 걸음 여덟 장씩: python3 walk.py 폴더 이름들 방향도 점수
from shoot import *
out,ks,rz,px=sys.argv[1],sys.argv[2],float(sys.argv[3]),int(sys.argv[4]);os.makedirs(out,exist_ok=True)
for k in(list(K) if ks=='all' else ks.split(',')):
    for i in range(8):
        try:make(k,rz,i/8*2*math.pi);light();cam(0,.60,1.95,px,px,28,f'{out}/{k}_{i}.png')
        except Exception:print('FAIL',k,traceback.format_exc()[-500:],flush=True)
    print('DONE',k,flush=True)
