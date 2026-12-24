# ---- 여기부터 올리기. 파일은 쌤 서버를 거치지 않고 버킷으로 바로 간다
import glob,http.client,os,shutil,ssl,threading,time,urllib.error,urllib.parse,urllib.request
from concurrent.futures import ThreadPoolExecutor
BASE='__BASE__'
KIND=('.pdf','.epub','.hwp','.hwpx')
def say(*a):print(*a,flush=True)
def stop(t):say('\n'+t);sys.exit(1)
def ask(path,data,tries=4):
    body=json.dumps(data,ensure_ascii=False).encode()
    for n in range(tries):
        try:
            q=urllib.request.Request(BASE+path,body,{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json','User-Agent':'ssam-bulk'})
            with urllib.request.urlopen(q,timeout=120) as r:return json.load(r)
        except urllib.error.HTTPError as e:
            try:why=json.loads(e.read().decode()).get('error','')
            except Exception:why=''
            if e.code in(401,403):stop(why or '명령어가 만료됐어요. 관리자 화면에서 새로 복사해 주세요.')
            if e.code<500 and e.code!=429 or n==tries-1:raise RuntimeError(why or '서버 오류 %s'%e.code)
        except urllib.error.URLError as e:
            if isinstance(e.reason,ssl.SSLCertVerificationError):stop('파이썬이 인증서를 찾지 못해요. 맥에서는 응용 프로그램의 Python 폴더에서 Install Certificates.command를 한 번 실행한 뒤 다시 해 주세요.')
            if n==tries-1:raise RuntimeError('인터넷 연결을 확인해 주세요')
        time.sleep(2*(n+1))
class Part:
    """보낸 만큼 세면서 파일을 읽는다"""
    def __init__(s,f,tick):s.f=f;s.tick=tick
    def read(s,n=-1):
        b=s.f.read(1<<18 if n is None or n<0 else n);s.tick(len(b));return b
def put(url,path,size,tick):
    u=urllib.parse.urlsplit(url)
    c=(http.client.HTTPSConnection if u.scheme=='https' else http.client.HTTPConnection)(u.netloc,timeout=300)
    try:
        with open(path,'rb') as f:
            c.putrequest('PUT',u.path+'?'+u.query);c.putheader('Content-Length',str(size));c.endheaders()
            p=Part(f,tick)
            while True:
                b=p.read(1<<18)
                if not b:break
                c.send(b)
        r=c.getresponse();t=r.read()
        if r.status!=200:raise RuntimeError('버킷이 %s로 답했어요'%r.status)
    finally:c.close()
def tidy(p):
    p=p.strip()
    if p[:1] in'"\'' and p[-1:]==p[:1]:p=p[1:-1]
    elif os.name!='nt':p=re.sub(r'\\(.)',r'\1',p)
    if p.startswith('& '):p=tidy(p[2:])
    return os.path.expanduser(p)
def table(files):
    """'문서 ID' 칸이 있는 CSV가 있으면 그것이 분류표다"""
    for f in files:
        for enc in('utf-8-sig','cp949'):
            try:
                with open(f,encoding=enc,newline='') as h:rows=list(csv.DictReader(h))
            except(UnicodeDecodeError,csv.Error):continue
            if rows and all(k in rows[0] for k in('문서 ID','원문 제목','2022 세부과목','학교급','학년','학기','번호')):return f,rows
            break
    return None,None
def size_of(n):return '%.1fGB'%(n/1e9) if n>=1e9 else '%.0fMB'%(n/1e6) if n>=1e6 else '%.0fKB'%(n/1e3)
def main():
    global TOKEN
    TOKEN=os.environ.get('SSAM_TOKEN','').strip()
    if not TOKEN:stop('관리자 화면에서 명령어를 다시 복사해 주세요.')
    try:sys.stdout.reconfigure(encoding='utf-8',errors='replace')
    except Exception:pass
    where=os.environ.get('SSAM_PATH','')
    if not where:
        say('쌤 책 파일 올리기');say('올릴 파일이나 폴더를 이 창에 끌어다 놓고 Enter를 누르세요. 그냥 Enter를 누르면 지금 폴더를 올려요.')
        try:where=input('> ')
        except EOFError:where=''
    where=tidy(where) or '.'
    if os.path.isfile(where):found=[where]
    elif os.path.isdir(where):found=sorted(os.path.join(d,f) for d,ds,fs in os.walk(where) for f in fs if not f.startswith('.') and not os.path.relpath(d,where).startswith('.git'))
    else:stop('그런 파일이나 폴더가 없어요: '+where)
    csvs=[f for f in found if f.lower().endswith('.csv')]
    name,rows=table(csvs)
    if rows:
        say('\n분류표를 찾았어요: %s (%d줄)'%(os.path.basename(name),len(rows)))
        books,items=build(rows);r=ask('/v1/bulk/catalog',{'books':books,'items':items})
        say('  새 책 %d권, 새 문서 %d개를 넣었어요. 이미 있던 문서 %d개는 그대로예요.'%(r['books'],r['items'],r['kept']))
    files=[f for f in found if f.lower().endswith(KIND)]
    if not files:
        if rows:say('\n올릴 책 파일은 없어요. 분류표만 넣었어요.');return
        stop('올릴 PDF, EPUB, HWP 파일이 없어요.')
    sizes={f:os.path.getsize(f) for f in files};total=sum(sizes.values())
    say('\n책 파일 %d개, 모두 %s'%(len(files),size_of(total)))
    lock=threading.Lock();sent=[0];done=[0];t0=time.time();tty=sys.stdout.isatty()
    linked=[];wait=[];have=[];refused=[];faces={};drawn=[0]
    def line(t):
        with lock:
            if tty:sys.stdout.write('\r\033[K')
            say(t)
    def tick(n):
        with lock:
            sent[0]+=n
            if tty and time.time()-tick.at>.3:
                tick.at=time.time();v=sent[0]/max(.1,time.time()-t0)
                sys.stdout.write('\r\033[K%d/%d개 · %s 보냄 · 초당 %s'%(done[0],len(files),size_of(sent[0]),size_of(v)));sys.stdout.flush()
    tick.at=0
    def one(f,p):
        n=os.path.basename(f)
        for k in range(4):
            gone=[0]
            def t(x):gone[0]+=x;tick(x)
            try:put(p['url'],f,sizes[f],t);r=ask('/v1/bulk/done',{'id':p['id']});break
            except Exception as e:
                tick(-gone[0])
                if k==3:line('  [실패] %s · %s'%(n,e));return f
                time.sleep(3*(k+1))
        done[0]+=1
        if r['status']=='done':
            linked.append(n)
            if f.lower().endswith('.pdf'):faces[p['doc']]=f
            line('  [연결] %s → %s'%(n,p['doc']))
        else:wait.append(n);line('  [확인 필요] %s%s'%(n,' · '+r['note'] if r.get('note') else ''))
    left=files
    for round_ in range(3):
        failed=[]
        for i in range(0,len(left),40):
            some=left[i:i+40]
            plans=ask('/v1/bulk/sign',{'files':[{'name':unicodedata.normalize('NFC',os.path.basename(f)),'size':sizes[f]} for f in some]})['files']
            jobs=[]
            for f,p in zip(some,plans):
                if p['state']=='put':jobs.append((f,p));continue
                done[0]+=1;(have if p['state']=='have' else refused).append(os.path.basename(f))
                if p['state']=='have' and f.lower().endswith('.pdf'):faces[p['doc']]=f
                if p['state']=='no':line('  [못 올림] %s · %s'%(os.path.basename(f),p['note']))
            with ThreadPoolExecutor(4) as pool:failed+=[x for x in pool.map(lambda j:one(*j),jobs) if x]
            if faces:
                try:drawn[0]+=send_covers(dict(faces))[0]
                except(Exception,SystemExit) as e:line('  [표지] 이번 묶음은 건너뛰었어요. 책 파일은 그대로 올라갔어요. %s'%e)
                faces.clear()
        left=failed
        if not left:break
        line('실패한 %d개를 다시 해 볼게요.'%len(left))
    if tty:sys.stdout.write('\r\033[K')
    say('\n끝났어요.');say('  책에 연결: %d개'%len(linked));say('  확인 필요: %d개'%len(wait));say('  첫 장 표지: %d개'%drawn[0])
    if have:say('  이미 올라가 있어서 건너뜀: %d개'%len(have))
    if refused:say('  올릴 수 없는 파일: %d개'%len(refused))
    if left:say('  실패: %d개 · 같은 명령을 다시 실행하면 이어서 올려요'%len(left))
    if wait:say('\n확인할 파일은 AI가 분류를 채워 두었어요: '+BASE+'/admin#files')
    if left:sys.exit(1)

# ---- 표지만: PDF는 이 컴퓨터에 그대로 두고 첫 장 그림만 보낸다
def pdfium():
    try:import pypdfium2,PIL
    except ImportError:
        import subprocess
        say('PDF 첫 장을 그림으로 바꾸는 도구를 처음 한 번 설치해요. 잠깐만 기다려 주세요.')
        for more in([],['--user'],['--break-system-packages']):
            if subprocess.run([sys.executable,'-m','pip','install','-q','--disable-pip-version-check',*more,'pypdfium2','pillow'],stderr=subprocess.DEVNULL).returncode==0:break
        else:stop('도구를 설치하지 못했어요. python -m pip install pypdfium2 pillow 를 한 번 실행한 뒤 다시 해 주세요.')
        import site,importlib;u=site.getusersitepackages()
        if u not in sys.path:sys.path.append(u)
        importlib.invalidate_caches()
    import pypdfium2
    return pypdfium2
def first(lib,path):
    import io
    d=lib.PdfDocument(path)
    try:
        p=d[0];w,h=p.get_size()
        im=p.render(scale=480/max(1,w)).to_pil().convert('RGB')
        b=io.BytesIO();im.save(b,'JPEG',quality=82);return b.getvalue()
    finally:d.close()
def send_covers(by,show=None,todo=None):
    """문서 ID → PDF에서 첫 장을 뽑아 보낸다. 표지가 필요한 책인지는 서버가 고른다"""
    if todo is None:todo=ask('/v1/bulk/covers/plan',{'docs':list(by)})['docs']
    if not todo:return 0,0,0
    import tempfile
    lib=pdfium();n=bad=fail=0;tmp=tempfile.mkdtemp()
    try:
        for i in range(0,len(todo),40):
            pics={}
            for d in todo[i:i+40]:
                try:
                    data=first(lib,by[d]);q=os.path.join(tmp,d+'.jpg')
                    with open(q,'wb') as h:h.write(data)
                    pics[d]=q
                except Exception:bad+=1
            if pics:
                def send(x):
                    for k in range(3):
                        try:put(x['url'],pics[x['doc']],os.path.getsize(pics[x['doc']]),lambda _:None);return x['doc']
                        except Exception:time.sleep(2*(k+1))
                with ThreadPoolExecutor(6) as pool:done=[x for x in pool.map(send,ask('/v1/bulk/covers/sign',{'docs':list(pics)})['files']) if x]
                n+=ask('/v1/bulk/covers/done',{'docs':done})['n'] if done else 0;fail+=len(pics)-len(done)
                for q in pics.values():os.remove(q)
            if show:show(min(i+40,len(todo)),len(todo),n)
    finally:shutil.rmtree(tmp,ignore_errors=True)
    return n,bad,fail
def main_covers():
    global TOKEN
    TOKEN=os.environ.get('SSAM_TOKEN','').strip()
    if not TOKEN:stop('관리자 화면에서 명령어를 다시 복사해 주세요.')
    try:sys.stdout.reconfigure(encoding='utf-8',errors='replace')
    except Exception:pass
    say('쌤 책 표지 올리기 · PDF는 올리지 않고 첫 장 그림만 보내요')
    where=os.environ.get('SSAM_PATH','')
    if not where:
        say('PDF가 있는 폴더를 이 창에 끌어다 놓거나 경로를 붙여 넣고 Enter를 누르세요.')
        try:where=input('> ')
        except EOFError:where=''
    where=tidy(where)
    if not where:stop('폴더를 넣어 주세요.')
    if os.path.isfile(where):found=[where]
    elif os.path.isdir(where):found=sorted(os.path.join(d,f) for d,ds,fs in os.walk(where) for f in fs if not f.startswith('.'))
    else:stop('그런 폴더가 없어요: '+where)
    by={};pdfs=0
    for f in found:
        n=unicodedata.normalize('NFC',os.path.basename(f))
        if not n.lower().endswith('.pdf'):continue
        ms=[m.group(1).upper() for m in(re.search(r'_(N?\d{6,12})(?: ?\(\d+\)| ?- ?복사본)*\.pdf$',n,re.I),re.match(r'(\d{6,12})[_-]',n)) if m]
        for x in ms:by.setdefault(x,f)
        pdfs+=bool(ms)
    say('이름에 문서 ID가 있는 PDF %d개를 찾았어요.'%pdfs)
    if not by:stop('이름에 문서 ID가 있는 PDF가 없어요.')
    r=ask('/v1/bulk/covers/plan',{'docs':list(by)});todo=r['docs']
    say('목록에 있는 문서 %d개, 본책이 있는 책 %d권. 새로 뽑을 첫 장 %d개.'%(r['known'],r['books'],len(todo)))
    limit=int(os.environ.get('SSAM_LIMIT') or 0)
    if limit:todo=todo[:limit];say('이번에는 %d개만 해 볼게요.'%len(todo))
    if not todo:say('새로 할 것이 없어요.');return
    tty=sys.stdout.isatty()
    def show(a,b,n):
        t='%d/%d개 · 보낸 그림 %d개'%(a,b,n)
        if tty:sys.stdout.write('\r\033[K'+t);sys.stdout.flush()
        else:say(t)
    n,bad,fail=send_covers(by,show,todo)
    say('\n\n끝났어요. 첫 장 그림 %d개를 보냈어요.'%n)
    if bad:say('  열 수 없는 PDF: %d개'%bad)
    if fail:say('  못 보낸 것: %d개 · 같은 명령을 다시 실행하면 이어서 해요'%fail)
    say('AI가 표지가 맞는지 확인한 것부터 관리자 화면에 나와요: '+BASE+'/admin#store/covers')
try:(main_covers if os.environ.get('SSAM_WHAT')=='covers' else main)()
except KeyboardInterrupt:stop('멈췄어요. 같은 명령을 다시 실행하면 이어서 올려요.')
except RuntimeError as e:stop(str(e))
