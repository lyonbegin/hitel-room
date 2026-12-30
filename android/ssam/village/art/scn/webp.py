from PIL import Image
import glob,os
A='/home/claude/ssam/android/ssam/app/src/main/assets/scn/';H='/tmp/w/scn/hi/';L='/tmp/w/scn/lo/'
M={'shop':'shop','stage':'stage','exam':'exam0','intro':'intro0','pay':'pay0',**{f'level{i}':f'level{i}' for i in range(4)},**{f'mood{i}':f'mood{i}' for i in range(5)},**{f'book{i}':f'book{i}' for i in range(3)},**{f'course{i}':f'course_{i}_0' for i in range(3)}}
for k,v in M.items():
    p=H+v+'.png';hi=os.path.exists(p)
    if not hi:p=L+v+'.png'
    im=Image.open(p).convert('RGB').resize((826,1772),Image.LANCZOS);im.save(A+k+'.webp',quality=80,method=6);print(k,'hi' if hi else 'LOW',os.path.getsize(A+k+'.webp')//1024)
