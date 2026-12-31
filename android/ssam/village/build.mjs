// 마을 화면을 파일 하나로 묶어 앱 자산에 넣는다: npm install && npm run build
import{build}from'esbuild';import{readFile,writeFile,mkdir}from'node:fs/promises';import{fileURLToPath}from'node:url';import path from'node:path';
const here=path.dirname(fileURLToPath(import.meta.url)),r=f=>readFile(path.join(here,f),'utf8'),out=path.join(here,'../app/src/main/assets/village');
const b=await build({entryPoints:[path.join(here,'screen.js')],bundle:true,format:'iife',minify:true,charset:'utf8',legalComments:'inline',write:false,target:'chrome90'});
const safe=t=>t.replaceAll('</script','<\\/script');
const lic='/* ORIGIN CIVILIZATION 6.1, Jacques Gariepy, MIT License\n'+(await r('ORIGIN-LICENSE.txt')).replaceAll('*/','* /')+'\n*/\n';
const page=await r('shell.html')+'\n<script src="icons.js"></script><script src="mons-texture.js"></script><script src="sites-texture.js"></script><script src="art.js"></script>\n<script>'+lic+safe(await r('engine.js'))+'</script>\n<script>\n'+safe(b.outputFiles[0].text)+'\n</script></body></html>\n';
await mkdir(out,{recursive:true});
for(const [file,name] of [['mons','MON_TEXTURE'],['sites','SITE_TEXTURE']]){
 const data=await readFile(path.join(out,file+'.webp'));
 await writeFile(path.join(out,file+'-texture.js'),'window.'+name+'="data:image/webp;base64,'+data.toString('base64')+'";\n');
}
await writeFile(path.join(out,'index.html'),page);console.log('마을 화면',Math.round(page.length/1024)+'KB');
