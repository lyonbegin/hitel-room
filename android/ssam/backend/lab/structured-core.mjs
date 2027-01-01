// Declarative lessons only. No model-generated HTML, code or expressions are executed.
export const PROFILES = {
  auto: "과목과 분야를 판별하고 가장 알맞은 표현을 고르세요.",
  algebra: "수와 식·방정식. 항을 직접 옮기거나 같은 양을 양쪽에 적용하게 하세요. 기호 설명보다 작은 수와 실제 조작으로 시작하세요.",
  geometry: "도형·측정. 점과 선을 직접 움직이거나 각을 바꿔 무엇이 유지되는지 살피게 하세요. 고정한 길이를 보존하고 바꿔 보는 가정과 원래 조건을 구분하세요. 필요하면 높이와 나눈 삼각형을 보여 주세요. 대각선의 교점 비율은 원문에 없으면 가정하지 마세요. 높이의 수치를 물을 때는 AC를 밑변으로 한 B와 D의 두 높이의 합처럼 기준을 명시하세요.",
  functions: "함수·수열. 먼저 입력과 출력의 대응을 직접 바꾸고 관찰하게 하세요. 관계를 찾은 뒤 필요할 때만 그래프나 표로 일반화하세요.",
  statistics: "확률·통계. 실제 자료를 분류하거나 반복 실험의 결과를 비교하게 하세요. 빈도와 확률을 구별하고 작은 표본의 한계를 드러내세요.",
  korean: "국어·독해. 지문의 정확한 구절을 근거로 선택하고 표현과 문맥을 비교하게 하세요. 해석을 먼저 알려주지 마세요.",
  english: "영어. 짧은 문장의 순서·뜻·문맥을 조작하고 근거를 찾게 하세요. 번역과 문법 용어를 처음부터 제시하지 마세요.",
  science: "과학. 관찰과 추론을 구분하고 변인을 하나씩 바꾸어 결과를 비교하게 하세요. 모형과 실제 현상을 구별하세요.",
  history: "사회·역사. 자료의 시점과 관점을 확인하고 사건의 순서와 근거를 연결하게 하세요. 자료에 없는 사실은 만들지 마세요."
};

export const FORMAT = `JSON 객체 하나만 출력하세요. HTML, 코드, 마크다운, LaTeX는 쓰지 마세요. 수식은 x², √3, ×처럼 읽을 수 있는 글자로 쓰세요.
형식 {"v":1,"subject":"분야","goal":"학습 목표","source":"원문 조건을 충실히 옮긴 글","review":"","steps":[{"q":"질문 하나","scene":{"type":"tiles","items":["조각 1","조각 2"]},"mode":"text","answers":["허용 답"],"hints":["첫 힌트","더 쉬운 힌트"]}],"final":{"q":"원래 문제의 답을 직접 구해 보세요.","scene":{"type":"tiles","items":["원문 조각 1","원문 조각 2"]},"mode":"text","answers":["최종 답"],"hints":["힌트"]}}
steps는 필요한 만큼만 2~7개입니다. 각 단계는 바로 앞의 발견을 다음 단계에서 쓰고, 원문까지 돌아가게 하세요. 쉬운 예를 너무 잘게 쪼개 모호하게 만들지 마세요. 각 q는 한 가지만 묻고 정답이나 공식을 미리 말하지 마세요. 한 질문에 계산과 이유를 함께 요구하지 마세요. 처음에는 학생이 조작으로 관찰할 수 있는 쉬운 질문을 하세요. 힌트는 짧은 보조 질문으로 쓰고 답·공식·풀이를 공개하지 마세요. 중간 단계에서는 원래 문제의 최종 답을 묻지 마세요. 최종 답은 final에서 한 번만 묻고, 각 answers의 모든 표현이 실제로 서로 동치인지 확인하세요. 원문 조건에 대입하여 정답을 검산하세요.
모든 설명·질문·힌트는 한국어로 쓰세요. 영어 등 외국어 원문과 학습 대상 낱말만 원래 언어로 유지하세요. 원문에 없는 수치나 사실을 만들지 마세요. 쉬운 가상 예를 쓰면 가상 예임을 질문에 분명히 표시하세요.
각 단계에 질문의 이해에 필요한 조작 장치를 반드시 넣으세요. 장식 그림과 그래프만 넣는 방식은 피하세요. 학생이 직접 움직이거나 선택하면 표현이 즉시 달라져야 합니다. 그래프는 관계를 확인하거나 일반화할 때 선택적으로 보세요.
scene 유형과 필드만 사용하세요.
tiles: {"type":"tiles","items":["..."]} 순서 이동. 배열 문제는 올바른 순서로 보내면 화면에서 섞습니다
bars: {"type":"bars","parts":[1,2]} 같은 크기 전체를 나눈 양, 각 수는 양의 정수
diagonals: {"type":"diagonals","ac":8,"bd":6,"angle":120} 두 대각선과 끼인각 조작, 높이가 필요하면 heights:true 추가
mapping: {"type":"mapping","pairs":[[0,4],[1,1],[2,0.25]]} 대응을 선택하여 관찰, 선택적 그래프. 역함수의 대응은 각 좌표의 순서를 뒤집어 넣으세요.
numberline: {"type":"numberline","min":-3,"max":5,"value":0} 수직선 이동. 두 좌표의 거리는 from과 to를 추가해 기준점과 목표점을 표시하세요.
balance: {"type":"balance","coefficient":3,"offset":2,"right":11} ax+b=c의 양쪽에 같은 수를 빼거나 같은 수로 나누기
shape: {"type":"shape","points":[[10,10,"A"],[90,10,"B"],[50,90,"C"]],"edges":[[0,1],[1,2],[2,0]]} 0~100 좌표의 도형에서 점 선택
evidence: {"type":"evidence","items":["원문에서 그대로 인용한 구절","다른 구절"]} 근거 선택
experiment: {"type":"experiment","pairs":[[1,2],[2,4],[3,6]],"labels":["바꾼 값","관찰값"]} 변인별 관찰. 자료가 없으면 쉬운 가상 모형임을 질문에 명시
table: {"type":"table","rows":[["항목","값"],["가","2"]]} 칸 선택
mode는 text, number, choice 중 하나입니다. number는 정수·소수·분수만 허용합니다. 근호나 식이 답이면 text를 쓰세요. choice의 answers에는 options에 있는 정답 문구를 그대로 하나만 넣으세요. answers는 채점 가능한 짧은 동의 표현 배열입니다. source에는 원래 조건을 빠뜨리지 마세요. 판독이 불확실하면 review에 불확실한 조건을 적고 steps는 비워 두세요. 최종 답은 final.answers에만 넣으세요. 각 질문과 힌트에 정답을 미리 쓰지 마세요. 마지막 scene은 원래 문제의 조건으로 되돌리세요.`;

export const BASE = "해당 과목에 자신 없는 학생도 직접 조작하면서 원리를 발견하게 수업을 설계하세요. 한 질문에서 한 가지를 발견하고 다음 질문에 활용하게 하세요. 개념 이름이나 공식을 먼저 설명하지 마세요.";
export function promptFor(profile, variant, custom = "", profileRule = undefined) {
  if (!(profile in PROFILES)) throw Error("알 수 없는 분야입니다.");
  return [custom.trim() || BASE, variant === "B" ? (profileRule?.trim() || PROFILES[profile]) : "", FORMAT].filter(Boolean).join("\n\n");
}

export function parseJSON(raw) {
  const s = raw.trim().replace(/^\x60{3}(?:json)?\s*/i, "").replace(/\s*\x60{3}$/, "");
  try { return JSON.parse(s); } catch { throw Error("수업 JSON을 읽지 못했습니다. 원문을 확인하고 다시 생성해 주세요."); }
}
const str = (x, max = 500) => typeof x === "string" && x.trim().length > 0 && x.length <= max;
const num = (x, min = -10000, max = 10000) => Number.isFinite(x) && x >= min && x <= max;
const strings = (a, max = 12) => Array.isArray(a) && a.length > 0 && a.length <= max && a.every(x => str(x, 400));
const pairs = a => Array.isArray(a) && a.length >= 2 && a.length <= 20 && a.every(p => Array.isArray(p) && p.length === 2 && p.every(x => num(x)));
function validScene(s) {
  if (!s || typeof s !== "object") return false;
  switch (s.type) {
    case "tiles": case "evidence": return strings(s.items, 12) && s.items.length >= 2;
    case "bars": return Array.isArray(s.parts) && s.parts.length >= 1 && s.parts.length <= 6 && s.parts.every(n => Number.isInteger(n) && num(n, 1, 24));
    case "diagonals": return num(s.ac, 0.1, 1000) && num(s.bd, 0.1, 1000) && num(s.angle, 1, 179);
    case "mapping": return pairs(s.pairs);
    case "numberline": return num(s.min) && num(s.max) && s.max > s.min && s.max - s.min <= 100 && num(s.value, s.min, s.max) &&
      (s.from === undefined || num(s.from,s.min,s.max)) && (s.to === undefined || num(s.to,s.min,s.max));
    case "balance": return num(s.coefficient, 1, 24) && Number.isInteger(s.coefficient) &&
      num(s.offset, -100, 100) && num(s.right, -100, 100);
    case "shape": return Array.isArray(s.points) && s.points.length >= 2 && s.points.length <= 12 &&
      s.points.every(p => Array.isArray(p) && p.length === 3 && num(p[0],0,100) && num(p[1],0,100) && str(p[2],12)) &&
      Array.isArray(s.edges) && s.edges.length >= 1 && s.edges.length <= 24 &&
      s.edges.every(e => Array.isArray(e) && e.length === 2 && e.every(i => Number.isInteger(i) && i >= 0 && i < s.points.length));
    case "experiment": return pairs(s.pairs) && strings(s.labels, 2) && s.labels.length === 2;
    case "table": return Array.isArray(s.rows) && s.rows.length >= 2 && s.rows.length <= 12 && s.rows.every(r => strings(r, 8) && r.length === s.rows[0].length);
    default: return false;
  }
}
function validQuestion(s) {
  return s && str(s.q, 700) && ["text", "number", "choice"].includes(s.mode) &&
    strings(s.answers, 12) && strings(s.hints, 4) &&
    (s.mode !== "number" || s.answers.every(a => Number.isFinite(numeric(a)))) &&
    (s.mode !== "choice" || (strings(s.options, 8) && s.options.length >= 2 && s.answers.some(a => s.options.includes(a))));
}
// Convert a mislabelled fraction diagram into a distance on a number line
// only when the question and its numeric answer independently agree.
export function repairScenes(lesson) {
  if (!lesson || !Array.isArray(lesson.steps)) return lesson;
  for (const q of [...lesson.steps, lesson.final]) {
    if (q?.scene?.type==="mapping" && Array.isArray(q.scene.labels) &&
        q.scene.labels.join(" ").includes("g(x)") && /역함수/.test(q.q||"") &&
        Array.isArray(q.scene.pairs) && Array.isArray(q.answers)) {
      const input=(String(q.q).match(/(?:x좌표|입력)(?:는|가|를|을)?\s*([+-]?\d+(?:\.\d+)?)/)||[])[1];
      if (input!==undefined && q.scene.pairs.every(p=>Array.isArray(p)&&p.length===2&&p.every(Number.isFinite))) {
        const swapped=q.scene.pairs.map(([x,y])=>[y,x]);
        if (swapped.some(([x,y])=>x===Number(input)&&q.answers.some(a=>numeric(a)===y)) &&
            !q.scene.pairs.some(([x,y])=>x===Number(input)&&q.answers.some(a=>numeric(a)===y))) {
          q.scene={...q.scene,pairs:swapped};
        }
      }
    }
    if (!q || q.scene?.type !== "bars" || !Array.isArray(q.scene.parts) || !q.scene.parts.some(n=>n>24) ||
        q.mode !== "number" || typeof q.q !== "string" || !/좌표|거리|길이|차이/.test(q.q)) continue;
    const nums=(q.q.match(/[+-]?\d+(?:\.\d+)?/g)||[]).map(Number);
    if (nums.length!==2 || !Array.isArray(q.answers) || !q.answers.length) continue;
    const [a,b]=nums, distance=Math.abs(b-a);
    if (!distance || distance>100 || !q.answers.every(v=>Math.abs(numeric(v)-distance)<1e-8)) continue;
    q.scene={type:"numberline",min:Math.min(a,b),max:Math.max(a,b),value:a,from:a,to:b};
  }
  return lesson;
}
export function validateLesson(x) {
  if (!x || x.v !== 1 || !str(x.subject, 80) || !str(x.goal, 300) || !str(x.source, 4000)) throw Error("수업 기본 정보가 올바르지 않습니다.");
  if (typeof x.review === "string" && x.review.trim()) return {review: x.review.slice(0, 500)};
  if (!Array.isArray(x.steps) || x.steps.length < 2 || x.steps.length > 7)
    throw Error("중간 질문은 2~7개여야 합니다.");
  for (const [i,q] of [...x.steps,x.final].entries()) {
    const where=i===x.steps.length?"마지막 질문":(i+1)+"번째 질문";
    if (!validQuestion(q)) throw Error(where+"의 답 또는 힌트 형식이 맞지 않습니다.");
    if (!validScene(q.scene)) throw Error(where+"의 조작 장치("+String(q.scene?.type||"없음")+") 형식이 맞지 않습니다.");
  }
  for(const s of x.steps){
    if(s.scene.type==="diagonals" && /수선의 길이|높이는 얼마|높이는 몇|높이가 얼마|높이가 몇/.test(s.q) &&
       !/합|전체 높이/.test(s.q) && s.answers.some(a=>Number.isFinite(mathValue(a)))){
      throw Error("대각선 높이의 기준이 불분명합니다. 두 높이의 합을 묻는 식으로 다시 생성해 주세요.");
    }
    if(s.scene.type==="diagonals" && /높이.*합|높이들을 합/.test(s.q) && /AC/.test(s.q)){
      const expected=s.scene.bd*Math.sin(s.scene.angle*Math.PI/180);
      const values=s.answers.map(mathValue).filter(Number.isFinite);
      if(values.some(v=>Math.abs(v-expected)>1e-5))throw Error("대각선 높이의 답이 도형 조건과 맞지 않습니다.");
    }
  }
  const d=x.final.scene;
  if(d.type==="diagonals" && /사각형/.test(x.source) && /넓이|면적/.test(x.final.q)){
    const ac=x.source.match(/AC\s*=\s*(\d+(?:\.\d+)?)/i), bd=x.source.match(/BD\s*=\s*(\d+(?:\.\d+)?)/i);
    if(ac&&bd&&(Math.abs(Number(ac[1])-d.ac)>1e-8||Math.abs(Number(bd[1])-d.bd)>1e-8))
      throw Error("원문 대각선 길이와 마지막 그림이 다릅니다.");
    const angles=[...x.source.matchAll(/(\d+(?:\.\d+)?)\s*°/g)];
    if(ac&&bd&&angles.length===1&&Math.abs(Number(angles[0][1])-d.angle)>1e-8)
      throw Error("원문 끼인각과 마지막 그림이 다릅니다.");
    if(ac&&bd){
      const expected=d.ac*d.bd*Math.sin(d.angle*Math.PI/180)/2, values=x.final.answers.map(mathValue).filter(Number.isFinite);
      if(values.some(v=>Math.abs(v-expected)>1e-4))throw Error("사각형 넓이의 답이 대각선 조건과 맞지 않습니다.");
    }
  }
  return x;
}
export function normalize(s) {
  return String(s).normalize("NFKC").toLowerCase().trim().replace(/\s+/g, "").replace(/[.!?。？]$/g, "");
}
export function numeric(s) {
  const t = normalize(s).replace(/−/g, "-").replace(/,/g, "").replace(/(?:°|도)$/, "");
  const f = t.match(/^([+-]?\d+(?:\.\d+)?)\/([+-]?\d+(?:\.\d+)?)$/);
  if (f && Number(f[2]) !== 0) return Number(f[1]) / Number(f[2]);
  return /^[+-]?(?:\d+(?:\.\d+)?|\.\d+)$/.test(t) ? Number(t) : NaN;
}
// A deliberately small arithmetic reader. It never evaluates model-supplied code.
export function mathValue(s) {
  let t=normalize(s).replace(/−/g,"-").replace(/(?:제곱단위|평방단위)$/,"")
    .replace(/sqrt\((\d+(?:\.\d+)?)\)/g,"√$1").replace(/루트/g,"√").replace(/×/g,"*");
  const plain=numeric(t);if(Number.isFinite(plain))return plain;
  const m=t.match(/^([+-]?(?:\d+(?:\.\d+)?)?)\*?√(\d+(?:\.\d+)?)(?:\/(\d+(?:\.\d+)?))?$/);
  if(!m || (m[3] && Number(m[3])===0))return NaN;
  const k=m[1]===""||m[1]==="+"?1:m[1]==="-"?-1:Number(m[1]);
  return k*Math.sqrt(Number(m[2]))/(m[3]?Number(m[3]):1);
}
export function matches(q, response) {
  if (!String(response).trim()) return false;
  if (q.mode === "number") {
    const v = numeric(response);
    return Number.isFinite(v) && q.answers.some(a => Number.isFinite(numeric(a)) && Math.abs(numeric(a) - v) < 1e-8);
  }
  if(q.mode==="text"){
    const v=mathValue(response);
    if(Number.isFinite(v)&&q.answers.some(a=>Number.isFinite(mathValue(a))&&Math.abs(mathValue(a)-v)<1e-8))return true;
  }
  return q.answers.some(a => normalize(a) === normalize(response));
}
export function assessStructure(x) {
  if (x.review) return ["판독 확인 필요"];
  const same=x.steps.filter(s=>s.answers.some(a=>x.final.answers.some(b=>normalize(a)===normalize(b)))).length;
  return [
    "질문 " + x.steps.length + "개",
    "조작 장치 " + x.steps.filter(s => validScene(s.scene)).length + "개",
    "힌트 " + x.steps.reduce((n, s) => n + s.hints.length, 0) + "개",
    "원문 복귀 단계 " + (x.final ? "있음" : "없음"),
    ...(same?["최종 답과 같은 중간 답 "+same+"개 · 검토 필요"]:[])
  ];
}
