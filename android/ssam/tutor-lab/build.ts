// 화면을 만들어 서버 폴더(backend/lab)에 둔다. 서버를 올릴 때 꾸러미를 받지 않아도 되게 만든 파일을 함께 올린다
import {cpSync,mkdirSync,readdirSync,rmSync} from "node:fs";
const out="../backend/lab/",P="node_modules/pdfjs-dist/";rmSync(out,{recursive:true,force:true});mkdirSync(out+"cmaps",{recursive:true});
const r=await Bun.build({entrypoints:["src/app.tsx","src/html.ts"],outdir:out,target:"browser",minify:true,define:{"process.env.NODE_ENV":'"production"'}});
if(!r.success){console.error(r.logs);process.exit(1)}
cpSync("index.html",out+"index.html");cpSync("html.html",out+"html.html");cpSync(P+"build/pdf.worker.min.mjs",out+"pdf.worker.mjs");
// 한글 PDF에 필요한 글자표만
for(const f of readdirSync(P+"cmaps"))if(/KS|Korea/i.test(f))cpSync(P+"cmaps/"+f,out+"cmaps/"+f);
cpSync(P+"standard_fonts",out+"standard_fonts",{recursive:true});
console.log("화면을 만들었어요");
