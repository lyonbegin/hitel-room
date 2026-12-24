# ---- 학교 족보 한꺼번에 올리기. 원본 DB와 PDF는 읽기만 한다. 앞에는 bulk.py의 공통 부분(ask, say, stop, tidy)이 붙는다
import hashlib,random,sqlite3,time
from collections import Counter,defaultdict
from pathlib import Path
DB=r'D:\SSAM_DB\ssam.sqlite'
DIRS=[r'D:\ReadFlow_PDF',r'Z:\ReadFlow_PDF']
NEED=['exam_no','title','year','school','region','school_type','grade','semester','exam_type','subject','question_count']
BAD=re.compile('partial|fail|error|pending|running|processing',re.I)
def ident(v):
    if isinstance(v,float) and v.is_integer():v=int(v)
    return str('' if v is None else v).strip()
def big(n):return '%.1fTB'%(n/1e12) if n>=1e12 else '%.1fGB'%(n/1e9) if n>=1e9 else '%.0fMB'%(n/1e6) if n>=1e6 else '%.0fKB'%(n/1e3)
def read(path):
    try:
        c=sqlite3.connect(Path(path).resolve().as_uri()+'?mode=ro',uri=True,timeout=30);c.text_factory=lambda b:b.decode('utf-8','replace')
        cols=lambda t:[r[1] for r in c.execute('pragma table_info("%s")'%t)]
        have=cols('readflow_exam')
        if not have:stop('DB에 시험지 표(readflow_exam)가 없어요. 있는 표: '+', '.join(r[0] for r in c.execute("select name from sqlite_master where type='table'")))
        miss=[k for k in NEED if k not in have]
        if miss:stop('DB의 칸이 인수인계서와 달라요. 아무것도 올리지 않았어요.\n없는 칸: %s\n실제 칸: %s\n이 글을 개발 대화에 올려 주세요.'%(', '.join(miss),', '.join(have)))
        exams={};t=time.time();cap=int(os.environ.get('SSAM_LIMIT') or 0) and 20000
        say('  DB 크기 %s · 시험지를 읽는 중이에요%s'%(big(os.path.getsize(path)),' (시험 삼아 올릴 때는 앞 2만 개만 봐요)' if cap else ''))
        for r in c.execute('select %s from readflow_exam%s'%(','.join('"%s"'%k for k in NEED),' limit %d'%cap if cap else '')):
            exams[ident(r[0])]=dict(zip(NEED,r))
            if time.time()-t>3:t=time.time();say('  시험지 %d개 읽음…'%len(exams))
        out={}
        o=cols('readflow_pdf_output');want=['exam_no','status','pdf_path','pdf_bytes','pdf_sha256']
        if o:
            say('  PDF 변환 기록을 읽는 중이에요…');t=time.time()
            for r in c.execute('select %s from readflow_pdf_output'%','.join('"%s"'%k if k in o else 'null' for k in want)):
                if not cap or ident(r[0]) in exams:out[ident(r[0])]=dict(zip(want,r))
                if time.time()-t>3:t=time.time();say('  변환 기록 %d개 읽음…'%len(out))
        c.close();return exams,out
    except sqlite3.Error as e:stop('DB를 읽지 못했어요: %s\n수집·변환 프로그램이 켜져 있으면 끄고 다시 해 주세요.'%e)
def scan(dirs,known):
    files=defaultdict(list);n=0
    for d in dirs:
        if not os.path.isdir(d):say('  [주의] 폴더가 없거나 연결되지 않았어요: '+d);continue
        for at,_,names in os.walk(d):
            for f in names:
                if not f.lower().endswith('.pdf'):continue
                p=os.path.join(at,f);no=f[:-4]
                if no not in known:no=os.path.basename(at) if os.path.basename(at) in known else next((x for x in re.findall(r'\d{5,}',f) if x in known),'')
                try:files[no].append((p,os.path.getsize(p)))
                except OSError:files[''].append((p,0))
                n+=1
                if n%5000==0:say('  PDF %d개 찾는 중…'%n)
    return files,n
norm=lambda p:os.path.normcase(os.path.abspath(p))
def same(l):
    def h(p):
        d=hashlib.sha256()
        with open(p,'rb') as f:
            for b in iter(lambda:f.read(1<<20),b''):d.update(b)
        return d.digest()
    try:return len({s for _,s in l})==1 and len({h(p) for p,_ in l})==1
    except OSError:return False
def send(url,path,size,tick):
    """보내면서 해시를 함께 잰다"""
    u=urllib.parse.urlsplit(url);h=hashlib.sha256();gone=0
    c=(http.client.HTTPSConnection if u.scheme=='https' else http.client.HTTPConnection)(u.netloc,timeout=300)
    try:
        with open(path,'rb') as f:
            c.putrequest('PUT',u.path+'?'+u.query);c.putheader('Content-Length',str(size));c.endheaders()
            while True:
                b=f.read(1<<18)
                if not b:break
                h.update(b);c.send(b);gone+=len(b);tick(len(b))
        r=c.getresponse();r.read()
        if r.status!=200:raise RuntimeError('버킷이 %s로 답했어요'%r.status)
        return h.hexdigest()
    except BaseException:tick(-gone);raise
    finally:c.close()
def main():
    global TOKEN
    TOKEN=os.environ.get('SSAM_TOKEN','').strip()
    if not TOKEN:stop('관리자 화면에서 명령어를 다시 복사해 주세요.')
    try:sys.stdout.reconfigure(encoding='utf-8',errors='replace')
    except Exception:pass
    say('쌤 학교 족보 올리기 · 원본은 읽기만 해요')
    db=os.environ.get('SSAM_DB') or DB
    if not os.path.isfile(db):
        say('DB 파일이 %s 에 없어요. ssam.sqlite를 이 창에 끌어다 놓고 Enter를 누르세요.'%db)
        try:db=tidy(input('> '))
        except EOFError:db=''
        if not os.path.isfile(db):stop('DB 파일을 찾지 못했어요.')
    dirs=[d for d in (os.environ.get('SSAM_PDF') or '').split('|') if d] or DIRS
    say('DB 읽는 중: '+db);exams,out=read(db);say('  시험지 %d개'%len(exams))
    say('PDF 찾는 중: '+', '.join(dirs));files,n=scan(dirs,exams);say('  PDF %d개'%n)
    ready=[];why=Counter()
    for no,e in exams.items():
        l=files.get(no);o=out.get(no)
        if not l:why['PDF 없음']+=1;continue
        if o and BAD.search(str(o['status'] or '')):why['변환이 덜 됨']+=1;continue
        if len(l)>1:
            if not same(l):why['번호는 같고 내용이 다름']+=1;continue
        p,s=next((f for f in l if o and o['pdf_path'] and norm(f[0])==norm(str(o['pdf_path']))),l[0])
        if s<100:why['빈 파일']+=1;continue
        if o and str(o['pdf_bytes'] or '').isdigit() and int(o['pdf_bytes']) not in(0,s):why['DB와 크기가 다름']+=1;continue
        ready.append((no,p,s,str((o or {}).get('pdf_sha256') or '').lower()))
    total=sum(r[2] for r in ready)
    say('\n올릴 수 있는 시험지 %d개, 모두 %s'%(len(ready),big(total)))
    for k,v in why.most_common():say('  올리지 않음 · %s: %d개'%(k,v))
    ask('/v1/bulk/exams/pc',{'exams':len(exams),'pdfs':n,'ready':len(ready),'bytes':total,'skip':dict(why)})
    if not ready:stop('올릴 시험지가 없어요.')
    limit=int(os.environ.get('SSAM_LIMIT') or 0)
    # 시험 삼아 올릴 때는 시험지가 가장 많은 학교 것을 고른다. 앱에서 한 학교로 확인할 수 있다
    school=lambda r:str(exams[r[0]]['school'])
    if limit:
        top=Counter(map(school,ready)).most_common(1)[0][0];ready=[r for r in ready if school(r)==top][:limit];say('이번에는 %s 시험지 %d개만 올려요.'%(top,len(ready)))
    elif sys.stdin.isatty():
        try:
            if input('\n모두 올릴까요? 올리려면 Enter, 그만두려면 n을 누르세요. ').strip().lower().startswith('n'):stop('올리지 않았어요.')
        except EOFError:pass
    ready.sort(key=lambda r:(str(exams[r[0]]['year'] or ''),school(r)),reverse=True)
    total=sum(r[2] for r in ready);lock=threading.Lock();sent=[0];t0=time.time();tty=sys.stdout.isatty();c=Counter();last=[0]
    def bar(force=False):
        if not force and time.time()-last[0]<(.5 if tty else 30):return
        last[0]=time.time();v=sent[0]/max(1,time.time()-t0);left=(total-sent[0]-skip[0])/max(1,v)
        t='%d/%d개 · %s 보냄 · 초당 %s · 남은 시간 약 %s'%(sum(c.values()),len(ready),big(sent[0]),big(v),'%d시간 %d분'%(left//3600,left%3600//60) if sent[0] else '계산 중')
        if tty:sys.stdout.write('\r\033[K'+t);sys.stdout.flush()
        else:say(t)
    skip=[0]
    def tick(x):
        with lock:sent[0]+=x;bar()
    def one(x):
        (no,p,s,sha),plan=x
        for k in range(4):
            try:
                got=send(plan['url'],p,s,tick)
                if sha and len(sha)==64 and got!=sha:return no,'파일이 DB에 적힌 해시와 달라요'
                return no,''
            except Exception as e:
                if k==3:return no,str(e)
                time.sleep(3*(k+1))
    left=ready;fails={}
    for round_ in range(3):
        again=[]
        for i in range(0,len(left),50):
            some=left[i:i+50]
            rows=[]
            for no,p,s,sha in some:
                e=exams[no];rows.append({'no':no,'name':os.path.basename(p),'size':s,'title':e['title'],'school':e['school'],'region':e['region'],'level':e['school_type'],'grade':e['grade'],'term':e['semester'],'kind':e['exam_type'],'subject':e['subject'],'year':e['year'],'questions':e['question_count']})
            plans=ask('/v1/bulk/exams/sign',{'files':rows})['files'];jobs=[]
            for r,p in zip(some,plans):
                if p['state']=='put':jobs.append((r,p))
                elif p['state']=='have':c['이미 올라와 있음']+=1;skip[0]+=r[2]
                else:c['올릴 수 없음']+=1;skip[0]+=r[2];fails[r[0]]=p.get('note','')
            with ThreadPoolExecutor(6) as pool:got=list(pool.map(one,jobs))
            ok=[no for no,e in got if not e];by={r[0]:r for r,_ in jobs};bad=set()
            if ok:bad=set(ask('/v1/bulk/exams/done',{'nos':ok})['bad'])
            c['올림']+=len(ok)-len(bad)
            for no,e in got:
                if '해시' in e:c['올릴 수 없음']+=1;fails[no]=e
                elif e or no in bad:again.append(by[no]);fails[no]=e or '끝까지 올라가지 않았어요'
                else:fails.pop(no,None)
            bar(True)
        left=again
        if not left:break
        say('\n실패한 %d개를 다시 해 볼게요.'%len(left))
    say('\n\n끝났어요.')
    for k,v in c.most_common():say('  %s: %d개'%(k,v))
    if left:say('  실패: %d개 · 같은 명령을 다시 실행하면 이어서 올려요'%len(left))
    for no,e in list(fails.items())[:20]:say('    %s · %s'%(no,e))
    say('관리 화면에서 확인하세요: '+BASE+'/admin#exams')
    if left:sys.exit(1)
try:main()
except KeyboardInterrupt:stop('멈췄어요. 같은 명령을 다시 실행하면 이어서 올려요.')
except RuntimeError as e:stop(str(e))
