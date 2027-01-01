// Optional browser smoke test. Requires Playwright and a Chromium executable.
const {chromium}=require("playwright");
const http=require("node:http"),fs=require("node:fs"),path=require("node:path"),assert=require("node:assert/strict");
const root=path.resolve(__dirname,"..");
async function main(){
  const {EXAMPLES}=await import("../structured-examples.mjs");
  let calls=0;
  const server=http.createServer(async(req,res)=>{
    if(req.url==="/v1/ai/chat"&&req.method==="POST"){
      let body="";for await(const b of req)body+=b;
      const data=JSON.parse(body);calls++;
      assert.equal(data.usage,true);
      const judge=data.messages[0].content.includes("교육 평가자");
      const html=data.messages[0].content.includes("인터랙티브 교육 콘텐츠 개발자");
      const answer=html?"<!DOCTYPE html><html><body>기준</body></html>":judge?{ratings:["A · 공통 교수법","B · 분야별 교수법"].map(label=>({label,accuracy:4,beginner:4,dialogue:4,interaction:5,transfer:4,reason:"시험 평가"}))}:EXAMPLES[0].lesson;
      res.writeHead(200,{"content-type":"text/event-stream"});
      res.end("data: "+JSON.stringify({choices:[{delta:{content:html?answer:JSON.stringify(answer)}}]})+"\n\n"+
        "data: "+JSON.stringify({choices:[{delta:{},finish_reason:"stop"}],usage:{prompt_tokens:100,completion_tokens:200}})+"\n\n"+"data: [DONE]\n\n");return;
    }
    const name=path.basename(new URL(req.url,"http://localhost").pathname);
    const file=path.join(root,name);
    if(!/^[\w.-]+$/.test(name)||!fs.existsSync(file)){res.writeHead(404);res.end();return;}
    res.writeHead(200,{"content-type":name.endsWith(".mjs")?"text/javascript":name.endsWith(".css")?"text/css":"text/html"});
    fs.createReadStream(file).pipe(res);
  });
  await new Promise(r=>server.listen(0,"127.0.0.1",r));
  let browser;
  try{
    browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{}),args:["--no-sandbox"]});
    const page=await browser.newPage({viewport:{width:1200,height:900}}), errors=[];
    page.on("pageerror",e=>errors.push(e.message));
    await page.goto("http://127.0.0.1:"+server.address().port+"/structured.html");
    await page.getByRole("heading",{name:"지금 살펴볼 질문"}).waitFor();
    assert.match(await page.locator("#lessonLabel").innerText(),/미리 만든 예제/);
    assert.equal(calls,0);
    await page.selectOption("#example","1");
    await page.getByLabel("끼인각").waitFor({state:"hidden"});
    assert.match(await page.locator("#lesson").innerText(),/입력을 0으로/);
    await page.selectOption("#example","0");
    await page.getByRole("button",{name:"AI 없이 예제 체험"}).click();
    await page.getByRole("button",{name:"AC에 내린 높이 보기"}).click();
    await page.getByLabel("끼인각").press("Home");
    await page.getByRole("button",{name:"잘 모르겠어요"}).click();
    assert.match(await page.locator("#lesson").innerText(),/힌트/);
    await page.getByLabel("학생의 답").fill("직각");
    await page.getByRole("button",{name:"답 확인"}).click();
    await page.getByRole("button",{name:"다음 질문"}).click();
    assert.match(await page.locator("#lesson").innerText(),/높이를 합친 길이/);
    await page.selectOption("#example","3");
    await page.getByRole("button",{name:"AI 없이 예제 체험"}).click();
    await page.getByRole("button",{name:"she",exact:true}).click();
    await page.getByRole("button",{name:"선택한 구절을 답에 넣기"}).click();
    assert.equal(await page.getByLabel("학생의 답").inputValue(),"she");
    await page.selectOption("#example","0");
    await page.getByRole("button",{name:"A/B 둘 다 생성"}).click();
    await page.getByRole("button",{name:"B · 분야별 교수법"}).waitFor();
    assert.match(await page.locator("#metrics").innerText(),/입력 100/);
    await page.getByRole("button",{name:"교육 품질 평가하기"}).click();
    await page.getByText("시험 평가").first().waitFor();
    assert.equal(calls,3);
    await page.getByRole("button",{name:"기존 HTML과 동일 조건 측정"}).click();
    await page.getByText(/동일 조건 출력 토큰 차이/).waitFor();
    assert.equal(calls,5);
    const imported=structuredClone(EXAMPLES[1].lesson);
    imported.steps[0]={q:"역함수에서 x좌표는 3일 때 y좌표는 얼마인가요?",mode:"number",answers:["27"],
      hints:["좌표를 바꿔 보세요."],scene:{type:"mapping",pairs:[[1,0],[3,1],[27,3]],labels:["y=g(x)의 입력","y=g(x)의 출력"]}};
    imported.steps[1]={q:"B와 C의 y좌표가 각각 1과 27일 때, BC의 길이는 얼마인가요?",mode:"number",
      answers:["26"],hints:["차이를 살펴보세요."],scene:{type:"bars",parts:[1,26]}};
    await page.locator("#openImport").click();
    await page.locator("#importRaw").fill("B · 분야별 교수법\n"+JSON.stringify(imported));
    await page.locator("#importOpen").click();
    await page.getByText("학생 화면 · 가져온 응답").waitFor();
    assert.equal(calls,5);
    assert.deepEqual(errors,[]);
    await page.setViewportSize({width:390,height:844});
    assert.ok(await page.locator("body").evaluate(x=>x.scrollWidth<=window.innerWidth));
    assert.ok(await page.getByRole("button",{name:"현재 문제로 AI 수업 만들기"}).isVisible());
    console.log("UI smoke passed: offline interaction, answer, A/B SSE, judge, mobile layout");
  }finally{if(browser)await browser.close();server.close();}
}
main().catch(e=>{console.error(e);process.exitCode=1;});
