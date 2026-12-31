import {cpSync,existsSync} from "node:fs";
const r=await Bun.build({entrypoints:["src/app.tsx"],outdir:"public",target:"browser",minify:true,define:{"process.env.NODE_ENV":'"production"'}});
if(!r.success){console.error(r.logs);process.exit(1)}
const P="node_modules/pdfjs-dist/";cpSync(P+"build/pdf.worker.min.mjs","public/pdf.worker.mjs");for(const d of ["cmaps","standard_fonts"])if(!existsSync("public/"+d))cpSync(P+d,"public/"+d,{recursive:true});
console.log("화면을 만들었어요",r.outputs.map(o=>o.path.split("/").pop()).join(" "));
