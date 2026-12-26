"""몸과 세상. 무엇을 할지는 여기서 정하지 않는다.

Gemma가 말한 행동(<role_action>...)을 받아서 실제로 걷고, 캐고, 놓고, 짓고, 사고판다.
안 되는 일이면 왜 안 되는지, 되면 무엇이 얼마나 바뀌었는지를 숫자로 돌려준다.
여기 있는 계산은 거리, 재료, 시간, 돈뿐이다.
"""
import json
import pickle
import threading
import time
from collections import deque

from civsim.body.person import MAX_ENERGY, Person
from civsim.protocol.actions import Action
from civsim.world import clock, ecology, land
from civsim.world.world import World

KO = dict(p.split(" ", 1) for p in """wood 나무|stone 돌|flint 부싯돌|clay 찰흙|reeds 갈대|fiber 풀줄기|berries 열매|roots 뿌리|mushrooms 버섯|herbs 약초|grain 곡식|fish 물고기|ochre 붉은 흙|copper_ore 구리 돌|tin 주석|iron 철|planks 널빤지|charcoal 숯|bricks 벽돌|pot 그릇|cloth 천|copper 구리|glass 유리|lantern 등잔|rope 밧줄|basket 바구니|stone_axe 돌도끼|hut 집|fire 모닥불|workbench 작업대|kiln 가마|loom 베틀|smelter 용광로|storehouse 창고|well 우물|market 시장|tavern 쉼터|library 도서관|school 학교|theatre 극장|windmill 풍차|smithy 대장간|glasshouse 유리 공방|watchtower 망루|clock_tower 시계탑|floor 땅|climb 올라가는 계단|down 내려가는 계단|bridge 다리|plot 집터|grove 숲|quarry 돌산|pit 흙구덩이|garden 텃밭|pool 연못|mine 광산|tower 탑|arch 아치|tree 나무 한 그루|bench 긴 의자|flag 깃발|lamp 등불|road 새 섬으로 가는 길""".split("|"))
PLACE = {"forest": "숲", "hills": "돌산", "garden": "텃밭", "marsh": "흙구덩이", "lake": "연못", "copper hills": "광산", "grass": "집터"}
DIR = {(-1, 0): "서쪽", (1, 0): "동쪽", (0, -1): "북쪽", (0, 1): "남쪽", (0, 0): "그 자리"}
DAY_TURNS = 44              # 한 번의 활동에서 몸을 쓸 수 있는 시간 (한 턴 15분, 11시간)
ko = lambda k: KO.get(k, k)


def eul(w):
    c = ord(w[-1]) - 44032
    return w + ("을" if 0 <= c < 11172 and c % 28 else "를")


def iga(w):
    c = ord(w[-1]) - 44032 if w else 0
    return f"{w}" + ("이" if 0 <= c < 11172 and c % 28 else "가")


class Cannot(Exception):
    pass


class Hand:
    """한 몬의 몸이 지금 하고 있는 일 묶음."""

    def __init__(self, gen, call):
        self.gen, self.call, self.send, self.turns = gen, call, None, 0
        self.done, self.out = threading.Event(), []


class Body:
    def __init__(self, spec_path, money=None, note=None):
        self.spec_path = spec_path
        self.money = money or (lambda pid, d, why: True)      # 돈은 두뇌(Agentopia)가 가진 저축을 그대로 쓴다
        self.note = note or (lambda *a, **k: None)
        self.lock = threading.RLock()
        self.go = threading.Condition(self.lock)
        self.W = World(json.load(open(spec_path, encoding="utf-8")))
        self.offers, self.fees, self.n_offer = {}, {}, 0
        self.day_no, self.dead, self.speed, self.paused = 0, None, 1, False
        self._reset()
        threading.Thread(target=self._life, daemon=True).start()

    def _reset(self):
        self.hands, self.pose, self.last, self.seen = {}, {}, {}, {}
        self.states, self.sent, self.news = deque(maxlen=900), {}, []
        self.epoch, self._pk = time.time(), None
        with self.lock:
            self._push([])

    # ---------------------------------------------------------------- 저장
    def save(self, path):
        with self.lock:
            blob = pickle.dumps({"w": self.W, "offers": self.offers, "fees": self.fees, "n": self.n_offer, "day": self.day_no})
        with open(path + ".tmp", "wb") as f:
            f.write(blob)
        import os
        os.replace(path + ".tmp", path)

    def load(self, path):
        with open(path, "rb") as f:
            d = pickle.load(f)
        with self.lock:
            self.W, self.offers, self.fees, self.n_offer, self.day_no = d["w"], d["offers"], d["fees"], d["n"], d["day"]
            self._reset()

    # ---------------------------------------------------------------- 시간
    def _life(self):
        while True:
            with self.lock:
                while self.paused or not self.hands:
                    self.go.wait(1)
                try:
                    self._tick()
                except Exception as e:                        # 몸이 고장 나면 조용히 넘어가지 않고 멈춘다
                    import traceback
                    self.dead = traceback.format_exc()
                    for h in self.hands.values():
                        h.out.append("몸 엔진이 멈췄다: " + repr(e))
                        h.done.set()
                    self.hands.clear()
                    self.paused = True
            time.sleep({1: .55, 2: .2, 3: .03}[self.speed])

    def _tick(self):
        W = self.W
        for p in W.people.values():
            p.energy = MAX_ENERGY                             # 피로는 두뇌의 '체력'이 맡는다
        for pid, h in list(self.hands.items()):
            try:
                act = h.gen.send(h.send)
                h.send = None
            except StopIteration:
                self._finish(pid, h)
                continue
            h.turns += 1
            if act is None:
                h.send = (None, [])
                continue
            err = W.submit(pid, act)
            self.last[pid] = act
            h.send = (err, [])
        events = W.resolve_turn()
        for e in events:
            h = self.hands.get(e["actor"])
            if h and h.send:
                if e["kind"] == "action_rejected":
                    h.send = (e["data"]["error"], h.send[1])
                h.send[1].append(e)
        self._push(events)

    def _finish(self, pid, h):
        self.hands.pop(pid, None)
        self.last.pop(pid, None)
        h.done.set()

    def new_day(self):
        """다음 날 아침까지 세상만 흐른다 (나무와 돌이 다시 차오른다)."""
        with self.lock:
            left = self.W.day_length - self.W.turn % self.W.day_length
            for _ in range(left if self.day_no else 0):
                self.W.resolve_turn()
            self.day_no += 1
            self._push([])

    # ---------------------------------------------------------------- 몬
    def spawn(self, pid, name, region=0):
        with self.lock:
            if pid in self.W.people:
                return
            st = land.state(self.W)
            n = region if region in st["open"] else st["open"][-1]
            free = [p for p, c in st["cells"].items() if c["n"] == n and c["t"] == "f"]
            pos = free[len([1 for q in self.W.people.values() if tuple(q.pos) in free]) % len(free)]
            self.W.add_person(Person(id=pid, name=name, pos=pos, inventory={"wood": 6, "stone": 6},
                                     known_recipes=set(self.W.recipes), capacity=20))
            self._push([])

    def pid_of(self, name):
        return next((p.id for p in self.W.people.values() if p.name == name), None)

    def name_of(self, pid):
        p = self.W.people.get(pid)
        return p.name if p else None

    def set_pose(self, pid, kind=None, why="", call=None):
        with self.lock:
            if kind:
                self.pose[pid] = (kind, why, call)
            else:
                self.pose.pop(pid, None)
            self._push([])

    # ---------------------------------------------------------------- 자리 이름
    def places(self):
        """{이름: {pos, kind, ...}}. 이름은 만들어진 순서대로 붙고 바뀌지 않는다."""
        W, st = self.W, land.state(self.W)
        key = (st["ver"], len(W.buildings))
        if getattr(self, "_pk", None) == key:
            return self._pv
        out, num = {}, {}
        maker = {}
        for n, rows in st["rows"].items():
            bx, by, _ = land.base(n)
            for r in rows:
                maker[(r[1] + bx, r[2] + by)] = f"p{r[15]}" if r[15] >= 0 else None
        for pos, c in st["cells"].items():
            t = W.tiles[pos]
            k = PLACE.get(t.terrain)
            if c.get("root"):
                name = "첫돌" if not c["n"] else f"첫돌{c['n'] + 1}"
                out[name] = {"pos": pos, "kind": "root", "n": c["n"], "by": None}
            elif k:
                num[k] = num.get(k, 0) + 1
                out[f"{k}{num[k]}"] = {"pos": pos, "kind": t.terrain, "n": c["n"], "by": maker.get(pos)}
        self._pk, self._pv = key, out
        return out

    def place_at(self, pos):
        return next((k for k, v in self.places().items() if v["pos"] == tuple(pos)), None)

    def home(self, pid):
        return next((b for b in self.W.buildings.values() if b.type == "hut" and b.owner_id == pid), None)

    def steps(self, a, b):
        cells, a, b = land.state(self.W)["cells"], tuple(a), tuple(b)
        seen, q = {a: 0}, [a]
        for c in q:
            if c == b:
                return seen[c]
            for e in cells.get(c, {"nb": []})["nb"]:
                if e not in seen:
                    seen[e] = seen[c] + 1
                    q.append(e)
        return None

    def find(self, name, pid):
        name = str(name or "").strip().strip("'\"")
        if name.startswith("home/"):
            who = self.pid_of(name[5:]) or pid
            h = self.home(who)
            return tuple(h.pos) if h else self.places()["첫돌"]["pos"]
        if name in ("집", "우리 집", "내 집"):
            h = self.home(pid)
            if not h:
                raise Cannot("아직 내 집이 없다")
            return tuple(h.pos)
        v = self.places().get(name) or self.places().get(name.replace(" ", ""))
        if v:
            return tuple(v["pos"])
        who = self.pid_of(name)
        if who:
            return tuple(self.W.people[who].pos)
        for b in self.W.buildings.values():
            if name in (b.type, ko(b.type)):
                return tuple(b.pos)
        raise Cannot(f"'{name}'라는 곳은 없다. 있는 곳: " + ", ".join(list(self.places())[:30]))

    # ---------------------------------------------------------------- 몬이 보는 세상 (사실만)
    def spot_list(self, n):
        out, i = {}, 0
        for k in land.PIECES:
            if k == "road":
                continue
            for o in land.spots(self.W, n, k):
                i += 1
                r = o["rows"][-1]
                r0 = o["rows"][0]
                out[f"s{i}"] = (k, tuple(o["from"]), [r[1], r[2]], (r0[1] - r0[4], r0[2] - r0[5]), r[3])
        return out

    def situation(self, pid, brief=False):
        with self.lock:
            W, p, st = self.W, self.W.people[pid], land.state(self.W)
            c = st["cells"].get(tuple(p.pos))
            n = c["n"] if c else 0
            gl = lambda d: ", ".join(f"{ko(k)}({k}) {v}" for k, v in d.items() if v) or "없음"
            L = ["## 실제 세상 (엔진이 잰 사실. 여기 없는 땅, 건물, 재료는 존재하지 않는다)",
                 f"- 내 위치: {self.place_at(p.pos) or '길 위'} ({n + 1}번째 섬, 높이 {round(land.height_of(W, p.pos), 1)}층)",
                 f"- 들고 있는 재료: {gl(p.inventory)} (모두 {p.total_items()}개, 최대 {p.capacity}개)",
                 f"- 내 건물: " + (", ".join(f"{ko(b.type)}({self.place_at(b.pos)})" for b in W.buildings.values() if b.owner_id == pid) or "없음")]
            mine = [k for k, v in self.places().items() if v["by"] == pid]
            L.append("- 내가 만들어서 내 것인 땅: " + (", ".join(mine) or "없음"))
            L.append("- 재료를 캘 수 있는 곳:")
            for k, v in self.places().items():
                t = W.tiles[v["pos"]]
                if t.resources or v["kind"] in ("forest", "hills", "garden", "marsh", "copper hills"):
                    if v["kind"] == "lake":
                        continue
                    s = self.steps(p.pos, v["pos"])
                    own = "주인 없음" if not v["by"] else "내 것" if v["by"] == pid else f"주인 {self.name_of(v['by'])}"
                    fee = self.fees.get(k, 0)
                    L.append(f"    - {k}: {gl(t.resources)}; {'갈 길 없음' if s is None else f'{s}걸음'}; {own}" + (f", 1개 캘 때마다 {fee}원" if fee else ""))
            b = [f"{self.place_at(q.pos)}에 {self.name_of(q.owner_id) or '주인 없는'}의 {ko(q.type)}" for q in W.buildings.values()]
            L.append("- 서 있는 건물: " + (", ".join(b) or "아무것도 없음"))
            free = [k for k, v in self.places().items() if v["kind"] == "grass" and W.tiles[v["pos"]].building_id is None]
            L.append("- 빈 집터(건물은 여기에만 지을 수 있다): " + (", ".join(free) or "없음. 집터(plot)를 먼저 만들어야 한다"))
            others = [f"{q.name}({self.place_at(q.pos) or '길 위'}, {n2(self.doing(q.id))})" for q in W.people.values() if q.id != pid and q.alive]
            L.append("- 다른 몬: " + (", ".join(others) or "아무도 없음"))
            L.append("- 장터에 나온 것: " + ("; ".join(self.offer_text(k) for k in self.offers) or "없음"))
            if brief:
                return "\n".join(L)
            L.append("- 새 땅을 붙일 수 있는 자리 (조각: 드는 재료: 자리 번호=어디에서 어느 쪽, 새 조각의 높이):")
            by = {}
            self.seen[pid] = self.spot_list(n)
            for s, (k, frm, to, d, h) in self.seen[pid].items():
                by.setdefault(k, []).append(f"{s}={self.place_at(frm) or f'{frm[0]}-{frm[1]} 칸'} {DIR.get(d, '')} {h:g}층")
            for k, d in land.PIECES.items():
                if k == "road":
                    m = land.next_road(W)
                    if m:
                        L.append(f"    - road {ko(k)}: {gl(land.road_cost(m, st['road'].get(m, 0)))}: 자리 번호 필요 없음 ({m + 1}번째 섬까지 7칸 중 {st['road'].get(m, 0)}칸 놓임)")
                    continue
                L.append(f"    - {k} {ko(k)}: {gl(d['cost'])}: " + ("; ".join(by[k]) if k in by else "지금은 붙일 자리가 없음 (floor나 climb로 넓히면 생긴다)"))
            for kind, t in (("building", "지을 수 있는 건물"), ("item", "만들 수 있는 물건")):
                L.append(f"- {t}: " + "; ".join(f"{r.name} {ko(r.name)}={'+'.join(f'{ko(a)}{q}' for a, q in r.cost.items())}" + (f"({ko(r.station)} 옆에서)" if r.station else "") for r in W.recipes.values() if r.kind == kind))
            return "\n".join(L)

    def doing(self, pid):
        a, q = self.last.get(pid), self.pose.get(pid)
        return ko_act(a) if a else q[0] if q else "쉼"

    def offer_text(self, k):
        o = self.offers[k]
        w = f"{ko(o['item'])}({o['item']}) {o['amount']}개, 모두 {o['price']}원"
        return f"{k}: {iga(self.name_of(o['by']))} {w}에 " + ("팔려고 함" if o["sell"] else "사려고 함")

    # ---------------------------------------------------------------- 행동
    def do(self, pid, acts, call=None):
        """행동들을 차례로 실제로 해 본다. 끝날 때까지 기다렸다가 결과 글을 돌려준다."""
        if pid not in self.W.people:
            return ["몸이 아직 세상에 없다"]
        h = Hand(None, call)
        h.gen = self._script(pid, acts, h)
        with self.lock:
            self.hands[pid] = h
            self.go.notify_all()
        h.done.wait()
        return h.out

    def _script(self, pid, acts, h):
        yield None
        for a in acts:
            fn = getattr(self, "_a_" + a["type"], None)
            why = str(a["args"].get("why") or "")[:120]
            text = f"{a['type']}({', '.join(f'{k}={v}' for k, v in a['args'].items() if k != 'why')})"
            if h.turns >= DAY_TURNS:
                h.out.append(f"{text}: 못 함. 해가 저물었다")
                continue
            if fn is None:
                h.out.append(f"{text}: 못 함. 그런 행동은 없다")
                continue
            try:
                r = yield from fn(self.W.people[pid], a["args"], why, h)
                h.out.append(f"{text}: 성공. {r}")
            except Cannot as e:
                h.out.append(f"{text}: 못 함. {e}")
            except (KeyError, TypeError, ValueError) as e:
                h.out.append(f"{text}: 못 함. 적은 내용이 맞지 않다 ({e})")

    def _walk(self, p, to, why, h):
        to = tuple(to)
        while tuple(p.pos) != to:
            d = land.way(self.W, p.pos, to)
            if d is None:
                raise Cannot("그곳까지 이어진 길이 없다")
            err, _ = yield Action("move", {"dir": d}, why)
            if err:
                raise Cannot(say(err))
            if h.turns >= DAY_TURNS:
                raise Cannot("가는 길에 해가 저물었다")

    def _a_go(self, p, a, why, h):
        to = self.find(a.get("place"), p.id)
        yield from self._walk(p, to, why, h)
        return f"{self.place_at(p.pos) or '그곳'}에 도착했다"

    def _a_gather(self, p, a, why, h):
        res, want = code(a["resource"]), int(a.get("amount") or 3)
        if want < 1:
            raise Cannot("몇 개인지 1 이상으로 적어야 한다")
        if res not in self.W.resource_types:
            raise Cannot(f"'{a['resource']}'라는 재료는 없다")
        if a.get("place"):
            to = self.find(a["place"], p.id)
        elif self.W.tiles[tuple(p.pos)].resources.get(res):
            to = tuple(p.pos)
        else:
            raise Cannot("어디에서 캘지 place를 적어야 한다")
        yield from self._walk(p, to, why, h)
        name, got, paid = self.place_at(p.pos), 0, 0
        v = self.places().get(name) or {}
        owner, fee = v.get("by"), self.fees.get(name, 0)
        while got < want and h.turns < DAY_TURNS:
            before = p.count(res)
            if owner and owner != p.id and fee and not self.money(p.id, -fee, f"{name} 이용료"):
                if got:
                    break
                raise Cannot(f"이용료 {fee}원이 없다")
            err, _ = yield Action("gather", {"resource": res}, why)
            n = p.count(res) - before
            if owner and owner != p.id and fee:
                if n <= 0:
                    self.money(p.id, fee, "돌려받음")
                else:
                    self.money(owner, fee, f"{name} 이용료를 받음")
                    paid += fee
            if n <= 0:
                if got:
                    break
                raise Cannot(say(err) if err else f"{name}에 {eul(ko(res)).replace('을', '').replace('를', '')} 남은 것이 없다")
            got += n
        short = "" if got >= want else " (더 남은 것이 없거나 더 들 수 없어서 여기까지)"
        if paid:
            self.note("trade", p.id, {"text": f"{self.name_of(owner)}의 {name}에서 {ko(res)} {got}개를 캐고 {paid}원을 냈다", "money": paid}, h.call)
        return f"{name}에서 {ko(res)} {got}개를 얻었다" + (f" (주인 {self.name_of(owner)}에게 {paid}원 냄)" if paid else "") + f"{short}. 지금 {p.count(res)}개"

    def _a_lay_land(self, p, a, why, h):
        k = code(a["piece"])
        if k not in land.PIECES:
            raise Cannot(f"'{a['piece']}'라는 땅 조각은 없다")
        st = land.state(self.W)
        if k == "road":
            m = land.next_road(self.W)
            if m is None:
                raise Cannot("하늘이 여기서 끝난다")
            frm, prm = land.road_from(self.W, m), {"piece": "road"}
        else:
            c = st["cells"].get(tuple(p.pos))
            S = self.seen.get(p.id) or self.spot_list(c["n"] if c else 0)      # 몬이 보고 말한 그 번호표
            s = str(a.get("spot") or "").strip()
            if s not in S:
                raise Cannot(f"자리 번호 '{s}'는 없다. {k}의 자리: " + (", ".join(q for q, v in S.items() if v[0] == k) or "지금은 없음"))
            if S[s][0] != k:
                raise Cannot(f"{s}는 {S[s][0]}를 놓는 자리다. {k}의 자리: " + (", ".join(q for q, v in S.items() if v[0] == k) or "지금은 없음"))
            frm, prm = S[s][1], {"piece": k, "to": S[s][2]}
        lack = {q: v - p.count(q) for q, v in land.cost(self.W, p, k).items() if p.count(q) < v}
        if lack:
            raise Cannot("재료가 모자라다: " + ", ".join(f"{ko(q)} {v}개 더" for q, v in lack.items()))
        yield from self._walk(p, frm, why, h)
        while True:
            err, ev = yield Action("lay_land", prm, why)
            if err:
                raise Cannot(say(err))
            done = next((e for e in ev if e["kind"] == "land_laid"), None)
            if done:
                nm = self.place_at(done["data"]["pos"])
                self.news.append((p.id, f"{iga(p.name)} {eul(ko(k))} 놓았어요", why, h.call))
                if k in ("grove", "quarry", "garden", "pit", "mine", "plot"):
                    return f"{iga(nm)} 생겼고 내 것이 되었다"
                return f"{eul(ko(k))} 놓았다"
            if h.turns >= DAY_TURNS + 14:
                raise Cannot("해가 저물어 끝내지 못했다")

    def _a_build(self, p, a, why, h):
        t = code(a.get("type") or a.get("building"))
        r = self.W.recipes.get(t)
        if not r or r.kind != "building":
            raise Cannot(f"'{t}'라는 건물은 없다")
        to = self.find(a["place"], p.id)
        if self.W.tiles[to].terrain != "grass":
            raise Cannot("건물은 집터에만 지을 수 있다")
        if self.W.tiles[to].building_id:
            raise Cannot("그 집터에는 이미 건물이 있다")
        lack = {q: v - p.count(q) for q, v in r.cost.items() if p.count(q) < v}
        if lack:
            raise Cannot("재료가 모자라다: " + ", ".join(f"{ko(q)} {v}개 더" for q, v in lack.items()))
        yield from self._walk(p, to, why, h)
        for _ in range(3):                                   # 짓는 동안의 시간
            yield Action("wait", {}, why)
        err, ev = yield Action("build", {"type": t}, why)
        if err:
            raise Cannot(say(err))
        self.news.append((p.id, f"{iga(p.name)} {eul(ko(t))} 지었어요", why, h.call))
        return f"{self.place_at(to)}에 {eul(ko(t))} 지었고 내 것이 되었다"

    def _a_craft(self, p, a, why, h):
        t, n = code(a["item"]), max(1, min(8, int(a.get("count") or a.get("amount") or 1)))
        r = self.W.recipes.get(t)
        if not r or r.kind != "item":
            raise Cannot(f"'{a['item']}'라는 물건은 만들 수 없다")
        if r.station:
            near = [(s, tuple(b.pos)) for b in self.W.buildings.values() if b.type == r.station and (s := self.steps(p.pos, b.pos)) is not None]
            if not near:
                raise Cannot(f"{ko(r.station)}가 있어야 한다. 갈 수 있는 곳에는 없다")
            yield from self._walk(p, min(near)[1], why, h)
        made = 0
        for _ in range(n):
            lack = {q: v - p.count(q) for q, v in r.cost.items() if p.count(q) < v}
            if lack:
                if made:
                    break
                raise Cannot("재료가 모자라다: " + ", ".join(f"{ko(q)} {v}개 더" for q, v in lack.items()))
            yield Action("wait", {}, why)
            err, _ = yield Action("craft", {"item": t}, why)
            if err:
                raise Cannot(say(err))
            made += 1
        return f"{ko(t)} {made}개를 만들었다. 지금 {p.count(t)}개"

    def _offer(self, p, a, h, sell):
        item, n, price = code(a["item"]), int(a["amount"]), int(a["price"])
        if n < 1 or price < 0:
            raise Cannot("개수는 1 이상, 값은 0 이상이어야 한다")
        if item not in self.W.resource_types and item not in self.W.recipes:
            raise Cannot(f"'{a['item']}'라는 물건은 없다")
        if sell and p.count(item) < n:
            raise Cannot(f"{iga(ko(item))} {p.count(item)}개뿐이다")
        self.n_offer += 1
        k = f"o{self.n_offer}"
        self.offers[k] = {"by": p.id, "item": item, "amount": n, "price": price, "sell": sell, "day": self.day_no}
        self.note("trade", p.id, {"text": "장터: " + self.offer_text(k)}, h.call)
        yield None
        return f"장터에 올렸다 ({self.offer_text(k)}). 누가 받아야 돈과 물건이 바뀐다"

    def _a_sell(self, p, a, why, h):
        return (yield from self._offer(p, a, h, True))

    def _a_want(self, p, a, why, h):
        return (yield from self._offer(p, a, h, False))

    def _a_cancel_offer(self, p, a, why, h):
        k = str(a["offer"]).strip()
        if k not in self.offers or self.offers[k]["by"] != p.id:
            raise Cannot("내가 올린 것이 아니다")
        self.offers.pop(k)
        yield None
        return "장터에서 내렸다"

    def _a_deal(self, p, a, why, h):
        k = str(a["offer"]).strip()
        o = self.offers.get(k)
        if not o:
            raise Cannot(f"장터에 {k}가 없다. 이미 팔렸을 수 있다")
        if o["by"] == p.id:
            raise Cannot("내가 올린 것이다")
        q = self.W.people[o["by"]]
        yield from self._walk(p, q.pos, why, h)
        if self.offers.get(k) is not o:
            raise Cannot("가는 사이에 다른 몬이 먼저 거래했다")
        giver, taker = (q, p) if o["sell"] else (p, q)
        if giver.count(o["item"]) < o["amount"]:
            raise Cannot(f"{giver.name}에게 {iga(ko(o['item']))} 모자라다")
        if taker.space() < o["amount"]:
            raise Cannot(f"{iga(taker.name)} 더 들 수 없다")
        if not self.money(taker.id, -o["price"], f"{ko(o['item'])} 값"):
            raise Cannot(f"{taker.name}에게 돈 {o['price']}원이 없다")
        self.money(giver.id, o["price"], f"{ko(o['item'])} 값을 받음")
        giver.remove(o["item"], o["amount"])
        taker.add(o["item"], o["amount"])
        self.offers.pop(k)
        t = f"{iga(giver.name)} {taker.name}에게 {ko(o['item'])} {o['amount']}개를 {o['price']}원에 팔았다"
        self.note("trade", p.id, {"text": t, "money": o["price"], "with": q.name}, h.call)
        self.news.append((p.id, t.replace("팔았다", "팔았어요"), why, h.call))
        yield None
        return t

    def _a_give(self, p, a, why, h):
        who = self.pid_of(str(a["to"]).strip())
        item, n = code(a["item"]), int(a.get("amount") or 1)
        if not who or who == p.id:
            raise Cannot(f"'{a['to']}'라는 몬은 없다")
        q = self.W.people[who]
        yield from self._walk(p, q.pos, why, h)
        if n < 1 or p.count(item) < n or q.space() < n:
            raise Cannot("줄 것이 모자라거나 상대가 더 들 수 없다")
        p.remove(item, n)
        q.add(item, n)
        self.note("trade", p.id, {"text": f"{iga(p.name)} {q.name}에게 {ko(item)} {n}개를 그냥 주었다", "with": q.name}, h.call)
        return f"{q.name}에게 {ko(item)} {n}개를 주었다"

    def _a_drop(self, p, a, why, h):
        item, n = code(a["item"]), int(a.get("amount") or 1)
        if n < 1 or p.count(item) < n:
            raise Cannot(f"{iga(ko(item))} {p.count(item)}개뿐이다")
        p.remove(item, n)
        yield None
        return f"{ko(item)} {n}개를 버렸다"

    def _a_fee(self, p, a, why, h):
        name = str(a["place"]).strip()
        v = self.places().get(name)
        if not v or v["by"] != p.id:
            raise Cannot("내가 만든 땅에만 이용료를 정할 수 있다")
        self.fees[name] = max(0, int(a["price"]))
        self.note("trade", p.id, {"text": f"{iga(p.name)} {name} 이용료를 1개에 {self.fees[name]}원으로 정했다"}, h.call)
        yield None
        return f"{name}에서 남이 1개 캘 때마다 {self.fees[name]}원을 받는다"

    # ---------------------------------------------------------------- 화면에 보낼 상태
    def _key(self, pos):
        c = land.state(self.W)["cells"].get(tuple(pos))
        return f"{c['n']},{c['x']},{c['z']}" if c else ""

    def _folk(self):
        W, out = self.W, []
        for pid, p in W.people.items():
            a, q, h = self.last.get(pid), self.pose.get(pid), self.hands.get(pid)
            kind, what, why, call = "wait", "", "", None
            if a:
                kind, why, call = a.type, a.reason, h.call if h else None
                what = next((a.params[k] for k in ("resource", "item", "type", "piece") if isinstance(a.params.get(k), str)), "")
            elif q:
                kind, why, call = q
            inv = sorted(((n, k) for k, n in p.inventory.items() if n > 0), reverse=True)[:3]
            out.append([pid, self._key(p.pos), 0, kind, what, why, 0, inv, 0, 0, "", p.name, call])
        return out

    def _state(self, rows, news):
        W, st = self.W, land.state(self.W)
        wx = W.weather
        return {"t": len(self.states) + getattr(self, "_base", 0), "d": max(1, self.day_no), "hr": round(clock.hour(W), 2),
                "rain": bool(wx and wx.raining), "se": ecology.season(W)[0], "f": self._folk(),
                "b": [[b.id, b.type, self._key(b.pos), b.material or "", b.owner_id or ""] for b in W.buildings.values()],
                "si": [], "wk": [[pid, *w] for pid in list(self.hands) if (w := land.work_of(W, W.people[pid]))],
                "rows": rows, "road": dict(st["road"]), "open": len(st["open"]), "v": [], "nw": news}

    def _push(self, events):
        rows = {}
        for n, r in land.state(self.W)["rows"].items():
            k = self.sent.get(n)
            if k is None or len(r) > k:
                rows[n] = [list(x) for x in r[k or 0:]]
                self.sent[n] = len(r)
        news = [{"k": "mon", "id": pid, "t": t, "why": why, "call": call, "at": self._key(self.W.people[pid].pos)} for pid, t, why, call in self.news]
        self.news = []
        self.seq = getattr(self, "seq", 0) + 1
        s = self._state(rows, news)
        s["t"] = self.seq
        self.states.append(s)
        self.go.notify_all()

    def full(self):
        with self.lock:
            s = self._state({n: [list(x) for x in r] for n, r in land.state(self.W)["rows"].items()}, [])
            s["t"] = self.seq
            return s

    def after(self, t, wait=15):
        """t번 다음 상태. 없으면 생길 때까지 기다린다. 너무 뒤처졌으면 None (처음부터 다시 받는다)."""
        end = time.time() + wait
        with self.lock:
            while True:
                if self.states and t < self.states[0]["t"] - 1 or t > self.seq:
                    return None
                s = next((s for s in self.states if s["t"] == t + 1), None)
                if s:
                    return s
                left = end - time.time()
                if left <= 0:
                    return {}
                self.go.wait(left)


def code(x):
    x = str(x or "").strip().strip("'\"")
    if x in KO:
        return x
    return next((k for k, v in KO.items() if v == x), x.lower().replace(" ", "_"))


def n2(x):
    return x or "쉼"


def ko_act(a):
    w = next((a.params[k] for k in ("resource", "item", "type", "piece") if isinstance(a.params.get(k), str)), "")
    return {"move": "걷는 중", "gather": f"{ko(w)} 캐는 중", "craft": f"{ko(w)} 만드는 중", "build": f"{ko(w)} 짓는 중", "lay_land": f"{ko(w)} 놓는 중"}.get(a.type, "일하는 중")


def say(err):
    e = str(err)
    for a, b in (("inventory full", "더 들 수 없다"), ("no ", "그 재료가 여기에 없다"), ("you need", "재료나 도구가 모자라다"), ("can't be joined", "그 자리에는 붙일 수 없다"),
                 ("missing materials", "재료가 모자라다"), ("already", "이미 건물이 있다"), ("needs a", "필요한 시설이 가까이 없다")):
        if a in e:
            return f"{b} ({e})"
    return e
