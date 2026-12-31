"""미리 짠 수업의 갈래를 폰의 Gemma와 같은 모델이 얼마나 잘 고르는지 잰다. 앱과 같은 지시문(guide.txt)을 쓴다. 수업과 학생 말은 모두 지은 것이다."""
import json,pathlib,re,sys,time
import litert_lm as L
root=pathlib.Path(__file__).resolve().parents[1]
rule=(root/"app/src/main/assets/guide.txt").read_text();roads=json.loads((root/"lab/roads.json").read_text())
model,out=sys.argv[1],pathlib.Path(sys.argv[2]);out.mkdir(exist_ok=True);pathlib.Path("/tmp/cache").mkdir(exist_ok=True)
engine=L.Engine(model,backend=L.Backend.CPU(),max_num_tokens=4096,cache_dir="/tmp/cache")
def ask(system,text,limit,temp,think=0):
    t=time.time()
    with engine.create_conversation(messages=[{"role":"system","content":system}],thinking_config=L.ThinkingConfig(think>0,think),sampler_config=L.SamplerConfig(top_k=40,top_p=.92,temperature=temp,seed=7),max_output_tokens=limit) as c:
        r=c.send_message({"role":"user","content":[{"type":"text","text":text}]})
    r=r if isinstance(r,dict) else r.to_json();v=r.get("content","")
    return (v if isinstance(v,str) else "".join(x.get("text","") for x in v if x.get("type")=="text")).strip(),time.time()-t
rows=[]
for think in (0,200):
    good=near=n=0;secs=[]
    for road in roads:
        for s in road["scenes"]:
            ways=s["ways"]+[{"kind":"모름","when":"모르겠다고 하거나 힌트를 달라고 한다"},{"kind":"되묻기나 딴말","when":"말이나 그림의 뜻을 되묻거나 수업과 상관없는 말을 한다"}]
            body="그림에 보이는 것: %s\n쌤의 질문: %s\n갈래:\n%s\n\n학생의 말: \"%%s\"\n번호:"%(s["see"],s["ask"],"\n".join("%d. [%s] %s"%(i+1,w["kind"],w["when"]) for i,w in enumerate(ways)))
            for said,want in s["said"]:
                a,t=ask(rule,body%said,8 if not think else 260,.1,think);m=re.search(r"\d+",a);got=int(m[0]) if m else 0
                ok=got==want;kind=lambda k:ways[k-1]["kind"] if 0<k<=len(ways) else "없음"
                n+=1;good+=ok;near+=kind(got)==kind(want);secs.append(t)
                rows.append("%s\t%s\t%s\t%s\t바람 %d %s\t고름 %d %s\t%.1fs\t%r"%("O" if ok else "X",think,s["ask"][:22],said,want,kind(want),got,kind(got),t,a[:40]));print(rows[-1],flush=True)
    rows.append("== 생각 %d: 번호 %d/%d, 종류 %d/%d, 가운데 %.1f초"%(think,good,n,near,n,sorted(secs)[n//2]));print(rows[-1],flush=True)
(out/"guide.tsv").write_text("\n".join(rows))
