#!/usr/bin/env python3
"""Check supplied installed APK sets, without emitting proprietary resources."""
import argparse, collections, hashlib, io, json, pathlib, struct, zipfile
from inventory import U16,U32,strings
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import ec,padding

def h(b):return hashlib.sha256(b).hexdigest()
def lp(b,p=0):
 n=U32(b,p); end=p+4+n
 if end>len(b):raise ValueError('length overflow')
 return b[p+4:end],end
def items(b):
 p=0
 while p<len(b):
  x,p=lp(b,p);yield x
def manifest_nodes(b):
 p=U16(b,2);s=[];out=[]
 def st(i):return s[i] if i<len(s) else None
 while p+8<=len(b):
  t=U16(b,p);size=U32(b,p+4)
  if size<8 or p+size>len(b):raise ValueError('bad AXML')
  if t==1:s=strings(b,p)
  elif t==0x102:
   name=st(U32(b,p+20));a=p+16+U16(b,p+24);sz=U16(b,p+26);n=U16(b,p+28);attrs={}
   for i in range(n):
    q=a+i*sz;k=st(U32(b,q+4));raw=st(U32(b,q+8));dt=b[q+15];d=U32(b,q+16)
    attrs[k]=raw if raw is not None else st(d) if dt==3 else d
   out.append((name,attrs))
  p+=size
 return out

def signing(b):
 e=b.rfind(b'PK\x05\x06',max(0,len(b)-65557))
 if e<0 or e+22+U16(b,e+20)!=len(b):raise ValueError('invalid EOCD')
 cd=U32(b,e+16)
 if b[cd-16:cd]!=b'APK Sig Block 42':raise ValueError('no APK signing block')
 size=struct.unpack_from('<Q',b,cd-24)[0]; start=cd-size-8
 if start<0 or struct.unpack_from('<Q',b,start)[0]!=size:raise ValueError('invalid signing block')
 p=start+8; pairs={}
 while p<cd-24:
  n=struct.unpack_from('<Q',b,p)[0]
  if n<4 or p+8+n>cd-24:raise ValueError('invalid pair')
  pairs[U32(b,p+8)]=b[p+12:p+8+n];p+=8+n
 certs=[];schemes=[];digests={}
 # v2 or v3 signatures: independently verify signer and chunked content digest.
 for sid,version in ((0x7109871a,2),(0xf05368c0,3),(0x1b93ad61,31)):
  if sid not in pairs:continue
  sequence,end=lp(pairs[sid]);assert end==len(pairs[sid])
  def content_digest(hashname):
   if hashname in digests:return digests[hashname]
   # EOCD central directory offset must refer to start of signing block.
   eocd=bytearray(b[e:]);struct.pack_into('<I',eocd,16,start)
   chunks=[]
   for region in (memoryview(b)[:start],memoryview(b)[cd:e],eocd):
    for off in range(0,len(region),1048576):
     chunk=region[off:off+1048576]
     q=hashlib.new(hashname);q.update(b'\xa5'+struct.pack('<I',len(chunk)));q.update(chunk);chunks.append(q.digest())
   q=hashlib.new(hashname);q.update(b'\x5a'+struct.pack('<I',len(chunks)));q.update(b''.join(chunks));digests[hashname]=q.digest();return digests[hashname]
  signers=[]
  for signer in items(sequence):
   sd,pos=lp(signer)
   if version!=2:pos+=8
   sigs,pos=lp(signer,pos);pub,pos=lp(signer,pos)
   if pos!=len(signer):raise ValueError('signer trailing bytes')
   ds,j=lp(sd);cs,j=lp(sd,j)
   certificates=list(items(cs));cert=x509.load_der_x509_certificate(certificates[0]);key=cert.public_key()
   if key.public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)!=pub:raise ValueError('public key mismatch')
   expected={U32(x,0):lp(x,4)[0] for x in items(ds)}
   algorithms=[]
   for sig in items(sigs):
    aid=U32(sig,0);value,_=lp(sig,4)
    if aid not in (0x101,0x102,0x103,0x104,0x201,0x202):continue
    hashname='sha512' if aid in (0x102,0x104,0x202) else 'sha256'
    algo=hashes.SHA512() if hashname=='sha512' else hashes.SHA256()
    if aid in (0x101,0x102):key.verify(value,sd,padding.PSS(mgf=padding.MGF1(algo),salt_length=algo.digest_size),algo)
    elif aid in (0x103,0x104):key.verify(value,sd,padding.PKCS1v15(),algo)
    else:key.verify(value,sd,ec.ECDSA(algo))
    if content_digest(hashname)!=expected[aid]:raise ValueError('APK content digest mismatch')
    algorithms.append(hex(aid))
   if not algorithms:raise ValueError('no implemented signature algorithm')
   signers.append(h(certificates[0]))
  schemes.append({'scheme':version,'signer_cert_sha256':signers,'verified':True});certs.extend(signers)
 if not schemes:raise ValueError('no v2/v3 signature')
 return schemes,sorted(set(certs))

def inspect(b,name):
 with zipfile.ZipFile(io.BytesIO(b)) as z:
  if z.testzip():raise ValueError('APK CRC mismatch')
  nodes=manifest_nodes(z.read('AndroidManifest.xml'));m=nodes[0][1];ns=z.namelist()
  schemes,certs=signing(b)
  libs=collections.Counter(n.split('/')[1] for n in ns if n.startswith('lib/') and n.endswith('.so'))
  return {'filename':name,'bytes':len(b),'sha256':h(b),'package':m.get('package'),'versionCode':m.get('versionCode'),'versionName':m.get('versionName'),'split':m.get('split'),'splitTypes':m.get('splitTypes'),'requiredSplitTypes':m.get('requiredSplitTypes'),'configForSplit':m.get('configForSplit'),'signature_schemes':schemes,'certificates':certs,'native_libs_by_abi':dict(libs),'dex_files':sum(n.endswith('.dex') for n in ns),'xml_layouts':sum(n.startswith('res/layout') and n.endswith('.xml') for n in ns),'binary_resource_table':'resources.arsc' in ns,'uses_split':[a.get('name') for n,a in nodes if n=='uses-split']}

def main():
 p=argparse.ArgumentParser();p.add_argument('source',type=pathlib.Path);p.add_argument('inventory',type=pathlib.Path);p.add_argument('output',type=pathlib.Path);p.add_argument('--extract',type=pathlib.Path);a=p.parse_args()
 prior={x['package']:x for x in json.loads(a.inventory.read_text())['apps']};out=[]
 for path in sorted(a.source.glob('*.zip')):
  with zipfile.ZipFile(path) as z:
   if z.testzip():raise ValueError('ZIP CRC mismatch')
   files=[inspect(z.read(n),n) for n in z.namelist() if n.endswith('.apk')]
   base=[x for x in files if x['filename']=='base.apk']
   assert len(base)==1; b=base[0];pkg=b['package'];old=prior[pkg]
   assert b['sha256']==old['sha256'],'base SHA mismatch'
   assert all(x['package']==pkg and x['versionCode']==b['versionCode'] and x['certificates']==b['certificates'] for x in files),'split identity mismatch'
   required=set((b['requiredSplitTypes'] or '').split(','))-{''}
   present=set(t for x in files for t in (x['splitTypes'] or '').split(','))-{''}
   missing=sorted(required-present)
   # Older manifests can omit splitTypes; do not assume installed set portable.
   status='STATIC_PASS' if not missing else 'MISSING_DECLARED_TYPES'
   out.append({'zip':path.name,'zip_sha256':hashlib.file_digest(path.open('rb'),'sha256').hexdigest(),'package':pkg,'base_sha256_matches_prior':True,'missing_declared_types':missing,'status':status,'runtime':'NOT_RUN','files':files})
   if a.extract:
    dest=a.extract/pkg;dest.mkdir(parents=True,exist_ok=True)
    for x in files:
     (dest/pathlib.Path(x['filename']).name).write_bytes(z.read(x['filename']))
   print(path.name,status,len(files),sorted(present),flush=True)
 for pkg in sorted(set(prior)-{x['package'] for x in out}):out.append({'package':pkg,'status':'ZIP_UNAVAILABLE','runtime':'NOT_RUN'})
 a.output.write_text(json.dumps({'scope':'APK signature/CRC/manifest identity/static split audit; not Android install validation','apps':out},ensure_ascii=False,indent=2)+'\n')
if __name__=='__main__':main()
