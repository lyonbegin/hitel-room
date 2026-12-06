"""Get public, unmodified original APKs only when exact supplied hashes match.
No authentication workarounds, no substitute version, no uploaded private files published."""
import pathlib,sys,json,hashlib,urllib.request,urllib.parse,zipfile,time,os
pkg=sys.argv[1]
inventory=json.load(open('education-native-audit/inventory.json'))['apps']
sets=json.load(open('education-native-audit/split_inventory.json'))['apps']
info=next(x for x in inventory if x['package']==pkg)
spec=next(x for x in sets if x['package']==pkg)
wanted={x['sha256']:x['filename'] for x in spec['files']}
out=pathlib.Path('original-input');out.mkdir(exist_ok=True)
report={'package':pkg,'version':info['versionName'],'version_code':info['versionCode'],'required_hashes':wanted,'found':{},'attempts':[],'status':'BLOCKED_NO_EXACT_SOURCE'}
def save():
 pathlib.Path('runtime-evidence').mkdir(exist_ok=True)
 pathlib.Path('runtime-evidence/source.json').write_text(json.dumps(report,indent=2,ensure_ascii=False))
def ingest(path):
 if not zipfile.is_zipfile(path):return
 with zipfile.ZipFile(path) as z:
  if 'AndroidManifest.xml' in z.namelist():
   with path.open('rb') as f:digest=hashlib.file_digest(f,'sha256').hexdigest()
   report['last_apk_sha256']=digest
   if digest in wanted:
    dest=out/wanted[digest];path.rename(dest);report['found'][digest]=dest.name
   return
  for n in z.infolist():
   if not n.filename.lower().endswith('.apk') or n.file_size>500_000_000:continue
   with z.open(n) as f:digest=hashlib.file_digest(f,'sha256').hexdigest()
   if digest in wanted and digest not in report['found']:
    with z.open(n) as f, (out/wanted[digest]).open('wb') as dest:
     while chunk:=f.read(1024*1024):dest.write(chunk)
    report['found'][digest]=wanted[digest]
urls=[]
for domain in ('d.apkpure.net','d.apkpure.com'):
 for kind in ('XAPK','APK'):
  urls.append(f'https://{domain}/b/{kind}/{pkg}?'+urllib.parse.urlencode({'version':info['versionName']}))
for url in urls:
 if set(report['found'])==set(wanted):break
 p=pathlib.Path('original-download.part')
 record={'url':url}
 try:
  req=urllib.request.Request(url,headers={'User-Agent':'Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36'})
  start=time.monotonic()
  n=0
  with urllib.request.urlopen(req,timeout=35) as res,p.open('wb') as f:
   record['http']=res.status;record['content_type']=res.headers.get('Content-Type')
   while chunk:=res.read(1024*1024):
    n+=len(chunk)
    if n>600_000_000 or time.monotonic()-start>100:raise RuntimeError('download limit')
    f.write(chunk)
  record['bytes']=n
  ingest(p);record['matched_count']=len(report['found'])
 except Exception as e:record['error']=str(e)[:250]
 finally:p.unlink(missing_ok=True)
 report['attempts'].append(record);save()
report['status']='EXACT_INPUT_VERIFIED' if set(report['found'])==set(wanted) else 'BLOCKED_NO_EXACT_SOURCE'
save()
print(json.dumps(report,ensure_ascii=False,indent=2))
sys.exit(0 if report['status']=='EXACT_INPUT_VERIFIED' else 28)
