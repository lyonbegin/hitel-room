#!/usr/bin/env python3
"""APK 의 모든 .so 가 찾는 함수가 실제로 있는지 검사한다. bionic 의 map 파일(introduced)로 최소 API 까지 본다."""
import re,subprocess,sys,glob,os
libdir,bionic,api=sys.argv[1],sys.argv[2],int(sys.argv[3])
def nm(f,o): 
    out=subprocess.run(['llvm-nm','-D',o,f],capture_output=True,text=True).stdout
    return {(l.split()[-1].split('@')[0], l.split()[-2]) for l in out.splitlines() if l.strip()}
sysm={}
for m in ('libc/libc.map.txt','libm/libm.map.txt','libdl/libdl.map.txt'):
    base=0
    for l in open(os.path.join(bionic,m)):
        h=re.match(r'\s*(LIBC\w*)\s*\{(.*)',l)
        if h:
            i=re.search(r'introduced=(\d+)',l); base=int(i.group(1)) if i else 0; plat='platform-only' in l; continue
        s=re.match(r'\s+([\w.*]+);(.*)',l)
        if s and s.group(1)!='*':
            t=s.group(2); i=re.search(r'introduced-arm64=(\d+)',t) or re.search(r'introduced=(\d+)',t)
            sysm.setdefault(s.group(1),int(i.group(1)) if i else base)
for s in ('__android_log_print','__android_log_write','__android_log_vprint','__android_log_buf_write','__android_log_assert'): sysm[s]=3
libs=sorted(glob.glob(libdir+'/*.so')); have={s for f in libs for s,_ in nm(f,'--defined-only')}
bad=0
for f in libs:
    for s,k in sorted(nm(f,'--undefined-only')):
        if s in have: continue
        if s in sysm and sysm[s]<=api: continue
        weak=k in 'wv'; bad+=not weak
        print(('  (약한 참조, 없어도 됨) ' if weak else '없음: ')+os.path.basename(f),s,sysm.get(s,''))
print('필수 함수 누락:',bad); sys.exit(bool(bad))
