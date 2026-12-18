"""Optional same-origin service. Serve the built directory locally or behind TLS.
No card data, payouts, API keys, chat text or answers are accepted.
"""
from contextlib import closing
from datetime import date,timedelta
from hashlib import sha256
from http.server import SimpleHTTPRequestHandler,ThreadingHTTPServer
import json,os,secrets,sqlite3,sys,time
from pathlib import Path

DB=os.getenv('SSAM_DB','ssam-rooms.sqlite3')
ENDPOINT='/hitel-room/education/ssam-demo/v5/community'
def check(cond,message):
    if not cond:raise ValueError(message)
def number(v,lo,hi):
    check(type(v)==int and lo<=v<=hi,'수치 범위를 확인하세요.')
    return v
def string(v,limit):
    check(isinstance(v,str) and 0<len(v.strip())<=limit,'입력 항목을 확인하세요.')
    return v.strip()
def digest(s):return sha256(s.encode()).hexdigest()
def init():
    with closing(sqlite3.connect(DB)) as db:
        db.execute('PRAGMA journal_mode=WAL')
        db.execute('CREATE TABLE IF NOT EXISTS starts (day TEXT, grade TEXT, subject TEXT, book TEXT, device TEXT, PRIMARY KEY(day,grade,subject,book,device))')
        db.execute('CREATE TABLE IF NOT EXISTS groups_v1 (id TEXT PRIMARY KEY, data TEXT NOT NULL)')
def summary(r,who):
    people=r['people'];n=len(people);mine=who in people;owner=r['owner']==who
    info={k:r[k] for k in ['id','kind','title','grade','deadline','capacity','amount','public','phase','revision']}
    info.update(count=n,owner=owner,member=mine,expired=r['deadline']<date.today().isoformat())
    if r['kind']=='class':
        shares=[r['amount']//n+(i<r['amount']%n) for i in range(n)] if n else []
        info.update(current=shares,agreedCount=len(r['agreed']),mine=shares[people.index(who)] if mine else None,
                    after=r['amount']//(n+1),agreed=who in r['agreed'])
    else:
        info.update(review=r.get('review') if owner or who in r['agreed'] else None,target=r['target'],score=r['score'],proposed=sum(r['offers'].values()),
                    myOffer=r['offers'].get(who),accepted=sum(v for k,v in r['offers'].items() if k in r['agreed']),
                    prepaid=0,paid=0)
        if owner:info['offers']=[dict(id=x,amount=v,accepted=x in r['agreed']) for x,v in r['offers'].items()]
    if owner:info['invite']=r['invite']
    return info
def transact(who,p):
    op=p.get('op')
    with closing(sqlite3.connect(DB,timeout=8)) as db,db:
        db.execute('BEGIN IMMEDIATE')
        if op in ('start','ranking'):
            grade=string(p['grade'],8);subject=string(p['subject'],15)
            today=date.today()
            db.execute('DELETE FROM starts WHERE day < ?',((today-timedelta(days=6)).isoformat(),))
            if op=='start':
                book=string(p['book'],80)
                db.execute('INSERT OR IGNORE INTO starts VALUES(?,?,?,?,?)',(today.isoformat(),grade,subject,book,digest(who+today.isoformat()+book)))
                return {'recorded':True}
            rows=db.execute("SELECT book,COUNT(*) FROM starts WHERE grade=? AND (subject=? OR ?='전체') GROUP BY book ORDER BY COUNT(*) DESC,book LIMIT 100",(grade,subject,subject))
            return [dict(book=k,count=n) for k,n in rows]
        if op=='list':
            rows=(json.loads(t[0]) for t in db.execute('SELECT data FROM groups_v1 ORDER BY rowid DESC'))
            return [summary(r,who) for r in rows if who==r['owner'] or who in r['people'] or
                    (r['public'] and r['phase']=='open' and r['deadline']>=date.today().isoformat())][:200]
        if op=='create':
            kind=p.get('kind');check(kind in ['class','mission'],'유형을 확인하세요.')
            deadline=date.fromisoformat(p['deadline']);check(deadline>=date.today(),'마감일을 확인하세요.')
            r=dict(id=secrets.token_hex(16),owner=who,invite=secrets.token_urlsafe(24),kind=kind,revision=1,
              title=string(p['title'],180),grade=string(p['grade'],8),deadline=deadline.isoformat(),
              amount=number(p['amount'],0,100000000),capacity=number(p['capacity'],1,50),public=kind=='class' and p.get('public') is True,
              phase='open',people=[who] if kind=='class' else [],offers={},agreed=[])
            if kind=='mission':r.update(target=number(p['target'],1,1000),score=number(p['score'],0,100))
            db.execute('INSERT INTO groups_v1 VALUES(?,?)',(r['id'],json.dumps(r)))
            return summary(r,who)
        row=db.execute('SELECT data FROM groups_v1 WHERE id=?',(string(p.get('id'),32),)).fetchone()
        check(row,'초대를 확인하세요.')
        r=json.loads(row[0]);people=r['people'];owner=r['owner']==who
        check(owner or who in people or r['public'] or secrets.compare_digest(r['invite'],str(p.get('invite',''))),'초대를 확인하세요.')
        if op=='view':return summary(r,who)
        check(r['phase'] not in ['cancelled','registered'],'이미 종료되었습니다.')
        check(r['revision']==p.get('revision'),'조건이 변경됐습니다. 새로 고침 후 확인하세요.')
        if op=='cancel':
            check(owner,'관리자만 취소할 수 있습니다.');r['phase']='cancelled'
        elif op=='leave':
            check(who in people and not owner,'참여자만 나갈 수 있습니다.')
            people.remove(who);r['offers'].pop(who,None);r['agreed']=[];r['phase']='open'
        elif op in ('join','offer'):
            check(r['phase']=='open' and r['deadline']>=date.today().isoformat(),'모집이 종료되었습니다.')
            check(not owner and who not in people and len(people)<r['capacity'],'이미 참여했거나 자리가 없습니다.')
            check((op=='join')==(r['kind']=='class'),'참여 방식을 확인하세요.')
            if op=='offer':r['offers'][who]=number(p.get('amount'),1,10000000)
            people.append(who)
        elif op=='close':
            check(owner and r['kind']=='class' and r['phase']=='open','마감할 수 없습니다.')
            r['phase']='confirm'
        elif op=='confirm':
            check(r['phase']=='confirm' and who in people and who not in r['agreed'],'다시 확인해 주세요.')
            r['agreed'].append(who)
            if len(people)==len(r['agreed']):r['phase']='awaiting_payment' if r['amount'] else 'registered'
        elif op=='review':
            check(owner and r['kind']=='mission' and not r.get('review'),'이미 요청했거나 권한이 없습니다.')
            check(len(r['agreed'])>0,'동의한 응원자가 있어야 합니다.')
            r['review']=dict(count=number(p['count'],0,100000),rate=number(p['rate'],0,100),date=date.today().isoformat())
        elif op=='approve':
            check(owner and p.get('offer') in r['offers'] and p['offer'] not in r['agreed'],'제안 금액을 확인하세요.')
            check(r['deadline']>=date.today().isoformat(),'기간이 끝났습니다.')
            r['agreed'].append(p['offer'])
        else:raise ValueError('지원하지 않는 동작입니다.')
        r['revision']+=1
        db.execute('UPDATE groups_v1 SET data=? WHERE id=?',(json.dumps(r),r['id']))
        return summary(r,who)
class App(SimpleHTTPRequestHandler):
    def answer(self,code,result):
        blob=json.dumps(result).encode()
        self.send_response(code);self.send_header('Content-Type','application/json')
        self.send_header('Cache-Control','no-store');self.send_header('Content-Length',str(len(blob)))
        self.end_headers();self.wfile.write(blob)
    def do_GET(self):
        if self.path==ENDPOINT:return self.answer(200,{'service':'ssam-v5'})
        return super().do_GET()
    def do_POST(self):
        try:
            check(self.path==ENDPOINT and self.headers.get_content_type()=='application/json','요청 경로를 확인하세요.')
            size=number(int(self.headers.get('Content-Length','0')),1,8192)
            token=string(self.headers.get('X-SSAM-Device'),128);check(len(token)>=32,'기기를 확인하세요.')
            payload=json.loads(self.rfile.read(size));check(isinstance(payload,dict),'요청을 확인하세요.')
            return self.answer(200,transact(digest(token),payload))
        except (KeyError,ValueError,TypeError) as e:return self.answer(400,{'error':str(e)})
if __name__=='__main__':
    root=Path(sys.argv[1]).resolve()
    check(not Path(DB).resolve().is_relative_to(root),'DB must be outside static root')
    DB=str(Path(DB).resolve());init();os.chdir(root)
    ThreadingHTTPServer(('127.0.0.1',int(os.getenv('PORT','8767'))),App).serve_forever()
