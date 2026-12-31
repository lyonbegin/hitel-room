import test from "node:test";
import assert from "node:assert/strict";
import {renderScene} from "../structured-render.mjs";

class Element {
  constructor(tag){this.tag=tag;this.children=[];this.attrs={};this.listeners={};this.textContent="";
    this.classList={add:()=>{},remove:()=>{}};}
  append(...nodes){this.children.push(...nodes);}
  replaceChildren(...nodes){this.children=[...nodes];}
  setAttribute(k,v){this.attrs[k]=String(v);}
  addEventListener(k,fn){this.listeners[k]=fn;}
  click(){if(!this.disabled){this.onclick?.({currentTarget:this});this.listeners.click?.({currentTarget:this});}}
  all(tag){return [ ...(this.tag===tag?[this]:[]), ...this.children.filter(x=>x instanceof Element).flatMap(x=>x.all(tag)) ];}
  querySelectorAll(tag){return this.all(tag);}
  cloneNode(deep){const n=new Element(this.tag);n.attrs={...this.attrs};n.textContent=this.textContent;
    if(deep)n.children=this.children.map(x=>x instanceof Element?x.cloneNode(true):x);return n;}
}
globalThis.document={createElement:t=>new Element(t),createElementNS:(_,t)=>new Element(t)};

test("every renderer creates a usable scene without interpreting HTML",()=>{
  const scenes=[
    {type:"tiles",items:["<script>","나"]},{type:"evidence",items:["가","나"]},
    {type:"bars",parts:[2,4]},{type:"diagonals",ac:8,bd:6,angle:120},
    {type:"mapping",pairs:[[-1,4],[0,1]]},{type:"experiment",pairs:[[1,2],[2,4]],labels:["입력","관찰"]},
    {type:"numberline",min:-3,max:5,value:0},{type:"balance",coefficient:3,offset:2,right:11},
    {type:"shape",points:[[0,0,"A"],[100,0,"B"]],edges:[[0,1]]},
    {type:"table",rows:[["항목","값"],["가","2"]]}
  ];
  for(const s of scenes){
    const host=new Element("div");renderScene(host,s);
    assert.ok(host.children.length,s.type);
    for(const input of host.all("input")){input.value="2";input.oninput?.();}
    for(const b of host.all("button"))b.click();
  }
});
test("evidence selection and rearrangement send the chosen response",()=>{
  const host=new Element("div");let answer="";
  renderScene(host,{type:"evidence",items:["she","reads"]},x=>answer=x);
  host.all("button").find(b=>b.textContent==="reads").click();
  host.all("button").find(b=>b.textContent==="선택한 구절을 답에 넣기").click();
  assert.equal(answer,"reads");
  renderScene(host,{type:"tiles",items:["she","reads","books"]},x=>answer=x);
  host.all("button").find(b=>b.textContent==="배열을 답에 넣기").click();
  assert.deepEqual(answer.split(" ").sort(),["books","reads","she"]);
  assert.notEqual(answer,"she reads books");
});
