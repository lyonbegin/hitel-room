import onnxruntime as ort,numpy as np
from PIL import Image,ImageFilter
import cv2
im=Image.open('/mnt/user-data/uploads/edc106c4-image.png').convert('RGB');s=ort.InferenceSession('isnet.onnx');n=s.get_inputs()[0].name
B={'ru':(70,318,352,752),'pio':(362,232,690,692),'seria':(585,55,1015,752),'momo':(1030,232,1372,742),'pop':(1292,392,1595,748)}
for k,b in B.items():
    p=14;b=(max(0,b[0]-p),max(0,b[1]-p),b[2]+p,b[3]+p);c=im.crop(b);S=c.resize((1024,1024),3);x=np.asarray(S).astype('float32')/255;x=(x/x.max()-.5).transpose(2,0,1)[None]
    m=s.run(None,{n:x.astype('float32')})[0][0,0];m=(m-m.min())/(m.max()-m.min());M=np.asarray(Image.fromarray((m*255).astype('uint8')).resize(c.size,3)).astype(float)/255
    # 경계는 다시 잡아서 잔털과 얇은 끈 살리기
    a=np.asarray(c)[:,:,::-1].copy();g=np.full(M.shape,cv2.GC_PR_BGD,np.uint8);g[M>.35]=cv2.GC_PR_FGD;g[M>.9]=cv2.GC_FGD;far=cv2.dilate((M>.2).astype(np.uint8),np.ones((13,13)))==0;g[far]=cv2.GC_BGD
    cv2.grabCut(a,g,None,np.zeros((1,65)),np.zeros((1,65)),4,cv2.GC_INIT_WITH_MASK);f=((g==1)|(g==3)).astype(np.uint8)
    nn,lb,st,_=cv2.connectedComponentsWithStats(f);
    for i in range(1,nn):
        if st[i,4]<60:f[lb==i]=0
    A=np.maximum(f.astype(float)*np.clip(M*3,0,1),M*(M>.5));A=cv2.GaussianBlur(A,(0,0),.7);o=Image.fromarray(np.dstack([np.asarray(c),(np.clip(A*1.15-.07,0,1)*255).astype('uint8')]));o=o.resize((o.width*3,o.height*3),Image.LANCZOS);bb=o.getchannel('A').point(lambda v:255*(v>40)).getbbox();o=o.crop(bb);o.save(f't/{k}.png');print(k,o.size)
W=Image.new('RGB',(1700,700),(60,70,140));x=10
for k in B:
    o=Image.open(f't/{k}.png');o.thumbnail((420,660));W.paste(o,(x,20),o);x+=o.width+12
W.save('z.png')
