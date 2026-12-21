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
console.log('SSAM:',subjects.length,'subjects',lib.c.length,'courses',home.quizzes.length,'questions')
