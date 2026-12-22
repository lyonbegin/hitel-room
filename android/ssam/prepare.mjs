// Generate content from the education branch. No web code is executed on the phone.
import fs from 'node:fs'
import vm from 'node:vm'
import {gunzipSync} from 'node:zlib'
import path from 'node:path'
const src='../../tools/education-ssam-a2ui/home-review/'
const dir=process.argv[2]
fs.mkdirSync(dir,{recursive:true})
const file=fs.readFileSync(src+'study-home.js','utf8')
function portion(start,end){let a=file.indexOf(start),b=file.indexOf(end,a); if(a<0||b<0)throw Error(start);return file.slice(a,b)}
const code=[portion('const courses=','const paths='),portion('const subjectArt=','const known='),portion('const examples=','const skills=')].join('\n')
const home=vm.runInNewContext(code+'\n;({courses,subjectArt,examples,goals,quick,aim})',Object.create(null),{timeout:1000})
const lib=JSON.parse(gunzipSync(fs.readFileSync(src+'library.js.gz')).toString().split(/^[^=]+=/)[1].trim().replace(/;$/,''))
const questions=JSON.parse(fs.readFileSync('../../tools/education-photo-openui/official/tutor-questions.json'))
const subjects=[...new Set(lib.c.map(row=>row[5]))]
if(lib.c.length<1400||subjects.length!==21||home.courses.length!==24)throw Error('Study home changed')
home.subjects=[...new Set([...Object.keys(home.subjectArt).filter(s=>subjects.includes(s)),...subjects])]
home.catalog=lib.c.map(c=>({id:c[0],name:c[1].replace('공통·미지정 ',''),level:c[2],grade:c[3]||0,subject:c[5],goals:c[6],focus:c[8]||'',books:(lib.p[c[0]]||[]).filter(i=>i%10<2).map(i=>lib.d[Math.floor(i/10)]?.[1]).filter(Boolean).slice(0,3)}))
home.quizzes=Object.entries(questions).map(([id,q])=>({id,...q}))
fs.writeFileSync(path.join(dir,'education.json'),JSON.stringify(home))
fs.cpSync(src+'study-photos',path.join(dir,'study-photos'),{recursive:true})
// 자료탐색·학교정보·쌤 찾기: 웹 소스의 데이터와 과정 생성 코드를 빌드 때 실행해 한 파일로 만든다
const read=name=>fs.readFileSync(src+name,'utf8')
const cut=(text,start,end)=>{const a=text.indexOf(start),b=text.indexOf(end,a);if(a<0||b<0)throw Error(start);return text.slice(a,b)}
const run=code=>JSON.parse(JSON.stringify(vm.runInNewContext(code,Object.create(null),{timeout:5000})))
const page=read('index.html'),cat=read('course-catalog.js')
const made=run(cut(cat,'(() => {','const library=window.SSAMLibrary;')+'return {sources:SOURCES,courses}})()')
const origin=new Map(made.courses.map(c=>[c.id,c]))
// 교재 표지 목록(books.js)은 웹 배포 때 만들어지는 파일이라 저장소에 따로 보관한다
const books=JSON.parse(fs.readFileSync('books.json','utf8'))
const data=run(cut(page,'const data=[',';\nfunction exampleMode').replace('const data=','(')+')')
const samples=run(cut(page,'const sampleDb=[','const statusNames').replace('const sampleDb=','(').replace(/;\s*$/,')'))
const schools=run(cut(page,'const schoolSamples=[','];').replace('const schoolSamples=','(')+'])')
const exams=run(cut(page,' const exams=[','\n').replace(' const exams=','(').replace(/;\s*$/,')'))
const extra=run(cut(cat,'const extraCovers=[','const knownCovers')+';extraCovers')
// 체험 화면 자료: 기간별 과정, 맞춤 학습 단원, 홈 추천 수업, 기출 특집
const tracks=run(cut(page,'const tracks=[',"\n const key='ssam-timed-progress-v1'").replace('const tracks=','(').replace(/;\s*$/,')'))
const seeds=run(cut(page,'const seeds=[','const units=seeds.map').replace('const seeds=','(').replace(/;\s*$/,')'))
const papers=run(cut(page,'const paperSamples=[','];').replace('const paperSamples=','(')+'])')
const catalog={
 courses:lib.c.map(([id,title,level,grade,term,subject,goals,kind,focus])=>{const b=origin.get(id);return [id,title,level,grade,term,subject,goals,kind,focus,b?.prep?1:0,b?.tags||[subject],b?.sources||[]]}),
 sources:made.sources,docs:lib.d.map(d=>[d[0],d[1],d[2],d[3]]),refs:lib.p,match:lib.s,
 books,extra,five:data.map(d=>d[0]),samples,exams,schools,tracks,seeds,papers,lines:data
}
if(catalog.docs.length<10000||catalog.sources.length<20||exams.length!==6||samples.length<9||schools.length<8||tracks.length!==4||seeds.length!==15||papers.length<3)throw Error('Catalog changed')
fs.writeFileSync(path.join(dir,'catalog.json'),JSON.stringify(catalog))
fs.cpSync('covers',path.join(dir,'covers'),{recursive:true})
fs.copyFileSync(src+'sample-exams.pdf',path.join(dir,'sample-exams.pdf'))
console.log('Catalog:',catalog.courses.length,'courses',catalog.docs.length,'documents',catalog.sources.length,'sources',exams.length,'exams')
console.log('SSAM:',subjects.length,'subjects',lib.c.length,'courses',home.quizzes.length,'questions')
