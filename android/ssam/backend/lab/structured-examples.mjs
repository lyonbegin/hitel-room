const q=(q,scene,mode,answers,hints,options)=>({q,scene,mode,answers,hints,...(options?{options}:{})});
const final=(q,mode,answers,hints)=>({q,mode,answers,hints});
const lesson=(subject,goal,source,steps,end)=>({v:1,subject,goal,source,review:"",steps,final:{...end,scene:subject.startsWith("영어")?{type:"tiles",items:steps[0].scene.items}:steps[0].scene}});
const diag=angle=>({type:"diagonals",ac:8,bd:6,angle});
const map={type:"mapping",pairs:[[-2,16],[-1,4],[0,1],[1,.25]]};
export const EXAMPLES=[
  {name:"수학 · 사각형의 넓이",profile:"geometry",
   source:"사각형 ABCD에서 AC=8, BD=6이고 두 대각선이 이루는 각이 120°일 때, 사각형 ABCD의 넓이를 구하세요.",
   lesson:lesson("수학 · 기하","대각선과 높이의 관계로 넓이 구하기",
    "사각형 ABCD에서 AC=8, BD=6이고 두 대각선이 이루는 각이 120°일 때, 사각형 ABCD의 넓이를 구하세요.",[
     q("각을 90°로 맞춰 보세요. 두 대각선은 어떤 각으로 만나나요?",diag(120),"text",["직각","90도","90°"],["손잡이를 90°에 놓고 교차하는 모양을 보세요."]),
     q("각을 90°로 놓으세요. AC를 밑변으로 두면 B와 D에서 AC까지의 높이를 합친 길이는 어느 선분인가요?",diag(90),"text",["BD","선분 BD","BD의 길이"],["B와 D가 AC의 서로 어느 쪽에 있는지 보세요."]),
     q("각이 90°일 때 두 삼각형의 넓이를 합하면 얼마인가요?",diag(90),"number",["24"],["AC를 공통 밑변으로 놓고 두 삼각형을 떠올려 보세요.","각 삼각형의 넓이는 밑변과 높이로 구할 수 있어요."]),
     q("각을 120°로 바꾸고 높이를 표시해 보세요. 두 높이의 합은 얼마인가요?",diag(120),"text",["3√3","3루트3","3sqrt3","3*sqrt(3)"],["BD와 AC가 이루는 예각을 찾아보세요.","높이 두 개를 합친 길이는 BD를 AC에 수직인 방향으로 본 길이예요."])
    ],final("원래 각이 120°일 때 사각형의 넓이를 구해 보세요.","text",["12√3","12루트3","12sqrt3","12*sqrt(3)"],["직각일 때와 달리 실제 높이는 BD 전체와 같지 않아요.","BD를 AC에 수직인 방향으로 본 길이를 생각해 보세요."]))},
  {name:"수학 · 지수의 입력과 출력",profile:"functions",
   source:"함수 y=(1/4)ˣ에서 y=16이 되는 x를 구하세요.",
   lesson:lesson("수학 · 함수","입력과 출력의 대응에서 지수의 의미 찾기",
    "함수 y=(1/4)ˣ에서 y=16이 되는 x를 구하세요.",[
     q("입력을 0으로 바꿔 보세요. 출력은 얼마인가요?",map,"number",["1"],["0을 눌렀을 때 오른쪽에 무엇이 보이나요?"]),
     q("입력을 한 칸 줄일 때 출력은 몇 배가 되나요?",map,"number",["4"],["0과 -1에서의 출력을 비교해 보세요."]),
     q("출력이 16인 입력을 조작 장치에서 찾아보세요.",map,"number",["-2"],["출력 1에서 입력을 두 칸 줄여 보세요."])
    ],final("원래 문제에서 x의 값은 얼마인가요?","number",["-2"],["찾은 입력을 원래 식에 넣어 확인해 보세요."]))},
  {name:"수학 · 간단한 방정식",profile:"algebra",
   source:"3x+2=11을 풀어 x의 값을 구하세요.",
   lesson:lesson("수학 · 대수","같은 양을 양쪽에서 빼고 나누기",
    "3x+2=11을 풀어 x의 값을 구하세요.",[
     q("양쪽에서 2씩 빼 보세요. 오른쪽에 얼마가 남나요?",{type:"balance",coefficient:3,offset:2,right:11},"number",["9"],["양쪽에서 빼는 수를 2로 움직여 보세요."]),
     q("9를 같은 크기의 세 묶음으로 나누면 한 묶음은 얼마인가요?",{type:"bars",parts:[3,9]},"number",["3"],["전체를 세 부분으로 똑같이 나눠 보세요."])
    ],final("원래 식에서 x는 얼마인가요?","number",["3"],["찾은 값을 3x+2에 넣어 보세요."]))},
  {name:"영어 · 문장 순서",profile:"english",
   source:"다음 낱말을 바르게 배열해 문장을 만드세요. she / reads / books",
   lesson:lesson("영어 · 문장","누가 무엇을 하는지 문장 순서로 표현하기",
    "다음 낱말을 바르게 배열해 문장을 만드세요. she / reads / books",[
     q("조각을 골라 책을 읽는 사람이 누구인지 말해 보세요.",{type:"evidence",items:["she","reads","books"]},"text",["she","그녀","그녀는"],["사람을 가리키는 낱말을 찾아보세요."]),
     q("행동을 나타내는 낱말을 골라 보세요.",{type:"evidence",items:["she","reads","books"]},"text",["reads","읽는다","read"],["무엇을 하는지 나타내는 말을 찾아보세요."])
    ],final("낱말을 바른 순서로 써 보세요.","text",["She reads books","she reads books."],["누가, 무엇을 하는지, 무엇을 순서로 연결해 보세요."])),
   },
  {name:"과학 · 변인 관찰",profile:"science",
   source:"가상 실험에서 같은 조건으로 물의 양만 1, 2, 3만큼 바꿨더니 흡수한 물의 양은 각각 1, 2, 3이었다. 바꾼 변인은 무엇인가요?",
   lesson:lesson("과학 · 실험","바꾼 조건과 관찰한 결과 구별하기",
    "가상 실험에서 같은 조건으로 물의 양만 1, 2, 3만큼 바꿨더니 흡수한 물의 양은 각각 1, 2, 3이었다. 바꾼 변인은 무엇인가요?",[
     q("왼쪽 값을 바꿔 보세요. 실험자가 바꾼 것은 무엇인가요?",{type:"experiment",pairs:[[1,1],[2,2],[3,3]],labels:["넣은 물의 양","흡수한 물의 양"]},"text",["물의 양","넣은 물의 양"],["왼쪽 칸의 이름을 살펴보세요."]),
     q("오른쪽에서 관찰한 값은 무엇인가요?",{type:"experiment",pairs:[[1,1],[2,2],[3,3]],labels:["넣은 물의 양","흡수한 물의 양"]},"text",["흡수한 물의 양","흡수량"],["오른쪽 칸은 결과를 나타내요."])
    ],final("원래 문제에서 바꾼 변인을 써 보세요.","text",["물의 양","넣은 물의 양"],["실험자가 직접 바꾼 조건을 떠올려 보세요."]))}
];
// Actual output from the recorded geometry benchmark, available for offline inspection.
EXAMPLES.push({
  "name": "실제 튜닝 결과 · 사각형의 넓이",
  "profile": "geometry",
  "source": "사각형 ABCD에서 AC=8, BD=6이고 두 대각선이 이루는 각이 120°일 때, 사각형 ABCD의 넓이를 구하세요.",
  "lesson": {
    "v": 1,
    "subject": "수학 · 도형",
    "goal": "대각선의 길이와 끼인각으로 두 삼각형의 높이 합을 구하고 사각형의 넓이를 계산한다.",
    "source": "사각형 ABCD에서 AC=8, BD=6이고 두 대각선이 이루는 각이 120°일 때, 사각형 ABCD의 넓이를 구하세요.",
    "review": "",
    "steps": [
      {
        "q": "AC를 그대로 두고 BD를 돌려 두 대각선이 직각이 되게 해 보세요. 이때 AC를 밑변으로 본 B와 D의 두 높이의 합은 얼마인가요?",
        "scene": {
          "type": "diagonals",
          "ac": 8,
          "bd": 6,
          "angle": 90,
          "heights": true
        },
        "mode": "number",
        "answers": [
          "6"
        ],
        "hints": [
          "직각일 때 BD가 AC에 수직인 방향으로 얼마나 뻗어 있나요?",
          "BD의 길이를 살펴보세요."
        ]
      },
      {
        "q": "BD의 길이는 그대로 두고 대각선 사이의 각을 120°로 맞춰 보세요. AC를 밑변으로 본 B와 D의 두 높이의 합은 얼마인가요?",
        "scene": {
          "type": "diagonals",
          "ac": 8,
          "bd": 6,
          "angle": 120,
          "heights": true
        },
        "mode": "text",
        "answers": [
          "3√3"
        ],
        "hints": [
          "BD가 AC에 수직인 방향으로 뻗은 길이를 살펴보세요.",
          "두 높이의 합은 BD의 수직 방향 성분과 같아요."
        ]
      },
      {
        "q": "두 높이의 합을 알 때, 두 삼각형 넓이를 합치는 방법을 식으로 나타내면 무엇인가요?",
        "scene": {
          "type": "diagonals",
          "ac": 8,
          "bd": 6,
          "angle": 120,
          "heights": true
        },
        "mode": "text",
        "answers": [
          "8×두 높이의 합÷2",
          "8 곱하기 두 높이의 합을 2로 나눈 값"
        ],
        "hints": [
          "두 삼각형의 밑변은 모두 AC예요.",
          "각 삼각형의 넓이를 더해 보세요."
        ]
      }
    ],
    "final": {
      "q": "원래 문제의 조건을 사용해 사각형 ABCD의 넓이를 구하세요.",
      "scene": {
        "type": "diagonals",
        "ac": 8,
        "bd": 6,
        "angle": 120,
        "heights": true
      },
      "mode": "text",
      "answers": [
        "12√3"
      ],
      "hints": [
        "두 높이의 합은 3√3이에요. AC를 밑변으로 본 두 삼각형의 넓이를 더해 보세요."
      ]
    }
  }
});
