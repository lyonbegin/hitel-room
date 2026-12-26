"""두뇌. Agentopia 전체를 원본 그대로 돌리고, 몬 하나마다 두뇌 하나를 붙인다.

agentopia/ 폴더의 파일은 한 줄도 고치지 않았다. 우리 세상과 잇는 부분은 모두 이 파일에서,
실행할 때 원본의 함수를 감싸는 방식으로 붙인다. 붙인 곳은 LINKS에 전부 적어 둔다.
"""
import json
import os
import re
import sys
import threading
import time
import traceback
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
AG = ROOT / "agentopia"

from space.body import iga

LINKS = [
    ("openai 라이브러리", "인터넷 대신 이 컴퓨터의 Gemma 4를 부른다. 같은 물음에 저장된 답을 다시 쓰는 기능은 끄고 매번 새로 생각하게 했다."),
    ("시간표(Clock)", "단계가 바뀔 때마다 새로 투입된 몬에게 두뇌를 붙이고, 멈춤 단추를 살핀다. 날이 바뀌면 몸 엔진의 하루도 넘긴다."),
    ("장소(LocationStore)", "AI가 지어낸 장소 30곳 대신, 몬들이 실제로 만든 땅과 집이 장소 목록이 된다."),
    ("계획, 혼자 하는 활동의 물음", "내 재료, 땅, 건물, 장터의 사실과 몸으로 할 수 있는 행동을 덧붙여 보여 준다."),
    ("혼자 하는 활동", "Gemma가 적은 행동을 몸 엔진이 실제로 해 보고, 결과를 다시 Gemma에게 보여 준다. 판정하는 AI도 그 결과를 사실로 받는다."),
    ("함께하는 활동과 만남", "약속한 장소까지 몸이 실제로 걸어간다."),
    ("순서", "세 가지를 바꿨다. 새로 온 몬은 한 주의 계획을 기다리지 않고 바로 첫 행동을 한다. 마을에 몬이 하나뿐이면 연락 단계를 건너뛴다. 일자리 목록은 맨 처음이 아니라 쓰이는 때인 한 해 끝에 만든다."),
    ("저축", "거래와 이용료가 원본의 저축(deposit)에서 바로 오간다."),
    ("일자리 목록", "중간에 들어온 몬의 첫 자리를 일자리 목록에 더한다."),
    ("기록", "문자, 약속, 활동, 일기, 점수가 저장될 때 화면에도 같은 내용을 보낸다."),
]
SETTINGS = [
    ("혼자 일해서 버는 돈", "원본은 AI 판정으로 하루 40~200원이 생겼다. 0원으로 두어, 실제로 팔아야만 돈이 들어온다."),
    ("시작 해", "2020년이 아니라 1년부터 시작한다."),
    ("그 밖의 숫자", "한 해 10주, 한 주 5일, 연락 5번, 대화 5~20번, 만족 감소 15%, 생활비, 점수 비율은 모두 원본 그대로다."),
]

BODY_HELP = """## 몸으로 실제로 하기 (Acting in the real world)
이 세상에서는 말만으로 아무것도 생기지 않는다. 재료를 캐고, 땅을 놓고, 짓고, 만들고, 사고파는 일은 아래 표시를 적어야 몸이 실제로 한다. 하고 싶은 순서대로 한 줄에 하나씩, "Activity:" 아래에 적는다. 몸을 쓰지 않는 일(쉬기, 생각하기, 노래 짓기, 공부 등)만 할 거라면 표시를 적지 않아도 된다.
<role_action>go(place="숲1", why="이유")</role_action>
<role_action>gather(resource="wood", amount=4, place="숲1", why="이유")</role_action>
<role_action>lay_land(piece="조각 이름", spot="자리 번호", why="이유")</role_action>
<role_action>build(type="건물 이름", place="빈 집터 이름", why="이유")</role_action>
<role_action>craft(item="물건 이름", count=2, why="이유")</role_action>
<role_action>sell(item="stone", amount=3, price=15, why="이유")</role_action>  장터에 팔 것 올리기
<role_action>want(item="wood", amount=4, price=16, why="이유")</role_action>  장터에 살 것 올리기
<role_action>deal(offer="o1", why="이유")</role_action>  장터에 나온 것 받기
<role_action>give(to="이름", item="wood", amount=2, why="이유")</role_action>
<role_action>fee(place="내 땅 이름", price=2, why="이유")</role_action>  남이 내 땅에서 1개 캘 때 받을 돈
<role_action>cancel_offer(offer="o1", why="이유")</role_action>, <role_action>drop(item="flint", amount=2, why="이유")</role_action>
- 이름, 자리 번호, 물건은 위의 "실제 세상"에 적힌 것만 쓴다. 재료가 모자라면 실패한다.
- why에는 이 일이 나에게 왜 이로운지 짧은 한국어 한 문장을 적는다.
- 무엇을 할지 정해진 답은 없다. 네 목표, 형편, 이익을 보고 스스로 정한다."""


def quiet_original(utils, config):
    utils.print = lambda *a, **k: None
    config.print = lambda *a, **k: None


class Brains:
    """마을 하나의 두뇌 전체: 가방, 투입, 세상 진행."""

    def __init__(self, gemma, body, run_dir, cfg):
        self.gemma, self.body, self.cfg = gemma, body, cfg
        self.rec = Path(run_dir)
        self.rec.mkdir(parents=True, exist_ok=True)
        self.lock = threading.RLock()
        self.feed, self.stage, self.world, self.error = [], "", None, None
        self.pause = threading.Event()
        self.pause.set()                                     # set = 달리는 중
        self.bag_path = self.rec / "bag.json"
        if self.bag_path.exists():
            self.bag = json.loads(self.bag_path.read_text("utf-8"))
        else:
            self.bag = {"run": time.strftime("%m%d%H%M"), "mons": [
                {**m, "id": f"p{i}", "state": "bag"} for i, m in enumerate(json.loads((HERE / "mons.json").read_text("utf-8")))]}
            self._save_bag()
        for m in self.bag["mons"]:
            if m["state"] == "waking":
                m["state"] = "bag"
        self.ready, self.wake = [], threading.Event()
        body.money, body.note = self.money, self.note
        self._boot()
        threading.Thread(target=self._life, daemon=True).start()

    # ---------------------------------------------------------------- 가방
    def _save_bag(self):
        with self.lock:
            tmp = self.bag_path.with_suffix(".tmp")
            tmp.write_text(json.dumps(self.bag, ensure_ascii=False, indent=1), "utf-8")
            os.replace(tmp, self.bag_path)

    def mon(self, i):
        return next((m for m in self.bag["mons"] if m["id"] == i), None)

    def by_name(self, name):
        return next((m for m in self.bag["mons"] if m["name"] == name), None)

    def add(self, name, about, look):
        """가방에 새 몬을 넣는다. 두뇌는 아직 없다."""
        name = re.sub(r"[^0-9A-Za-z가-힣]", "", str(name or ""))[:12]
        if not name:
            raise ValueError("이름을 적어 주세요")
        with self.lock:
            if self.by_name(name):
                raise ValueError("같은 이름의 몬이 이미 있어요")
            look = int(look) % 24
            n = max([int(m["id"][1:]) for m in self.bag["mons"]] + [23]) + 1
            while n % 24 != look:
                n += 1
            base = json.loads((HERE / "mons.json").read_text("utf-8"))[look]
            m = {**base, "id": f"p{n}", "look": look, "name": name, "about": str(about or "").strip()[:200] or base["about"], "state": "bag"}
            self.bag["mons"].append(m)
            self._save_bag()
            return m

    def deploy(self, i, region=0):
        """마을에 투입한다. 이 순간 이 몬의 두뇌를 만들기 시작한다."""
        with self.lock:
            m = self.mon(i)
            if not m:
                raise ValueError("그런 몬이 없어요")
            if m["state"] != "bag":
                raise ValueError("이미 마을에 있거나 가는 중이에요")
            m["state"], m["region"] = "waking", int(region)
            m.pop("fail", None)
            self._save_bag()
        threading.Thread(target=self._awake, args=(m,), daemon=True).start()

    def _awake(self, m):
        try:
            p = self.rec / f"persona_{m['id']}.json"
            if not p.exists():
                p.write_text(json.dumps(write_persona(self, m), ensure_ascii=False, indent=1), "utf-8")
            with self.lock:
                self.ready.append(m)
            self.wake.set()
        except Exception as e:
            traceback.print_exc()
            m["state"], m["fail"] = "bag", str(e)[:200]
            self._save_bag()

    # ---------------------------------------------------------------- 원본 켜기
    def persona_root(self):
        return AG / "data" / self.data_dir / "persona"

    def _boot(self):
        os.chdir(AG)
        if os.name != "nt":                                  # 맥과 리눅스는 원래 있는 자물쇠를 쓴다
            import fcntl                                      # noqa: F401
        else:                                                 # 윈도우의 rename은 있는 파일을 덮지 못한다
            Path.rename = Path.replace
        sys.path[:0] = [str(ROOT / "shims"), str(AG)]
        import openai
        openai.GEMMA = self.gemma
        self.data_dir = f"space_{self.bag['run']}"
        run = AG / "data" / self.data_dir
        seed = AG / "data" / "space"
        for d in (seed, run / "persona"):
            d.mkdir(parents=True, exist_ok=True)
        for d in (seed, run):
            (d / "worldview.json").write_text((HERE / "seed" / "worldview.json").read_text("utf-8"), "utf-8")
        c = json.loads((AG / "config.example.json").read_text("utf-8"))
        w = c["world"]
        w.update(name="space", language="ko", data_dir=self.data_dir)
        w["time"].update(start_year=1, n_year=60, min_age=18)
        w["time"].update({k: v for k, v in (self.cfg.get("time") or {}).items() if k in ("n_week", "n_day", "n_contact_slot")})
        w["solo_activity"]["delta_limits"]["money"] = {"min": -200, "max": 0}
        c.update(role_model="gemma4", god_model="gemma4", fallback_model="gemma4", max_concurrency=8,
                 role_model_max_tokens=int(self.cfg.get("answer", 3000)), god_model_max_tokens=int(self.cfg.get("answer_big", 6000)),
                 models={"gemma4": {"url": "http://local", "api_key": "EMPTY", "vllm_model_name": "gemma4", "context_length": int(self.cfg["context"])}})
        c["response_validation"]["judge_model"] = "gemma4"
        (run / "config.json").write_text(json.dumps(c, ensure_ascii=False, indent=2), "utf-8")
        import src.config as sc
        sc.print = lambda *a, **k: None
        sc.load_config(run / "config.json")
        import src.utils as su
        quiet_original(su, sc)
        su.cache_sign = False                                 # 저장된 답을 다시 쓰지 않는다
        su._flush_delta = lambda *a, **k: None
        su.set_run_cache_dir(self.data_dir)
        self._count_gave_up(su)
        self.config = c
        self._link()

    def _count_gave_up(self, su):
        """원본은 AI의 답을 끝내 읽지 못하면 기본값으로 넘어간다. 그런 일을 숨기지 않고 센다."""
        real = su.get_response_with_retry

        def f(post_processing_funcs=[], **k):
            r = real(post_processing_funcs, **k)
            if r == su._ERROR_RESPONSE:
                self.gemma.total["gave_up"] += 1
                self.note("warn", None, {"text": "환경 AI의 답을 여러 번 읽지 못해, 원본의 기본값(변화 없음)으로 넘어갔다"})
            return r
        su.get_response_with_retry = f
        gen = su.generate_with_fc

        def g(*a, **k):
            r = gen(*a, **k)
            if r == su._ERROR_RESPONSE:
                self.gemma.total["gave_up"] += 1
                self.note("warn", None, {"text": "몬의 답을 여러 번 읽지 못해 이번 생각은 비었다"})
            return r
        su.generate_with_fc = g

    # ---------------------------------------------------------------- 잇는 부분
    def _link(self):
        me = self
        from space import link
        link.install(me)

    # ---------------------------------------------------------------- 기록
    def note(self, kind, who, data, call=None):
        from space.llm import tls
        name = self.body.name_of(who) if isinstance(who, str) and re.fullmatch(r"p\d+", who) else who
        call = call or getattr(tls, "last", None)
        if call and name and self.gemma.who(call) != name:     # 이 몬이 한 생각이 아니면 붙이지 않는다
            call = None
        e = {"i": len(self.feed) + 1, "kind": kind, "who": name, "sim": str(self.world.clock.get_time()) if self.world else "", "day": self.body.day_no,
             "call": call, **data}
        with self.lock:
            e["i"] = len(self.feed) + 1
            self.feed.append(e)
            with open(self.rec / "feed.jsonl", "a", encoding="utf-8") as f:
                f.write(json.dumps(e, ensure_ascii=False) + "\n")

    def _load_feed(self, before):
        p = self.rec / "feed.jsonl"
        if not p.exists():
            return
        from src.world.clock import TimeState
        keep = []
        for line in p.read_text("utf-8").splitlines():
            e = json.loads(line)
            if not e["sim"] or TimeState.from_string(e["sim"]) < before:
                keep.append({**e, "i": len(keep) + 1})
        self.feed = keep
        p.write_text("".join(json.dumps(e, ensure_ascii=False) + "\n" for e in keep), "utf-8")

    # ---------------------------------------------------------------- 돈
    def money(self, pid, d, why):
        a = self.agent(pid)
        if not a:
            return False
        with self.lock:
            now = a.dm.get_deposit()
            if now + d < 0:
                return False
            a.dm.update_deposit(now + d)
            return True

    def agent(self, pid):
        m = self.mon(pid)
        return self.world.by_name().get(m["name"]) if m and self.world else None

    # ---------------------------------------------------------------- 두뇌 붙이기
    def _write_persona(self, m):
        d = json.loads((self.rec / f"persona_{m['id']}.json").read_text("utf-8"))
        year = self.world.clock.year if self.world else self.config["world"]["time"]["start_year"]
        root = self.persona_root() / m["name"]
        start = self.config["world"]["time"]["start_year"]
        pos = {"organization": "이어지는 공간", "role": "새로 온 몬", "type": "non-work", "description": "막 이사 와서 정해진 일이 없다. 자리를 잡을 때까지 적은 지원금을 받는다.", "weekly_income": 100, "weekly_delta_skills": {}}
        prof = {"name": m["name"], "gender": d["gender"], "birth_year": year - d["age"], "birthday": f"Y{year - d['age']}-W1-activity-D1", "position": pos, "init_skills": d["skills"],
                "init_assets": {"deposit": 300, "possessions": d["possessions"]}, "extra_income": 0, **{k: d[k] for k in (
                    "brief_introduction", "appearance_and_impression", "personality_traits", "core_motivation", "conflicts", "values", "preferences", "details", "talents")}}
        (root / "profile").mkdir(parents=True, exist_ok=True)
        for y in {start if not self.world else year, year}:
            (root / "profile" / f"year={y}.json").write_text(json.dumps(prof, ensure_ascii=False, indent=2), "utf-8")

    def admit(self):
        """기다리던 몬들에게 두뇌를 붙여 세상에 넣는다. 원본의 단계와 단계 사이에서만 부른다."""
        from src.agents.role_agent import RoleAgent
        from src.world.clock import Stage
        w = self.world
        t = w.clock.get_time()
        if t.week < 1 or t.stage > Stage.ACTIVITY:
            return
        while True:
            with self.lock:
                if not self.ready:
                    return
                m = self.ready.pop(0)
            self._write_persona(m)
            a = RoleAgent(m["name"], clock=w.clock, msg_center=w.msg_center, model="gemma4", world_name=w.data_dir)
            a.dm.read_state()
            path = w._model_assignment_path()
            d = json.loads(path.read_text("utf-8")) if path.exists() else {}
            d[m["name"]] = "gemma4"
            path.write_text(json.dumps(d, ensure_ascii=False, indent=2), "utf-8")
            self._seat(a)
            self.body.spawn(m["id"], m["name"], m.get("region", 0))
            w.agents.append(a)
            w._name2agent[a.name] = a
            self._greet(a)
            m["state"] = "village"
            self._save_bag()
            self.note("news", a.name, {"text": f"{iga(a.name)} 이사 왔어요. 두뇌가 붙었어요"})
            if t.stage > Stage.PLAN:                          # 주 중간에 왔으면 첫 행동을 하고 나서 자기 계획을 세운다
                from space import link
                link.arrive()
                a.plan()

    def _seat(self, a):
        from src.world.position_application import Position
        s = self.world.position_store
        p = a.dm.read_profile()["position"]
        name = f"{p['organization']}/{p['role']}"
        q = s.get(name)
        if q is None:
            q = Position(organization=p["organization"], role=p["role"], type=p["type"], description=p["description"], weekly_income=p["weekly_income"], weekly_delta_skills=p["weekly_delta_skills"], capacity=1, created_year=-1)
            s.add(q)
        if a.name not in q.occupied_by:
            q.occupied_by.append(a.name)
        q.capacity = max(q.capacity, len(q.occupied_by))
        s.save()

    def _greet(self, a):
        """같은 마을에 사는 몬끼리는 서로 얼굴을 안다 (원본의 meet_person)."""
        for b in self.world.agents:
            if b is not a:
                a.meet_person(b.name)
                b.meet_person(a.name)

    # ---------------------------------------------------------------- 화면이 물어보는 것
    def about(self, i):
        """몬 한 명의 머릿속: 원본이 저장한 파일을 그대로 읽어 보여 준다."""
        m = self.mon(i)
        if not m:
            return None
        out = {k: m.get(k) for k in ("id", "name", "about", "kind", "temper", "talent", "state", "fail")}
        a = self.agent(i)
        if not a:
            return out
        dm = a.dm
        p, s = dm.read_profile(), dm._read_state_current(exclude_cur_t=False)
        root = self.persona_root() / m["name"]
        pads = []
        for f in sorted((root / "memory").rglob("*.jsonl")):
            if f.name.startswith("."):
                continue
            rows = [json.loads(x) for x in f.read_text("utf-8").splitlines() if x.strip()]
            if rows and rows[-1].get("content"):
                pads.append({"name": f.stem, "in": f.parent.name, "time": rows[-1].get("time"), "text": rows[-1]["content"], "short": rows[-1].get("summary")})
        w = self.body.W.people.get(i)
        from space.body import ko
        out.update(profile={k: p.get(k) for k in ("brief_introduction", "core_motivation", "conflicts", "values", "preferences", "details", "position")}, age=(self.world.clock.year - p["birth_year"]),
                   traits=(p.get("personality_traits") or {}).get("qualitative"), state=s, score=dm.read_latest_achievement(), pads=pads,
                   inv=[[ko(k), n] for k, n in w.inventory.items() if n] if w else [], land=[k for k, v in self.body.places().items() if v["by"] == i],
                   homes=[ko(b.type) for b in self.body.W.buildings.values() if b.owner_id == i])
        return out

    # ---------------------------------------------------------------- 세상 돌리기
    def prune(self):
        for f in sorted(self.rec.glob("body_*.pkl"), key=lambda f: f.stat().st_mtime)[:-4]:
            f.unlink()

    def ck(self, y, w):
        return str(self.rec / f"body_{y}_{w}.pkl")

    def _life(self):
        try:
            here = [m for m in self.bag["mons"] if m["state"] == "village" and (self.persona_root() / m["name"]).exists()]
            while not here:                                   # 몬이 하나도 없으면 세상은 멈춰 있다
                self.stage = "몬을 기다리는 중"
                self.wake.wait(1)
                with self.lock:
                    here, self.ready = self.ready, []
                for m in here:
                    self._write_persona(m)
            self.stage = "세상을 여는 중"
            from space import link
            from src.world.clock import Stage, TimeState
            ck = AG / "data" / self.data_dir / "checkpoint.json"
            old = json.loads(ck.read_text("utf-8")) if ck.exists() else None
            if old and os.path.exists(self.ck(old["year"], old["week"])):
                self.body.load(self.ck(old["year"], old["week"]))
            w = link.SpaceWorld(self)
            if old:
                self.gemma.remember(f"Y{w._resume_year}-W{w._resume_week:02d}")
            self._load_feed(TimeState(w._resume_year, w._resume_week, Stage.BEGIN))
            self.world = w
            for a in w.agents:
                m = self.by_name(a.name)
                self.body.spawn(m["id"], a.name, m.get("region", 0))
                self._seat(a)
                fresh = m["state"] != "village"
                m["state"] = "village"
                if fresh:
                    self.note("news", a.name, {"text": f"{iga(a.name)} 이사 왔어요. 두뇌가 붙었어요"})
            for a in w.agents:
                self._greet(a)
            self._save_bag()
            w.run()
            self.stage = "60년이 모두 지났어요"
        except Exception as e:
            self.error = traceback.format_exc()
            print(self.error, file=sys.stderr)
            self.stage = f"멈췄어요: {e}"


# ---------------------------------------------------------------- 새 두뇌의 성격 (Gemma가 쓴다)
PERSONA = """You are designing the inner life of one resident for a life simulation.

## World
{world}

## The resident (given, do not contradict)
- Name: {name}
- One line about them: {about}
- Kind: {kind} 계열
- Temper: {temper}
- Born talents (0-10): {talent}

## Others already living there (be different from them)
{others}

## Task
Write who this person is inside. They must want something for THEMSELVES (their own gain, comfort, pride, love or safety), not for the village.
Return ONLY this JSON object:
{{
 "gender": "여자 or 남자",
 "age": integer 19-60,
 "brief_introduction": "2 sentences",
 "appearance_and_impression": "2 sentences, a small quiet figure with a hat or hood and a long robe",
 "personality": "2-3 sentences",
 "core_motivation": "what they want most for themselves, 1-2 sentences",
 "conflicts": "what stands in their way or tears them, 1-2 sentences",
 "values": "what they believe in, like and hate, 1-2 sentences",
 "preferences": "tastes, hobbies, what they avoid, 1-2 sentences",
 "details": "their past before coming here, 3-4 sentences",
 "traits": {{"confidence": 0-100, "control": 0-100, "curiosity": 0-100, "empathy": 0-100, "extraversion": 0-100, "feeling": 0-100, "intuition": 0-100, "judging": 0-100, "patience": 0-100, "responsibility": 0-100}},
 "talents": {{"beauty": 0-100, "communication": 0-100, "creativity": 0-100, "health": 0-100, "honesty": 0-100, "integrity": 0-100, "intelligence": 0-100, "leadership": 0-100, "trustworthiness": 0-100}},
 "talent_words": "1 sentence",
 "skills": {{"skill name in Korean": 5-80, "...": 5-80, "...": 5-80}},
 "possessions": [{{"name": "...", "description": "..."}}, {{"name": "...", "description": "..."}}]
}}"""
TR = ("confidence", "control", "curiosity", "empathy", "extraversion", "feeling", "intuition", "judging", "patience", "responsibility")
TA = ("beauty", "communication", "creativity", "health", "honesty", "integrity", "intelligence", "leadership", "trustworthiness")
TEXTS = ("brief_introduction", "appearance_and_impression", "core_motivation", "conflicts", "values", "preferences", "details")


def _persona(resp, **k):
    from src.utils import extract_json
    d = extract_json(resp, **k)
    try:
        g = lambda o, q: max(0, min(100, int(float(o[q]))))
        out = {q: str(d[q]).strip() for q in TEXTS}
        assert all(out.values())
        out["gender"] = "여" if str(d.get("gender", "")).startswith("여") else "남"
        out["gender"] = {"여": "female", "남": "male"}[out["gender"]]
        out["age"] = max(19, min(60, int(float(d["age"]))))
        out["personality_traits"] = {"qualitative": str(d["personality"]), "quantitative": {q: g(d["traits"], q) for q in TR}}
        out["talents"] = {"qualitative": str(d.get("talent_words", "")), "quantitative": {q: g(d["talents"], q) for q in TA}}
        out["skills"] = {str(a)[:20]: max(0, min(100, int(float(b)))) for a, b in list(d["skills"].items())[:6]}
        out["possessions"] = [{"name": str(p["name"])[:30], "description": str(p.get("description", ""))[:120]} for p in list(d.get("possessions") or [])[:4]]
        return out
    except (KeyError, TypeError, ValueError, AssertionError, AttributeError):
        return None


def write_persona(B, m):
    from src.utils import get_response_with_retry
    others = "\n".join(f"- {q['name']}: {q['about']}" for q in B.bag["mons"] if q["state"] == "village") or "(none)"
    world = json.loads((HERE / "seed" / "worldview.json").read_text("utf-8"))["world_setting"]
    d = get_response_with_retry([_persona], model="gemma4", messages=[{"role": "user", "content": PERSONA.format(
        world=world, name=m["name"], about=m["about"], kind=m["kind"], temper=m["temper"], talent=", ".join(f"{a} {b}" for a, b in m["talent"].items()), others=others)}])
    if not isinstance(d, dict):
        raise RuntimeError("Gemma가 성격을 끝까지 쓰지 못했어요. 다시 투입해 주세요")
    return d
