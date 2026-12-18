// Original SSAM artwork. Uses only the CC BY 4.0 Kabi compiler, not its artwork.
// Compiler: Bryl Lim, https://github.com/bryllim/kabi-mascot (CC BY 4.0).
import {writeFileSync} from "node:fs";
import {pathToFileURL} from "node:url";
import {resolve} from "node:path";
const {compileModel}=await import(pathToFileURL(resolve(process.argv[2],"src/riv/compile.js")).href);
// SSAM's folded-paper seed: matte ivory, asymmetric facets, no limbs or mouth.
const nodes=[{id:"float",x:150,y:99},{id:"eyes",parent:"float"},{id:"satellite",parent:"float",x:68,y:-32},{id:"spark",parent:"float",x:-67,y:-41},{id:"halo",parent:"float"},{id:"leaf",parent:"float",x:-60,y:28}];
const shapes=[
{id:"shadow",x:150,y:177,ellipse:{w:88,h:10},fill:"#D6D5CC"},
{id:"orbit",parent:"halo",d:"M -92 15 C -83 65 72 68 90 12 C 102 -16 73 -28 51 -29",stroke:{color:"#9FB8AE",width:2},opacity:0.18},
{id:"body",parent:"float",d:"M -53 -16 Q -57 -27 -45 -36 L -9 -61 Q 2 -69 14 -59 L 54 -28 Q 62 -20 57 -8 L 29 48 Q 22 60 9 57 L -33 42 Q -45 38 -48 25 Z",fill:"#F6F4EE"},
{id:"foldShadow",parent:"float",d:"M -9 -61 Q 2 -69 14 -59 L 54 -28 Q 62 -20 57 -8 L 29 48 Q 22 60 9 57 L -4 6 Z",fill:"#DEDCD1"},
{id:"foldLight",parent:"float",d:"M -53 -16 Q -57 -27 -45 -36 L -9 -61 L -4 6 L -48 25 Z",fill:"#FFFEF7"},
{id:"foldLine",parent:"float",d:"M -9 -61 L -4 6 L 9 57",stroke:{color:"#C2C3B8",width:1.6},opacity:0.75},
{id:"eyeL",parent:"eyes",x:-21,y:-5,ellipse:{w:7,h:8},fill:"#2F4540"},
{id:"eyeR",parent:"eyes",x:15,y:-5,ellipse:{w:7,h:8},fill:"#2F4540"},
{id:"sat",parent:"satellite",d:"M -12 -12 Q -9 -16 -4 -12 L 14 -1 Q 18 2 13 7 L -3 16 Q -7 18 -9 13 Z",fill:"#2F6B66"},
{id:"satFacet",parent:"satellite",d:"M -12 -12 L 14 -1 L -9 13 Z",fill:"#6D9690"},
{id:"leafBody",parent:"leaf",d:"M -14 -10 Q -10 -16 -5 -13 L 13 0 Q 16 4 11 8 L -4 12 Q -10 14 -12 8 Z",fill:"#9FB8AE"},
{id:"star",parent:"spark",d:"M 0 -10 C 2 -3 3 -2 10 0 C 3 2 2 3 0 10 C -2 3 -3 2 -10 0 C -3 -2 -2 -3 0 -10 Z",fill:"#E8C9A8",opacity:0}
];
const rest={x:150,y:99,rotation:0,scaleX:1,scaleY:1};
const track=(target,prop,keys)=>({target,prop,keys:keys.map(([t,v,e])=>[t,v,e||"easeInOut"])});
const states=["idle","welcome","explore","explain","select","celebrate","encourage","ready"];
const poses=[
 // x, y, rotation, scaleX, scaleY, satellite tilt, star opacity
 [[0,150,99,0,1,1,0,0],[1.5,150,93,2,1.02,0.98,7,0],[3,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,76,-10,0.94,1.06,25,1],[1,150,103,7,1.08,0.93,-10,0.6],[1.7,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.45,185,88,13,1.03,0.97,40,0.4],[1.05,114,91,-13,1,1,-35,0.2],[1.7,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,88,-12,1.02,0.98,45,0.8],[1.2,150,91,-5,1,1,18,0.3],[2,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.26,150,108,0,1.13,0.82,15,0.5],[0.55,150,76,6,0.93,1.08,-22,1],[1.1,150,99,0,1,1,0,0]],
 [[0,64,98,-20,0.7,0.7,0,0],[0.42,116,65,0,1.03,1.03,65,1],[0.8,205,66,360,0.86,0.86,140,1],[1.25,150,88,360,1.06,0.94,210,1],[1.8,150,99,360,1,1,360,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,108,-5,1.03,0.95,-12,0],[1.1,150,93,5,1,1,12,0.35],[2,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,83,4,1.04,1.04,30,0.85],[1,150,96,-4,1,1,-15,0.4],[1.6,150,99,0,1,1,0,0]]
];
const animations=states.map((name,i)=>{
 const frames=poses[i];const tracks=["x","y","rotation","scaleX","scaleY"].map((prop,j)=>track("float",prop,frames.map(f=>[f[0],f[j+1]])));
 tracks.push(track("satellite","rotation",frames.map(f=>[f[0],f[6]])),track("star","opacity",frames.map(f=>[f[0],f[7]])),track("leaf","rotation",frames.map(f=>[f[0],-f[6]*0.45])),track("orbit","opacity",frames.map(f=>[f[0],0.18+f[7]*0.5])));
 return {name,duration:frames.at(-1)[0],loop:i===0?"loop":"oneShot",fps:60,tracks};
});
animations.push({name:"blink",duration:4,loop:"loop",tracks:["eyeL","eyeR"].map(id=>track(id,"scaleY",[[0,1],[1.7,1],[1.78,0.12],[1.9,1],[3.6,1],[3.68,0.15],[3.8,1],[4,1]]))});
for(const axis of ["x","y"]){for(const v of [-1,0,1])animations.push({name:"look"+axis+v,duration:1,loop:"loop",tracks:[track("eyes",axis,[[0,v*6],[1,v*6]])]});}
const layers=[{name:"Reaction",entry:"idle",states:states.map(name=>({name,animation:name})),transitions:states.flatMap(from=>states.flatMap((to,i)=>from!==to?[{from,to,duration:160,ease:"easeInOut",conditions:[{input:"reaction",op:"eq",value:i}]}]:[]))},{name:"Blink",entry:"blink",states:[{name:"blink",animation:"blink"}],transitions:[]},...["x","y"].map(axis=>({name:"Gaze"+axis,entry:"look",states:[{name:"look",blend:{input:"look"+axis.toUpperCase(),animations:[-1,0,1].map(v=>({animation:"look"+axis+v,value:v}))}}],transitions:[]}))];
const model={name:"SSAM Folded Seed",artboard:{name:"SSAM",width:300,height:200},nodes,shapes,animations,stateMachines:[{name:"SSAM Reaction",inputs:[{name:"reaction",type:"number",value:0},{name:"lookX",type:"number",value:0},{name:"lookY",type:"number",value:0}],layers}]};
const out=compileModel(model);writeFileSync(process.argv[3],out);writeFileSync(process.argv[3]+".model.json",JSON.stringify(model,null,2));console.log("SSAM_RIVE_COMPILED",out.length,"bytes",states.length,"reaction states",layers.length,"layers");

// A second artboard file for the SSAM v5 reference. The v4 demo keeps the seed.
const tutorShapes=[
  {id:"body",parent:"float",fill:"#5049A6",d:"M -59 -25 C -67 -62 -49 -76 -17 -64 C 6 -52 16 -78 40 -68 C 65 -60 49 -34 62 -19 C 85 6 80 28 51 39 C 23 46 27 73 2 74 C -24 76 -22 48 -49 42 C -76 36 -83 15 -65 -6 Q -58 -13 -59 -25 Z"},
  {id:"eyeL",parent:"eyes",x:-22,y:-8,ellipse:{w:10,h:19},fill:"#FFFFFF"},
  {id:"eyeR",parent:"eyes",x:22,y:-8,ellipse:{w:10,h:19},fill:"#FFFFFF"},
  {id:"smile",parent:"eyes",d:"M -10 12 Q 0 22 10 12",stroke:{color:"#FFFFFF",width:4}},
  {id:"signal",parent:"satellite",x:-16,y:-21,ellipse:{w:27,h:27},fill:"#B6E95E"},
  shapes.find(s=>s.id==="star")
];
const tutorAnimations=animations.map(a=>({...a,tracks:a.tracks.filter(t=>!["leaf","orbit"].includes(t.target))}));
for(const a of tutorAnimations){
  if(["ready","explain"].includes(a.name)){
    a.loop="loop";
    a.tracks.push(track("smile","scaleY",[[0,1],[.3,1.5],[.55,.8],[.9,1.6],[a.duration,1]]));
  }
}
const tutor=compileModel({...model,name:"SSAM Tutor",shapes:tutorShapes,animations:tutorAnimations});
const tutorPath=resolve(process.argv[3],"..","ssam-v5.riv");
writeFileSync(tutorPath,tutor);
console.log("SSAM_V5_RIVE_COMPILED",tutor.length,"bytes");

import {copyFileSync} from 'node:fs';
import {createRequire} from 'node:module';
const requireFromApp=createRequire(resolve(process.cwd(),'package.json'));
copyFileSync(requireFromApp.resolve('@rive-app/canvas'),resolve(process.cwd(),'public/home-review/rive.js'));
