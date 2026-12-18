"""Build a private SQLite master and a minimized static projection for SSAM."""
from pathlib import Path
import json,sys,sqlite3,hashlib,gzip,re,unicodedata,collections
from openpyxl import load_workbook
src=Path(sys.argv[1])
out=Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
w=load_workbook(src,read_only=True,data_only=True)
def rows(n):
 it=w[n].values;width=len(next(it))
 return [list(v)+[None]*(width-len(v)) for v in it]
courses,links,books,reviews,special=map(rows,['강좌목록','강좌별연결','도서목록','미연결검토','신규특별강좌'])
w.close()
assert [len(x) for x in [courses,links,books,special]]==[1476,80340,18109,79]
db=out/'ssam.sqlite'
tmp=out/'ssam.new.sqlite'
tmp.unlink(missing_ok=True)
con=sqlite3.connect(tmp)
con.executescript("""
PRAGMA foreign_keys=ON;
CREATE TABLE course(id TEXT PRIMARY KEY,title TEXT NOT NULL,level TEXT,grade INTEGER,term TEXT,subject TEXT,goals TEXT,kind TEXT,focus TEXT,doc_count INTEGER,examples TEXT,status TEXT);
CREATE TABLE document(id TEXT PRIMARY KEY,title TEXT NOT NULL,url TEXT,level TEXT,grade INTEGER,term TEXT,subject TEXT,edition TEXT,kind TEXT,status TEXT,course_count INTEGER,src_no INTEGER,src_level TEXT,src_subject TEXT,src_edition TEXT,src_decision TEXT);
CREATE TABLE course_document(course_id TEXT REFERENCES course(id),document_id TEXT REFERENCES document(id),status TEXT,reason TEXT,PRIMARY KEY(course_id,document_id)) WITHOUT ROWID;
CREATE INDEX reverse_lookup ON course_document(document_id);
CREATE TABLE review(document_id TEXT PRIMARY KEY REFERENCES document(id),previous TEXT,result TEXT,domain TEXT,topic TEXT,course_ids TEXT,reason TEXT);
CREATE TABLE provenance(source TEXT,sha256 TEXT);
CREATE VIEW course_library AS SELECT c.id course_id,c.title course,d.id document_id,d.title book,d.url,m.status,m.reason FROM course_document m JOIN course c ON m.course_id=c.id JOIN document d ON m.document_id=d.id;
""")
def insert(t,rs):
 con.executemany('INSERT INTO '+t+' VALUES ('+','.join(['?']*len(rs[0]))+')',rs)
insert('course',courses);insert('document',books)
insert('course_document',[[r[0],r[2],r[4],r[5]] for r in links])
insert('review',[[r[0],*r[3:]] for r in reviews])
insert('provenance',[[src.name,hashlib.sha256(src.read_bytes()).hexdigest()]])
con.commit()
assert con.execute('pragma integrity_check').fetchone()==('ok',) and not con.execute('pragma foreign_key_check').fetchall()
assert con.execute('select count(*) from course where doc_count!=(select count(*) from course_document where course_id=course.id)').fetchone()==(0,)
assert con.execute('select count(*) from document where course_count!=(select count(*) from course_document where document_id=document.id)').fetchone()==(0,)
# Keep the source and the review backlog out of the public Pages bundle.
docs=[];ix={}; hidden=0
for id,t,url,level,g,term,sub,ed,kind,status,n,*_ in con.execute('select * from document where course_count>0 order by src_no'):
 t=unicodedata.normalize('NFC',t).strip()
 if re.search(r'\b0\d{1,2}[-. ]\d{3,4}[-. ]\d{4}|\w+@\w+\.|\b\d{6}-[1-4]\d{6}|주민등록|여권번호|주소록|이력서|epstein|porn|fuck|성적표|전화번호|연락처|개인정보|계좌번호',t,re.I) or not re.match(r'https://(?:www\.)?scribd\.com/document/'+id+r'(?:/|$)',url):
  hidden+=1;continue
 t=re.sub(r'uploaded by .*$', '',t, flags=re.I).strip() or '제목 확인 필요'
 ix[id]=len(docs);docs.append([id,t,kind,ed,level,g,term])
pairs=collections.defaultdict(list)
states=['범위 일치','주제 일치','추가 연결 후보','신규 기획 후보','검토 필요']
for cid,did,st in con.execute('select course_id,document_id,status from course_document'):
 if did in ix:pairs[cid].append(ix[did]*10+states.index(st))
def rank(k):
 _,t,kind,ed,*_=docs[k//10]
 aux=bool(re.search('교사용|정답|해설|답지|빠답|교사|해답|정오표',t)) or kind.startswith('정답')
 return (aux,'2015' in ed,k%10,kind!='교재 후보','본문' not in t,len(t),k)
focus={r[0]:r[8].replace(' ','') for r in courses}
for cid,a in pairs.items():
 def relevance(k):
  t=docs[k//10][1].replace(' ','')
  return (rank(k)[0],focus[cid] not in t,not bool(re.search(r'교과서|완자|개념원리|블랙라벨|올림포스|수능특강|우공비|개념쎈',t)),rank(k)[1:])
 a.sort(key=relevance)
payload=dict(c=[[r[0],r[1],r[2],r[3] or 0,str(r[4] or 0),r[5],r[6].split(','),r[7],r[8]] for r in courses],d=docs,p=pairs,s=states)
js='window.SSAMLibrary='+json.dumps(payload,ensure_ascii=False,separators=(',',':'))+';\n'
(out/'library.js').write_text(js)
(out/'library.js.gz').write_bytes(gzip.compress(js.encode(),compresslevel=9,mtime=0))
print(len(docs),hidden,len(pairs),sum(map(len,pairs.values())),len(js),len((out/'library.js.gz').read_bytes()))
con.close();tmp.replace(db)
