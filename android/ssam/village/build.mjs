// 마을 화면을 파일 하나로 묶어 앱 자산에 넣는다: npm install && npm run build
import{build}from'esbuild';import{readFile,writeFile,mkdir,readdir}from'node:fs/promises';import{fileURLToPath}from'node:url';import path from'node:path';
const here=path.dirname(fileURLToPath(import.meta.url)),r=f=>readFile(path.join(here,f),'utf8'),out=path.join(here,'../app/src/main/assets/village');
const b=await build({entryPoints:[path.join(here,'screen.js')],bundle:true,format:'iife',minify:true,charset:'utf8',legalComments:'inline',write:false,target:'chrome90'});
const safe=t=>t.replaceAll('</script','<\\/script');
const lic='/* ORIGIN CIVILIZATION 6.1, Jacques Gariepy, MIT License\n'+(await r('ORIGIN-LICENSE.txt')).replaceAll('*/','* /')+'\n*/\n';
// 경제 규칙(eco.js)이 쓸 표를 꺼내 둔다. engine.js 파일은 그대로 둔다
const openEngine=async()=>{const e=await r('engine.js'),m='class Sim5 extends Sim{';if(e.split(m).length!=2)throw Error('엔진에서 표를 꺼낼 자리를 못 찾음');return e.replace(m,'globalThis.X5={P5,V5,SG,en,fe,J,LINE5,L,LOW5,FOOD,WILD,I5,BY};'+m)};
const page=await r('shell.html')+'\n<script src="art.js"></script>\n<script src="sky.js"></script>\n'+((await readdir(out)).includes('cast.js')?'<script src="cast.js"></script>\n':'')+(await readdir(out)).filter(f=>/^skin\d\.js$/.test(f)).sort().map(f=>`<script src="${f}"></script>\n`).join('')+'<script>'+lic+safe(await openEngine())+'</script>\n<script>\n'+safe(await r('tribe.js'))+'</script>\n<script>\n'+safe(await r('eco.js'))+'</script>\n<script>\n'+safe(b.outputFiles[0].text)+'\n</script></body></html>\n';
await mkdir(out,{recursive:true});await writeFile(path.join(out,'index.html'),page);console.log('마을 화면',Math.round(page.length/1024)+'KB');

// 앱도 같은 능력표를 쓴다: tribe.js에서 Tribes.kt를 만든다
await import('./tribe.js');{const q=JSON.stringify,L=a=>`listOf(${a.map(q).join(',')})`,t=globalThis.TRIBE;await writeFile(path.join(here,'../app/src/main/kotlin/com/hitel/ssam/Tribes.kt'),`package com.hitel.ssam

// village/tribe.js에서 만든 파일이다. 손으로 고치지 말고 tribe.js를 고친 뒤 village에서 npm run build를 한다
data class Tribe(val name:String,val icon:String,val color:Long,val can:List<String>,val no:List<String>,val what:List<String>)
/** score: 힘, 빠르기, 꾀. lean: 다 하는 몬이 그나마 잘하는 일 */
data class Kin(val name:String,val tribe:Int,val score:List<Int>,val say:String,val mood:Int,val lean:Int)
val tribes=listOf(
${t.tribes.map((x,i)=>`    Tribe(${q(x.n)},${q(x.i)},0xFF${x.c.slice(1).toUpperCase()},${L(x.can)},${L(x.no)},${L(t.what[i])})`).join(',\n')})
val statNames=${L(t.stats)}
val jobNames=${L(t.jobs)}
val moods=${L(t.moods)}
val kins=listOf(
${t.who.map(x=>`    Kin(${q(x.n)},${x.t},listOf(${x.s}),${q(x.say)},${x.p},${x.lean})`).join(',\n')})
fun kinOf(kind:Int)=kins[kind%kins.size]
fun tribeOf(kind:Int)=tribes[kinOf(kind).tribe]
`)}
