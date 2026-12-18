import json,re,sys,urllib.request,concurrent.futures
from pathlib import Path
from urllib.parse import urlparse
app,target=map(Path,sys.argv[1:])
datafile=app/'src/app/ssam-sample.json'
data=json.loads(datafile.read_text())
catalog=target/'data/catalog-v3'
manifest=json.loads((catalog/'manifest.json').read_text())
books=[dict(zip(manifest['schema']['books'],r)) for f in manifest['files'] if f['type']=='books' for r in json.loads((catalog/f['file']).read_text())['rows']]
assets=app/'public/ssam-assets';assets.mkdir(parents=True,exist_ok=True)
families={'수학':['개념원리','쎈','RPM','마더텅','자이스토리'],'영어':['워드마스터','천일문','리딩튜터','마더텅','자이스토리'],'국어':['매3비','매3문','빠작','마더텅','자이스토리'],'과학':['완자','오투','수능개념','마더텅','자이스토리'],'사회':['완자','수능개념','수능특강','마더텅','자이스토리'],'역사':['완자','수능개념','수능특강','마더텅','자이스토리']}
def norm(s):return re.sub(r'[\s·\-ⅠⅡⅢ()]+','',str(s)).lower()
def score(b,s):
    t=b['title']
    return (25*bool(re.search('202[67]|22개정|2022개정',t))+12*bool(re.search('고등|수능|고2|대수|미적분',t))+8*(b.get('school_level')=='고등')+5*bool(b.get('detail_checked'))+5*bool(s=='수학' and re.search('대수|미적분1|미적분 1|확률과 통계',t)))
def valid(b,s):
    t=b.get('title','');url=b.get('cover') or ''
    return (b.get('subject')==s or (s=='역사' and '한국사' in t)) and not re.search('중학|중등|초등|중[123]|초[123456]',t) and urlparse(url).scheme=='https' and urlparse(url).hostname in {'contents.kyobobook.co.kr','image.yes24.com','image.aladin.co.kr'} and bool(b.get('isbn')) and bool(b.get('school_level')=='고등' or re.search('고등|수능|고[123]|대수|미적분|한국사|천일문|워드마스터|매3',t))
supplement=json.loads((Path(__file__).parent/'demo-cover-supplement.json').read_text())
picked=[]
for c in data['courses']:
    s=c['subject'];used=set();out=[]
    for i,family in enumerate(families.get(s,[])):
        candidates=[b for b in books if valid(b,s) and norm(family) in norm(b['title']) and b['isbn'] not in used]
        if not candidates:continue
        b=max(candidates,key=lambda b:(score(b,s),b.get('published_at') or '',b['title']))
        used.add(b['isbn'])
        old=c['books'][min(i,len(c['books'])-1)]
        out.append(dict(title=b['title'],role=old['role'],reason=old['reason'],isbn=b['isbn'],publisher=b['publisher'] or '',cover=b['cover'],reference=b['reference_url'] or ''))
        picked.append(out[-1])
    for b in supplement:
        if b['subject']==s and b['isbn'] not in used:
            item={k:v for k,v in b.items() if k!='subject'}
            used.add(b['isbn']);out.append(item);picked.append(item)
    if out:
        # Keep unmatched textual recommendations separate from actual ISBN-backed titles.
        c['books']=out[:5]
    else:c['books']=[dict(x,isbn='',publisher='',cover='',reference='') for x in c['books']]
    if s=='수학':
        for p in c['plan']:p['content']=p['content'].replace('수학Ⅰ·Ⅱ','대수·미적분Ⅰ 등 해당 학년의 수강 과목')
def download(b):
    isbn=re.sub(r'[^0-9Xx]','',b['isbn'])
    if not isbn:return False
    try:
        req=urllib.request.Request(b['cover'],headers={'User-Agent':'Mozilla/5.0 (compatible; SSAM catalog demo)'})
        with urllib.request.urlopen(req,timeout=9) as res:raw=res.read(2_000_001)
        if not (1000<len(raw)<=2_000_000 and raw.startswith(b'\xff\xd8\xff')):return False
        (assets/(isbn+'.jpg')).write_bytes(raw)
        b['cover']='/hitel-room/education/ssam-demo/ssam-assets/'+isbn+'.jpg'
        return True
    except Exception:return False
with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:ok=sum(pool.map(download,picked))
datafile.write_text(json.dumps(data,ensure_ascii=False))
report={'catalog_matches':len(picked),'local_covers':ok,'remote_fallbacks':len(picked)-ok,'subjects':{c['subject']:sum(bool(x['cover']) for x in c['books']) for c in data['courses']}}
(assets/'cover-report.json').write_text(json.dumps(report,ensure_ascii=False))
print('SSAM_COVER_REPORT',json.dumps(report,ensure_ascii=False))
assert any(b['cover'].startswith('/hitel-room/') for c in data['courses'] if c['subject']=='영어' for b in c['books']), 'No English cover downloaded: verify source before deployment'


# Preserve the official demo and publish the integrated site alongside it.
import shutil
site=app/'public/v5'
shutil.copytree(Path(__file__).parent/'v5',site,dirs_exist_ok=True)
(site/'courses.js').write_text('window.SSAM_DEMO_DATA='+json.dumps(data,ensure_ascii=False)+';')

# Preserve the local cover cache. Only publish catalogue fields used by the UI.
covers={b['isbn']:b['cover'] for c in data['courses'] for b in c['books'] if b.get('isbn') and b.get('cover','').startswith('/')}
records=[]
for b in books:
    row={k:b.get(k) or '' for k in ['id','series_id','title','publisher','isbn','published_at','grade','semester','school_level','subject','category','detail_checked']}
    url=b.get('cover') or ''
    row['cover']=covers.get(b['isbn']) or (url if valid(b,b['subject']) else '')
    records.append(row)
materials=[]
for f in manifest['files']:
    if f['type']=='materials':
        for values in json.loads((catalog/f['file']).read_text())['rows']:
            m=dict(zip(manifest['schema']['materials'],values))
            materials.append([m['related_book_id'],m['title'],m['edition_warning']])
(site/'library.js').write_text('window.SSAM_LIBRARY='+json.dumps({
    'books':records,'materials':materials,
    'academy':json.loads((Path(__file__).parent/'academy-courses.json').read_text())
},ensure_ascii=False,separators=(',',':'))+';')
print('V5_LIBRARY',len(records),len(materials))

# Bundle the PDF renderer at build time. Student files always stay in IndexedDB.
import subprocess,tempfile
with tempfile.TemporaryDirectory() as tmp:
    subprocess.run(['npm','install','--prefix',tmp,'--ignore-scripts','--no-audit','--no-fund','--omit=optional','pdfjs-dist@5.4.296'],check=True)
    for name in ('build/pdf.min.mjs','build/pdf.worker.min.mjs','LICENSE'):
        source=Path(tmp)/'node_modules/pdfjs-dist'/name
        shutil.copyfile(source,site/(source.name if name!='LICENSE' else 'PDFJS-LICENSE.txt'))
