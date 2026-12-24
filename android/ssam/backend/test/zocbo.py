# 시험에 쓸 가짜 족보 DB와 PDF: 정상 15개(그중 하나는 해시가 다름)와 올리면 안 되는 4개
import hashlib,os,shutil,sqlite3,sys
at=sys.argv[1];one=at+'/one.pdf';d=open(one,'rb').read();h=hashlib.sha256(d).hexdigest()
for x in('D/sub','Z'):os.makedirs(at+'/'+x)
c=sqlite3.connect(at+'/s.sqlite')
c.execute('create table readflow_exam(exam_no integer primary key,title text,year text,school text,region text,school_type text,grade text,semester text,exam_type text,subject text,question_count int,raw_json blob)')
c.execute('create table readflow_pdf_output(exam_no int,status text,pdf_path text,pdf_bytes int,pdf_sha256 text)')
for i in range(19):
    n=15071500+i;mid=i<12
    c.execute('insert into readflow_exam values(?,?,?,?,?,?,?,?,?,?,?,?)',(n,'시험지 %d'%i,'%d년'%(2020+i%5),'강서중학교' if mid else '등촌고등학교','서울','중학교' if mid else '고등학교','%d학년'%(i%3+1),'%d학기'%(i%2+1),'중간고사' if i%2 else '기말고사',['수학','영어'][i%2],20,'{}'))
    p='%s/%s/%d.pdf'%(at,'D/sub' if i%2 else 'Z',n)
    if i!=15:shutil.copy(one,p)
    if i==17:open(at+'/D/sub/%d.pdf'%n,'wb').write(d+b'x') if i%2==0 else open(at+'/Z/%d.pdf'%n,'wb').write(d+b'x')
    c.execute('insert into readflow_pdf_output values(?,?,?,?,?)',(n,'partial' if i==16 else 'done',p,len(d)+(5 if i==18 else 0),'0'*64 if i==14 else h))
c.commit()
