import test from "node:test";
import assert from "node:assert/strict";
import {PROFILES, promptFor, parseJSON, validateLesson, matches, numeric, mathValue, assessStructure} from "../structured-core.mjs";
import {EXAMPLES} from "../structured-examples.mjs";

test("all subject profiles produce a fixed output contract and distinct guidance",()=>{
  for(const p of Object.keys(PROFILES)){
    const a=promptFor(p,"A"), b=promptFor(p,"B");
    assert.match(a,/JSON 객체/);assert.match(b,/각 단계에 질문의 이해/);
    assert.ok(b.includes(PROFILES[p]));
    if(p!=="auto")assert.notEqual(a,b);
  }
  assert.throws(()=>promptFor("missing","B"));
  assert.ok(promptFor("geometry","B","직접 수정").startsWith("직접 수정"));
});
test("all offline lessons have a scene at every step and a final scene",()=>{
  assert.ok(EXAMPLES.length>=5);
  for(const {lesson} of EXAMPLES){
    assert.equal(validateLesson(lesson),lesson);
    assert.ok(assessStructure(lesson).length>=4);
    for(const q of [...lesson.steps,lesson.final]){
      assert.ok(matches(q,q.answers[0]));
      assert.ok(!matches(q,""));
    }
  }
});
test("numeric and textual answer matching",()=>{
  assert.equal(numeric("−3/4"),-.75);
  assert.ok(Number.isNaN(numeric("1/0")));
  assert.ok(matches({mode:"number",answers:["0.5"]},"1/2"));
  assert.ok(matches({mode:"text",answers:["She reads books"]}," she reads books. "));
  assert.ok(!matches({mode:"number",answers:["2"]},"3"));
  assert.ok(matches({mode:"number",answers:["60°"]},"60도"));
});
test("choice aliases remain usable and symbolic answers require text mode",()=>{
  const x=structuredClone(EXAMPLES[0].lesson);
  x.steps[0]={...x.steps[0],mode:"choice",options:["직각","예각"],answers:["직각","90도"]};
  assert.doesNotThrow(()=>validateLesson(x));
  x.final.mode="number";x.final.answers=["12√3"];
  assert.throws(()=>validateLesson(x));
});
test("diagonal lessons reject ambiguous heights and incorrect area",()=>{
  const x=structuredClone(EXAMPLES[0].lesson);
  x.steps[0].q="길이 8인 대각선에 내린 수선의 길이는 얼마인가요?";
  x.steps[0].mode="text";x.steps[0].answers=["4√3"];
  assert.throws(()=>validateLesson(x),/높이의 기준/);
  const y=structuredClone(EXAMPLES[0].lesson);y.final.answers=["6√3"];
  assert.throws(()=>validateLesson(y),/넓이의 답/);
  assert.equal(mathValue("12루트3"),12*Math.sqrt(3));
  assert.ok(matches({mode:"text",answers:["12√3"]},"12루트3"));
});
test("invalid JSON, unknown widgets, invalid coordinates and missing final scenes are rejected",()=>{
  assert.throws(()=>parseJSON('{"x":"\\sqrt"}'));
  assert.deepEqual(parseJSON('\x60\x60\x60json\n{"v":1}\n\x60\x60\x60'),{v:1});
  const x=structuredClone(EXAMPLES[0].lesson);
  x.steps[0].scene={type:"script",html:"<script>alert(1)</script>"};
  assert.throws(()=>validateLesson(x));
  const y=structuredClone(EXAMPLES[0].lesson);delete y.final.scene;
  assert.throws(()=>validateLesson(y));
  const z=structuredClone(EXAMPLES[0].lesson);
  z.steps[0].scene={type:"shape",points:[[0,0,"A"],[101,1,"B"]],edges:[[0,1]]};
  assert.throws(()=>validateLesson(z));
});
test("unreadable source stops the lesson instead of inventing conditions",()=>{
  const x=validateLesson({v:1,subject:"기하",goal:"판독",source:"사진의 일부",review:"각도 확인 필요",steps:[]});
  assert.equal(x.review,"각도 확인 필요");
});
test("all supported scene types pass validation",()=>{
  const scenes=[
    {type:"tiles",items:["가","나"]},{type:"evidence",items:["가","나"]},
    {type:"bars",parts:[2,4]},{type:"diagonals",ac:8,bd:6,angle:120},
    {type:"mapping",pairs:[[0,1],[1,2]]},{type:"experiment",pairs:[[1,2],[2,4]],labels:["입력","관찰"]},
    {type:"numberline",min:-3,max:5,value:0},{type:"balance",coefficient:3,offset:2,right:11},
    {type:"shape",points:[[0,0,"A"],[100,0,"B"]],edges:[[0,1]]},
    {type:"table",rows:[["항목","값"],["가","2"]]}
  ];
  for(const scene of scenes){
    const x=structuredClone(EXAMPLES[0].lesson);x.steps[0].scene=scene;
    assert.doesNotThrow(()=>validateLesson(x),scene.type);
  }
});
