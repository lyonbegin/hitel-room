import os,zipfile,struct,hashlib,zlib
import sys; new=os.environ['OPENAI_API_KEY'].strip().encode(); old=b'sk-proj'+b'z'*(164-7); assert len(new)==len(old)==164
zi=zipfile.ZipFile(sys.argv[1]); zo=zipfile.ZipFile(sys.argv[2],'w'); hit=0
for i in zi.infolist():
    d=zi.read(i)
    if i.filename.endswith('.dex') and old in d:
        assert d.count(old)==1; hit+=1
        d=bytearray(d.replace(old,new))
        n,off=struct.unpack_from('<II',d,0x38)
        def s(k):
            p=struct.unpack_from('<I',d,off+4*k)[0]
            while d[p]&0x80: p+=1
            p+=1; return bytes(d[p:d.index(0,p)])
        k=next(k for k in range(n) if s(k)==new)
        assert s(k-1)<new<s(k+1),'order broken'
        d[12:32]=hashlib.sha1(d[32:]).digest()
        struct.pack_into('<I',d,8,zlib.adler32(bytes(d[12:])))
        d=bytes(d); print('patched',i.filename,'string order ok')
    zo.writestr(i,d,compress_type=i.compress_type)
assert hit==1
