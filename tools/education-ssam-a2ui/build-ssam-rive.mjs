// Original SSAM artwork. Uses only the CC BY 4.0 Kabi compiler, not its artwork.
// Compiler: Bryl Lim, https://github.com/bryllim/kabi-mascot (CC BY 4.0).
import {writeFileSync} from "node:fs";
import {pathToFileURL} from "node:url";
import {resolve} from "node:path";
const {compileModel}=await import(pathToFileURL(resolve(process.argv[2],"src/riv/compile.js")).href);
const nodes=[{id:"float",x:150,y:99},{id:"eyes",parent:"float"},{id:"satellite",parent:"float",x:68,y:-43},{id:"spark",parent:"float",x:-69,y:-42},{id:"halo",parent:"float"}];
const shapes=[
{id:"shadow",x:150,y:177,ellipse:{w:105,h:15},fill:"#CBDDD3"},
{id:"orbit",parent:"halo",d:"M -85 15 C -83 51 55 75 90 18 C 102 -4 72 -25 55 -26",stroke:{color:"#93B3A5",width:3},opacity:0.5},
{id:"body",parent:"float",d:"M -63 -11 C -64 -48 -33 -65 7 -60 C 47 -60 73 -35 68 3 C 65 38 36 58 -5 55 C -44 56 -65 30 -63 -11 Z",fill:"#9CBFAE"},
{id:"shine",parent:"float",d:"M -48 -23 C -44 -43 -17 -53 6 -48 C -10 -44 -33 -34 -37 -20 C -42 -14 -49 -15 -48 -23 Z",fill:"#CFE0CF"},
{id:"eyeL",parent:"eyes",x:-21,y:-5,ellipse:{w:12,h:21},fill:"#29483E"},
{id:"eyeR",parent:"eyes",x:22,y:-5,ellipse:{w:12,h:21},fill:"#29483E"},
{id:"sat",parent:"satellite",ellipse:{w:22,h:22},fill:"#D9BE88"},
{id:"satShine",parent:"satellite",x:-3,y:-4,ellipse:{w:6,h:6},fill:"#F9E9C9"},
{id:"star",parent:"spark",d:"M 0 -14 C 2 -4 4 -2 14 0 C 4 2 2 4 0 14 C -2 4 -4 2 -14 0 C -4 -2 -2 -4 0 -14 Z",fill:"#D9BE88",opacity:0}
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
 [[0,64,98,-20,0.7,0.7,0,0],[0.42,116,65,0,1.03,1.03,65,1],[0.8,225,60,360,0.86,0.86,140,1],[1.25,150,88,360,1.06,0.94,210,1],[1.8,150,99,360,1,1,360,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,108,-5,1.03,0.95,-12,0],[1.1,150,93,5,1,1,12,0.35],[2,150,99,0,1,1,0,0]],
 [[0,150,99,0,1,1,0,0],[0.5,150,83,4,1.04,1.04,30,0.85],[1,150,96,-4,1,1,-15,0.4],[1.6,150,99,0,1,1,0,0]]
];
const animations=states.map((name,i)=>{
 const frames=poses[i];const tracks=["x","y","rotation","scaleX","scaleY"].map((prop,j)=>track("float",prop,frames.map(f=>[f[0],f[j+1]])));
 tracks.push(track("satellite","rotation",frames.map(f=>[f[0],f[6]])),track("star","opacity",frames.map(f=>[f[0],f[7]])));
 return {name,duration:frames.at(-1)[0],loop:i===0?"loop":"oneShot",fps:60,tracks};
});
animations.push({name:"blink",duration:4,loop:"loop",tracks:["eyeL","eyeR"].map(id=>track(id,"scaleY",[[0,1],[1.7,1],[1.78,0.12],[1.9,1],[3.6,1],[3.68,0.15],[3.8,1],[4,1]]))});
for(const axis of ["x","y"]){for(const v of [-1,0,1])animations.push({name:"look"+axis+v,duration:1,loop:"loop",tracks:[track("eyes",axis,[[0,v*6],[1,v*6]])]});}
const layers=[{name:"Reaction",entry:"idle",states:states.map(name=>({name,animation:name})),transitions:states.flatMap(from=>states.flatMap((to,i)=>from!==to?[{from,to,duration:160,ease:"easeInOut",conditions:[{input:"reaction",op:"eq",value:i}]}]:[]))},{name:"Blink",entry:"blink",states:[{name:"blink",animation:"blink"}],transitions:[]},...["x","y"].map(axis=>({name:"Gaze"+axis,entry:"look",states:[{name:"look",blend:{input:"look"+axis.toUpperCase(),animations:[-1,0,1].map(v=>({animation:"look"+axis+v,value:v}))}}],transitions:[]}))];
const model={name:"SSAM Pebble",artboard:{name:"SSAM",width:300,height:200},nodes,shapes,animations,stateMachines:[{name:"SSAM Reaction",inputs:[{name:"reaction",type:"number",value:0},{name:"lookX",type:"number",value:0},{name:"lookY",type:"number",value:0}],layers}]};
const out=compileModel(model);writeFileSync(process.argv[3],out);writeFileSync(process.argv[3]+".model.json",JSON.stringify(model,null,2));console.log("SSAM_RIVE_COMPILED",out.length,"bytes",states.length,"reaction states",layers.length,"layers");
