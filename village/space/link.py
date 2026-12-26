"""원본 Agentopia의 함수들을 실행할 때 감싸서 우리 몸 엔진과 화면에 잇는다. 원본 파일은 건드리지 않는다."""
import re
import threading

import src.agents.data_manager as DM
import src.agents.role_agent as RA
import src.world.activity as AC
import src.world.clock as CL
import src.world.locations as LO
import src.world.scheduling as SC
import src.world.world as WO
from space.body import iga
from space.brain import BODY_HELP

B = None
tl = threading.local()


# ---------------------------------------------------------------- 시간표
class GateClock(CL.Clock):
    def set_week(self, week):
        super().set_week(week)
        gate()

    def set_stage(self, stage):
        super().set_stage(stage)
        gate()

    def set_slot(self, slot):
        super().set_slot(slot)
        gate()

    def set_day(self, day):
        super().set_day(day)
        B.body.new_day()
        gate()


NAME = {"BEGIN": "한 주를 여는 중", "PLAN": "모두 계획을 세우는 중", "BEFORE_CONTACT": "행사를 고르는 중", "CONTACT": "편지를 주고받는 중", "AFTER_CONTACT": "약속을 확인하는 중", "ACTIVITY": "저마다 할 일을 하는 중", "REVIEW": "한 주를 돌아보는 중", "SETTLE": "한 주를 마치는 중"}


def gate():
    B.pause.wait()
    if B.world:
        t = B.world.clock.get_time()
        B.stage = NAME[t.stage.name] + (f" ({t.slot}번째)" if t.stage.name == "CONTACT" and t.slot else "")
        B.admit()
        if CL.Stage.PLAN <= t.stage <= CL.Stage.ACTIVITY:
            arrive()


def arrive():
    """새로 온 몬은 한 주의 계획과 연락을 기다리지 않고, 와서 바로 첫 행동부터 정한다."""
    w = B.world
    for a in list(w.agents):
        m = B.by_name(a.name)
        if m.get("arrived") or a.name in w.came:
            continue
        w.came.add(a.name)
        B.stage = f"{iga(a.name)} 첫 행동을 하는 중"
        AC.SoloActivity(activity_id=None, activity_name="Solo", agents=[a], time=w.clock.get_time()).run()


# ---------------------------------------------------------------- 장소: 실제로 있는 땅과 집
class RealPlaces(LO.LocationStore):
    @property
    def public(self):
        if B is None:
            return {}
        out = {}
        with B.body.lock:
            for k, v in B.body.places().items():
                b = next((q for q in B.body.W.buildings.values() if tuple(q.pos) == tuple(v["pos"])), None)
                from space.body import ko
                t = B.body.W.tiles[v["pos"]]
                own = B.body.name_of(v["by"])
                desc = f"{v['n'] + 1}번째 섬의 {k}. " + (f"{iga(own)} 만든 곳이다. " if own else "처음부터 있던 곳이다. ") + (f"{B.body.name_of(b.owner_id)}의 {iga(ko(b.type))} 서 있다. " if b else "")
                out[k] = {"display_name": k, "size": "small", "description": desc + "둘레는 온통 하늘이다.", "objects": [ko(r) for r, n in t.resources.items() if n > 0] + ([ko(b.type)] if b else []) or ["돌바닥"]}
        return out

    @public.setter
    def public(self, v):
        pass

    @property
    def private(self):
        if B is None:
            return {}
        out = {}
        for m in B.bag["mons"]:
            if m["state"] == "village":
                h = B.body.home(m["id"])
                at = B.body.place_at(h.pos) if h else None
                out[f"home/{m['name']}"] = {"owner": m["name"], "display_name": f"{m['name']}의 집", "size": "small",
                                            "description": f"{at}에 직접 지은 작은 집이다." if h else "아직 집이 없다. 첫돌 곁에 짐을 풀고 지낸다.", "objects": ["짐 보따리"] + (["문", "지붕"] if h else [])}
        return out

    @private.setter
    def private(self, v):
        pass

    def ensure(self, **k):
        self.loaded = True

    def _load_or_create(self, **k):
        self.loaded = True


# ---------------------------------------------------------------- 세상
class SpaceWorld(WO.World):
    def __init__(self, brains):
        self.B, self.came = brains, set()
        super().__init__(parallel=True)

    def _write_checkpoint(self, year, week):
        self.B.body.save(self.B.ck(year, week))
        super()._write_checkpoint(year, week)
        for m in self.B.bag["mons"]:
            if m["name"] in self.came:
                m["arrived"] = True
        self.B._save_bag()
        self.B.prune()


    def _run_position_application_season(self):
        """일자리 목록은 원본에서 맨 처음에 만들지만, 쓰이는 때는 한 해의 끝이다. 쓰기 바로 전에 만든다."""
        from src.agents.prompts import get_world_setting
        from src.world.god import god_design_positions
        from src.world.position_application import Position
        s = self.position_store
        if not any(p.created_year != -1 for p in s.get_all()):
            for d in god_design_positions(agents=self.agents, world_setting=get_world_setting(self.data_dir)) or []:
                q = Position.from_dict(d)
                if s.get(q.name) is None:
                    q.created_year = self.clock.year
                    s.add(q)
            s.save()
            self._initial_position_count = s.count()
        return super()._run_position_application_season()


# ---------------------------------------------------------------- 몸으로 하기
def parse(text):
    from src.utils import extract_role_action_blocks, parse_kv_args
    out, bad = [], []
    for s in extract_role_action_blocks(text):
        s = s.strip()
        m = re.match(r"\s*(\w+)\s*\(\s*(.*)\s*\)\s*\Z", s, re.S)
        try:
            a = parse_kv_args(m.group(2))
            assert isinstance(a, dict)
            out.append({"type": m.group(1).lower(), "args": a})
        except Exception as e:
            bad.append(f"{s[:120]}: 못 함. 적는 방법이 틀렸다 ({e})")
    return out, bad


def install(brains):
    global B
    B = brains
    R, D = RA.RoleAgent, DM.DataManager
    WO.Clock = GateClock
    LO.LocationStore = RealPlaces
    LO._store_cache.clear()
    from space.llm import tls
    pid = lambda name: (B.by_name(name) or {}).get("id")

    # 1. 계획과 혼자 하는 활동의 물음에 실제 세상을 덧붙인다
    plan0, act0 = D.plan_prompt, D.activity_prompt

    def plan_prompt(self):
        m = plan0(self)
        i = pid(self.char)
        if i in B.body.W.people:
            m[0]["content"] = B.body.situation(i, brief=True) + "\n\n" + m[0]["content"] + "\n\n(이 세상에서는 활동하는 날에 실제로 캐고, 땅을 놓고, 짓고, 만들고, 사고팔 수 있다. 계획은 위의 사실로 할 수 있는 일이어야 한다.)"
        return m

    def activity_prompt(self, activity_type, *a, **k):
        m = act0(self, activity_type, *a, **k)
        i = pid(self.char)
        if activity_type == "solo" and i in B.body.W.people:
            m[0]["content"] = B.body.situation(i) + "\n\n" + m[0]["content"] + "\n\n" + BODY_HELP
        return m
    D.plan_prompt, D.activity_prompt = plan_prompt, activity_prompt

    # 2. 혼자 하는 활동: 말한 것을 몸이 실제로 하고, 결과를 다시 보여 준다
    enter0, do0 = R.enter_solo_activity, R.act_in_activity

    def enter_solo_activity(self):
        self._fresh = True
        return enter0(self)

    def act_in_activity(self, activity_type="joint", i_turn=None):
        i = pid(self.name)
        if activity_type == "public":
            c = do0(self, activity_type, i_turn)
            pose(i, "talk", clean(c), tls.last)
            return c
        if activity_type != "solo":
            c = do0(self, activity_type, i_turn)
            pose(i, "talk", said(c), tls.last)
            B.note("say", self.name, {"text": c, "turn": i_turn, "scene": getattr(tl, "scene", None)})
            return c
        if not self.__dict__.pop("_fresh", False):             # 떠돌이 상인에게서 살지 고르는 답은 그대로 둔다
            return do0(self, activity_type, i_turn)
        rounds, facts, c = int(B.cfg.get("rounds", 3)), [], ""
        for r in range(rounds):
            c = do0(self, activity_type, i_turn)
            acts, bad = parse(c)
            if not acts and not bad:
                pose(i, "think", clean(c), tls.last)
                break
            pose(i)
            res = B.body.do(i, acts[:8], tls.last) + bad
            facts += res
            B.note("body", self.name, {"text": "\n".join(res)})
            if r == rounds - 1:
                break
            self.receive_in_activity("## 실제로 일어난 일 (엔진이 잰 결과)\n" + "\n".join(f"- {x}" for x in res) + "\n\n" + B.body.situation(i)
                                     + f"\n\n아직 해가 남아 있다 (이어서 할 수 있는 기회 {rounds - 1 - r}번). 더 할 일이 있으면 같은 형식(Thinking:, Activity:)으로 표시를 적는다. 오늘은 그만해도 되면 표시 없이 Activity:에 오늘 한 일을 한 문장으로 적는다.")
        if facts:
            c = c.rstrip() + "\n\n[오늘 몸으로 실제로 한 일. 엔진이 잰 사실이며, 이것과 다르게 판정하면 안 된다. 재료와 돈은 이미 반영되었다]\n" + "\n".join(facts)
            if not re.search(r"\n\s*Activity\s*:", c, re.I):
                c = "Thinking: \nActivity: " + c
        return c
    R.enter_solo_activity, R.act_in_activity = enter_solo_activity, act_in_activity

    def pose(i, kind=None, why="", call=None):
        if i in B.body.W.people:
            B.body.set_pose(i, kind, why, call)

    # 연락할 상대가 아무도 없으면 연락 단계를 건너뛴다. 일자리 목록은 한 해 끝으로 미룬다
    for nm in ("contact", "finalize_contact"):
        def alone(f):
            def g(self, *a, **k):
                return f(self, *a, **k) if len(B.world.agents) > 1 else ""
            return g
        setattr(R, nm, alone(getattr(R, nm)))
    import src.world.position_application as PO
    ens0 = PO.PositionStore.ensure

    def ensure(self, *a, **k):
        if not self._loaded and not self.path.exists():
            self._positions, self._loaded = {}, True
            self.save()
            return
        return ens0(self, *a, **k)
    PO.PositionStore.ensure = ensure

    # 3. 함께하는 활동과 만남: 그 장소까지 걸어간다
    joint0 = AC.JointActivity.run

    def run(self):
        ids = [pid(a.name) for a in self.agents]
        tl.scene = self.activity_id
        B.note("scene", None, {"text": self.activity_name, "with": [a.name for a in self.agents], "place": self.schedule.location, "scene": self.activity_id, "type": self.schedule.type, "about": self.schedule.event_description or self.schedule.proposal or ""})
        if self.schedule.location:
            ts = [threading.Thread(target=B.body.do, args=(i, [{"type": "go", "args": {"place": self.schedule.location, "why": f"{self.activity_name} 약속에 가는 길"}}], None)) for i in ids]
            [t.start() for t in ts]
            [t.join() for t in ts]
        for i in ids:
            pose(i, "talk", "")
        try:
            return joint0(self)
        finally:
            tl.scene = None
            for i in ids:
                pose(i)
    AC.JointActivity.run = run
    env0 = AC.env_and_nsp

    def env_and_nsp(messages, participants, **k):
        r = env0(messages, participants, **k)
        B.note("env", None, {"text": r[1], "scene": getattr(tl, "scene", None), "next": r[2], "check": r[3]})
        return r
    AC.env_and_nsp = env_and_nsp
    pub0 = AC.PublicActivity.run

    def prun(self, parallel=True):
        try:
            return pub0(self, parallel)
        finally:
            for a in self.agents:
                pose(pid(a.name))
    AC.PublicActivity.run = prun
    exit0 = R.exit_activity

    def exit_activity(self, activity_type, **k):
        r = exit0(self, activity_type, **k)
        pose(pid(self.name))
        return r
    R.exit_activity = exit_activity

    # 4. 저축이 동시에 바뀌어도 어긋나지 않게
    for nm in ("apply_activity_outcome", "update_deposit", "apply_fulfillment_decay", "update_possessions"):
        def wrap(f):
            def g(self, *a, **k):
                with B.lock:
                    return f(self, *a, **k)
            return g
        setattr(D, nm, wrap(getattr(D, nm)))
    live0 = R._apply_living_standard

    def _apply_living_standard(self, outputs):
        with B.lock:
            before = self.dm._read_state_current(exclude_cur_t=False)
            a = (before["assets"]["deposit"], before["fulfillment"]["material"])
            live0(self, outputs)
            s = self.dm._read_state_current(exclude_cur_t=False)
        m = re.search(r"<living_standard>\s*([^<]+?)\s*</living_standard>", outputs[-1]["content"] or "", re.I)
        cost = a[0] - s["assets"]["deposit"]
        B.note("living", self.name, {"text": {100: "아껴 살기", 200: "보통으로 살기", 300: "여유 있게 살기", 500: "호화롭게 살기"}.get(cost, "생활"), "cost": cost, "said": m.group(1) if m else None})
        B.note("plan", self.name, {"text": outputs[-1]["content"]})
    R._apply_living_standard = _apply_living_standard

    # 5. 저장되는 것을 화면에도 보낸다
    add0 = SC.MessageCenter.add

    def add(self, msg):
        B.note("mail", msg["from"], {"type": msg["type"], "to": msg.get("to") or msg.get("invited_persons"), "text": msg.get("message") or msg.get("proposal") or "", **{k: msg[k] for k in ("activity_name", "activity_time", "location", "decision", "proposal") if msg.get(k)}})
        return add0(self, msg)
    SC.MessageCenter.add = add
    app0 = D._append_jsonl

    def _append_jsonl(self, path, obj):
        r = app0(self, path, obj)
        n = path.name
        if n == "activity.jsonl":
            B.note("done", self.char, {"text": obj.get("reflection") or "", **{k: obj.get(k) for k in ("type", "activity_name", "content", "summary", "participation", "outcome", "participants", "location", "consumption_purchased")}})
        elif n == "weekly_diary.jsonl":
            B.note("diary", self.char, {"text": obj["content"]})
        elif n == "schedule.jsonl":
            B.note("date", self.char, {"text": obj["activity_name"], "type": obj["type"], "time": obj["activity_time"], "with": obj["participants"], "place": obj.get("location")})
        elif n == "reward.jsonl":
            B.note("score", self.char, {"text": "한 해의 점수", "social": obj["social"], "subjective": obj["subjective"], "economy": obj["economy"], "total": obj["total_score"], "ranking": obj["ranking"]})
        elif path.parent.parent.name == "scratchpad" or path.parent.name == "scratchpad":
            if n in (".access_log.jsonl",):
                return r
            B.note("memo", self.char, {"text": obj.get("content") or "", "about": path.stem, "short": obj.get("summary")})
        return r
    D._append_jsonl = _append_jsonl
    import src.world.position_application as PA
    log0 = PA._append_position_application_log

    def plog(world_name, time_str, round_num, agent_name, wishes, result, position_name=None, sub_round=None):
        B.note("job", agent_name, {"text": {"stayed": "하던 일을 계속함", "accepted": "뽑힘", "rejected": "떨어짐", "fallback_stayed": "하던 자리에 남음", "forced_out_unemployed": "자리를 잃음"}.get(result, result), "wishes": wishes, "position": position_name})
        return log0(world_name, time_str, round_num, agent_name, wishes, result, position_name, sub_round)
    PA._append_position_application_log = plog


def clean(c):
    c = re.sub(r"<think_brief>.*?</think_brief>|<\s*role_action.*?</\s*role_action\s*>", "", c or "", flags=re.S)
    m = re.search(r"Activity\s*:\s*(.+)", c, re.S | re.I)
    return re.sub(r"\s+", " ", (m.group(1) if m else c)).strip()[:160]


def said(c):
    """대화에서 소리 내어 한 말만."""
    c = re.sub(r"<\s*private\s*>.*?</\s*private\s*>|<\s*visible_to.*?</\s*visible(?:_to)?\s*>", "", c or "", flags=re.S)
    q = re.findall(r"[\"“]([^\"”]{2,200})[\"”]", c)
    return (" ".join(q) if q else re.sub(r"\[turn.*?\]|\([^)]*\)", "", c)).strip()[:160]
