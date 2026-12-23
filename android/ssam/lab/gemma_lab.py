"""앱과 같은 지시문으로 실제 Gemma 4 모델이 어떤 해설을 쓰는지 기록한다. 시험용 쪽은 모두 직접 지은 글이다."""
import json,sys,time,io,pathlib,re
from PIL import Image,ImageDraw,ImageFont
import litert_lm as L
root=pathlib.Path(__file__).resolve().parents[1]/"app/src/main/assets/remake"
T={p.stem:p.read_text() for p in root.glob("*.txt")}
cards=json.loads((root/"cards.json").read_text());levels=json.loads((root/"levels.json").read_text());foreign=json.loads((root/"foreign.json").read_text())
PAGES=[
("quad","solve",["3. 이차방정식 x² + 6x = 16을 만족하는 양수 x의 값을 구하시오."]),
("linear","solve",["5. 연필 한 자루의 값은 x원이다. 연필 3자루와 500원짜리 지우개","   한 개를 사고 2300원을 냈다. 연필 한 자루의 값을 구하시오."]),
("diff","solve",["12. 함수 f(x) = x³ - 3x + 1 의 x = 2 에서의 접선의 기울기는?","   ① 3   ② 6   ③ 9   ④ 12   ⑤ 15"]),
("photo","read",["광합성","식물은 잎의 엽록체에서 빛에너지를 이용해 양분을 만든다.","이때 뿌리에서 올라온 물과 공기 중의 이산화 탄소가 쓰인다.","만들어진 포도당은 녹말로 바뀌어 저장되고, 산소는 밖으로 나간다.","빛이 셀수록 광합성 양이 늘지만 어느 세기부터는 더 늘지 않는다."]),
("lease","read",["임대차 계약의 갱신","세입자는 계약이 끝나기 전에 계약을 이어 가겠다고 알릴 수 있다.","집주인은 정해진 까닭이 있을 때에만 이를 거절할 수 있다.","이런 규칙은 살 곳을 갑자기 잃는 일을 막기 위해 만들어졌다.","두 사람은 월세를 올릴 때에도 정해진 한도를 지켜야 한다."]),
("english","read",["Unit 3  A Trip to the Store","We ran out of milk, so we had to buy some.","My brother forgot his wallet at home.","Nobody wanted to go out again."]),
]
def picture(rows):
    f=ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",26)
    im=Image.new("RGB",(900,90+len(rows)*56),"white");d=ImageDraw.Draw(im)
    for i,r in enumerate(rows):d.text((40,40+i*56),r,font=f,fill="black")
    b=io.BytesIO();im.save(b,"JPEG",quality=90);return b.getvalue()
def card(head,body):
    best=None
    for scope,text in[(1,h) for h in head]+[(0,body)]:
        for c in cards:
            for k in c["keys"]:
                if k.replace(" ","") in text.replace(" ",""):
                    s=(scope,len(k))
                    if best is None or s>best[0]:best=(s,c)
        if best:break
    return best and best[1]
def line(t,k):
    m=re.search(r"(?m)^\W*"+k+r"\s*:\s*(.+)$",t);return m and m.group(1).strip() or ""
model,out=sys.argv[1],pathlib.Path(sys.argv[2]);out.mkdir(exist_ok=True)
t=time.time()
pathlib.Path("/tmp/cache").mkdir(exist_ok=True)
engine=L.Engine(model,backend=L.Backend.CPU(),vision_backend=L.Backend.CPU(),max_num_tokens=8192,cache_dir="/tmp/cache")
print("load",round(time.time()-t,1),flush=True)
def ask(system,text,image=None,think=0,limit=1800,temp=.6):
    t=time.time()
    with engine.create_conversation(messages=[{"role":"system","content":system}],thinking_config=L.ThinkingConfig(think>0,think),
            sampler_config=L.SamplerConfig(top_k=40,top_p=.92,temperature=temp,seed=7),max_output_tokens=limit) as c:
        content=([{"type":"image","blob":__import__("base64").b64encode(image).decode()}] if image else [])+[{"type":"text","text":text}]
        r=c.send_message({"role":"user","content":content})
    r=r if isinstance(r,dict) else r.to_json()
    v=r.get("content","")
    s=v if isinstance(v,str) else "".join(x.get("text","") for x in v if x.get("type")=="text")
    return s.strip(),round(time.time()-t,1)
want=sys.argv[3].split(",") if len(sys.argv)>3 else None
level=sys.argv[4] if len(sys.argv)>4 else "easy"
for name,kind,rows in PAGES:
    if want and name not in want:continue
    text="본문:\n"+"\n".join(f"[{i+1}] {r}" for i,r in enumerate(rows))
    tongue=kind=="read" and len(re.findall("[a-zA-Z]","".join(rows)))>40
    a,t1=ask(T[kind]+(foreign["read"] if tongue else ""),text,picture(rows),1500 if kind=="solve" else 0,3000 if kind=="solve" else 900,.3)
    c=card([line(a,"원리"),line(a,"주제")],"\n".join(rows))
    origin="'무엇 때문에 시작됐을까'에는 앱이 먼저 이 글을 보여 준다: 「"+c["origin"]+"」 너는 되풀이하지 말고, 그 고민이 지금 이 내용과 어떻게 이어지는지만 쓴다. 다른 연도나 사람 이름은 쓰지 않는다." if c else "연도, 세기, 역사 속 사람 이름, 나라 이름은 쓰지 않는다. '이런 일이 생길 때'처럼 누구나 겪을 고민으로 시작한다."
    back="앞의 원리로 원래 문제를 다시 보고, 답이 왜 그렇게 되는지" if kind=="solve" else "앞의 원리로 원래 내용을 다시 보면 무엇이 보이는지"
    base="'"+(line(a,"원리") or line(a,"주제"))+"'이 무엇인지, 왜 성립하는지. 눈에 그려지는 쉬운 예 하나와 함께 3~6문장"
    w,t2=ask(T["write"].replace("{{level}}",levels[level]).replace("{{origin}}",origin).replace("{{back}}",back).replace("{{base}}",base)+(foreign["write"] if tongue else ""),"정리된 내용:\n"+a+"\n\n원본:\n"+"\n".join(rows))
    if "스스로 해 보기" not in w:w+="\n## 스스로 해 보기 (따로)\n"+ask(T["tasks"],"정리된 내용:\n"+a[:1200]+"\n\n해설:\n"+w.split("## 아주 쉽게 풀어 보기")[-1].split("##")[0][:900],None,0,300)[0]
    s,t3=ask(T["show"],"정리된 내용:\n"+a+"\n\n쉽게 풀어 보기:\n"+w.split("## 아주 쉽게 풀어 보기")[-1].split("##")[0],None,0,120,.2)
    r=f"##### {name} card={c and c['name']} {t1}s {t2}s {t3}s\n--- 1\n{a}\n--- 2\n{w}\n--- 3\n{s}\n"
    (out/(name+".md")).write_text(r);print(r,flush=True)
