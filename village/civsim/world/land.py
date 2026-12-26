"""Land that people build, one piece at a time (spec `land`; added for the game 이어지는 공간, not part of civsim).

There is no ground at the start except a few pieces per band: everything else is open sky. A piece of land is built
like a building: somebody gathers what it takes, walks to the edge and lays it (`lay_land {piece}`). What a piece is
decides what can be had there: a grove gives wood, a quarry stone, a garden food, and a plot is ground to build on.

Where a piece may go follows the rules of the game's own drawing (ported line for line in spirit from its layout
code): the square grid is seen from one corner, so nothing may hide something behind it; levels are joined by stairs;
arms are carried over the sky by bridges; and a village never walls in its own way up. People walk only where two
pieces are joined, so a cliff is a cliff.

Each region n of the world is a small monument round its first stone; a road of seven pieces leads to the next one.
State is plain data on the world (`world.land`), so checkpoints keep it. No use of world.rng.
"""
from __future__ import annotations

import math

LINK, R, DEEP, HIGH = 8, 3, 64, 38
OX, OY, WIDTH, HEIGHT, MAX_N = 36, 98, 94, 108, 12
D4 = {"w": (-1, 0), "n": (0, -1), "e": (1, 0), "s": (0, 1)}
OPP = {"w": "e", "e": "w", "n": "s", "s": "n"}
SKY = "sky"

# piece -> what it takes, how many hours it takes, the terrain it becomes, what must be known first
PIECES = {
    "floor":  {"cost": {"stone": 2}, "hours": 1.0},
    "climb":  {"cost": {"stone": 4}, "hours": 1.5},
    "down":   {"cost": {"stone": 4}, "hours": 1.5},
    "bridge": {"cost": {"wood": 4, "stone": 1}, "hours": 1.5},
    "plot":   {"cost": {"stone": 2}, "hours": 1.0, "sym": "G"},
    "grove":  {"cost": {"wood": 2, "stone": 1}, "hours": 1.5, "sym": "F"},
    "quarry": {"cost": {"wood": 3}, "hours": 1.5, "sym": "H"},
    "pit":    {"cost": {"wood": 2, "stone": 1}, "hours": 1.5, "sym": "M"},
    "garden": {"cost": {"wood": 1, "stone": 1}, "hours": 1.0, "sym": "g"},
    "pool":   {"cost": {"stone": 3}, "hours": 1.5, "sym": "l"},
    "mine":   {"cost": {"wood": 4, "stone": 2}, "hours": 2.0, "sym": "C", "known": ""},
    "tower":  {"cost": {"stone": 6}, "hours": 3.0, "beauty": True},
    "arch":   {"cost": {"stone": 3}, "hours": 1.5, "beauty": True},
    "tree":   {"cost": {"wood": 1}, "hours": 0.5, "beauty": True},
    "bench":  {"cost": {"wood": 2}, "hours": 0.5, "beauty": True},
    "flag":   {"cost": {"wood": 1, "fiber": 1}, "hours": 0.5, "beauty": True},
    "lamp":   {"cost": {"stone": 1, "wood": 1}, "hours": 0.5, "beauty": True},
    "road":   {"cost": {"stone": 3, "wood": 1}, "hours": 1.0},
}
TERRAIN = {
    ".": {"name": SKY, "walkable": False, "buildable": False, "resources": {}},
    "p": {"name": "paving", "walkable": True, "buildable": False, "resources": {}},
    "G": {"name": "grass", "walkable": True, "buildable": True, "resources": {}},
    "F": {"name": "forest", "walkable": True, "buildable": False,
          "resources": {"wood": 12, "fiber": 3, "mushrooms": 1, "herbs": 1}},
    "H": {"name": "hills", "walkable": True, "buildable": False, "resources": {"stone": 12, "flint": 3}},
    "M": {"name": "marsh", "walkable": True, "buildable": False, "resources": {"clay": 6, "reeds": 4, "ochre": 1}},
    "g": {"name": "garden", "walkable": True, "buildable": False,
          "resources": {"berries": 5, "roots": 2, "grain": 2, "fiber": 2, "herbs": 1}},
    "l": {"name": "lake", "walkable": False, "buildable": False, "resources": {"fish": 5}},
    "C": {"name": "copper hills", "walkable": True, "buildable": False,
          "resources": {"copper_ore": 4, "tin": 2, "iron": 3, "stone": 3}},
}
EVERY = {"wood": 2, "stone": 1, "flint": 4, "clay": 3, "berries": 3, "copper_ore": 6, "tin": 10, "iron": 8}   # legacy ticks
TALL = {"grove": .75, "quarry": .3, "pit": .2, "garden": 0, "pool": 0, "mine": .75}    # storeys above the ground
FLATS = ("tree", "bench", "flag", "lamp")


def enabled(world) -> bool:
    return bool(world.spec.get("land"))


def _h(*a) -> float:
    s = math.sin(a[0] * 127.1 + a[1] * 311.7 + (a[2] if len(a) > 2 else 0) * 74.7) * 43758.5
    return s - math.floor(s)


def base(n: int) -> tuple[int, int, int]:
    """Where region n's first stone is on the world's grid, and its height in storeys."""
    o, h = n % 2, n >> 1
    return OX + h * LINK, OY - (h + o) * LINK, o * 2


def out_dir(n: int):
    """The way the road from region n to n+1 goes, and whether it climbs or falls."""
    return ((1, 0), -1) if n % 2 else ((0, -1), 1)


def region_of(pos):
    best = None
    for n in range(MAX_N):
        bx, by, _ = base(n)
        x, z = pos[0] - bx, pos[1] - by
        if inside(x, z):
            d = abs(x) + abs(z)
            if best is None or d < best[0]:
                best = (d, n)
    return best[1] if best else None


def inside(x, z) -> bool:
    return (abs(x) <= R and abs(z) <= R) or (x <= R and z <= R and abs(x - z) <= 3 and -DEEP <= x + z < 0)


# ---------------------------------------------------------------- state

def state(world) -> dict:
    return world.__dict__["land"]


def setup(world) -> None:
    """A new world: the bands' first pieces, and the road between them."""
    st = world.__dict__["land"] = {"cells": {}, "rows": {}, "road": {}, "ver": 0, "open": [], "made": 0}
    bands = int(world.spec["land"].get("bands", 2))
    for n in range(bands):
        _open(world, n)
        if n:
            st["road"][n] = 7
            _road_cells(world, n)
        for k in START:
            for _ in range(8):
                o = pick(world, n, k)
                if o:
                    break
                more = pick(world, n, "floor") or pick(world, n, "climb") or pick(world, n, "bridge")   # no room: make some
                if not more:
                    break
                _lay(world, n, more, None)
            if o:
                _lay(world, n, o, None)


START = ("floor", "grove", "quarry")      # 첫 돌 곁에 나무와 돌 한 곳씩만. 나머지는 전부 몬이 짓는다


def _open(world, n: int) -> None:
    st = state(world)
    if n in st["open"]:
        return
    st["open"].append(n)
    bx, by, bh = base(n)
    st["rows"][n] = []
    st["cells"][(bx, by)] = {"n": n, "x": 0, "z": 0, "h": 0, "t": "f", "nb": [], "root": 1, "tall": 0, "deco": 0}
    _terrain(world, (bx, by), "p")
    st["ver"] += 1


def _terrain(world, pos, sym) -> None:
    t, tile = world.terrain_types[sym], world.tiles[pos]
    tile.terrain, tile.resources, tile.max_resources = t.name, dict(t.resources), dict(t.resources)
    tile.regen_every = {k: v for k, v in EVERY.items() if k in t.resources}
    world._ticking = None


def road_path(n: int):
    """The seven pieces that join region n-1 to n: (pos, kind, storey below, storey above it leads to)."""
    (dx, dz), s = out_dir(n - 1)
    bx, by, bh = base(n - 1)
    h, out = bh, []
    for i in range(1, LINK):
        k = "s" if i in (2, 6) else "b" if i == 4 else "f"
        a = h
        if k == "s":
            h += s
        out.append(((bx + dx * i, by + dz * i), k, a, h))
    return out


def _road_cells(world, n: int) -> None:
    """The road's pieces laid so far, joined up; the last one is region n's gate."""
    st, done = state(world), state(world)["road"].get(n, 0)
    last = base(n - 1)[:2]
    for i, (pos, k, a, b) in enumerate(road_path(n)[:done]):
        if pos not in st["cells"]:
            nn = n if i == 6 else n - 1
            bx, by, bh = base(nn)
            st["cells"][pos] = {"n": nn, "x": pos[0] - bx, "z": pos[1] - by, "h": (a + b) / 2 - bh, "t": k, "nb": [],
                                "road": 1, "gate": int(i == 6), "tall": 0, "deco": 1}
            _terrain(world, pos, "p")
            _join(world, last, pos)
        last = pos
    if done >= 7:
        _open(world, n)
        _join(world, last, base(n)[:2])
    st["ver"] += 1


def _join(world, a, b) -> None:
    c = state(world)["cells"]
    if b not in c[a]["nb"]:
        c[a]["nb"].append(b)
    if a not in c[b]["nb"]:
        c[b]["nb"].append(a)


def linked(world, a, b) -> bool:
    c = state(world)["cells"].get(tuple(a))
    return c is not None and tuple(b) in c["nb"]


def height_of(world, pos) -> float:
    c = state(world)["cells"].get(tuple(pos))
    return 0 if c is None else c["h"] + base(c["n"])[2]


# ---------------------------------------------------------------- where a piece may go

class Plan:
    """One region as it stands: what is taken, what is hidden, and what would hide what."""

    def __init__(self, world, n: int):
        st = state(world)
        bx, by, _ = base(n)
        self.n, self.occ, self.hid = n, {}, set()
        for (gx, gy), c in st["cells"].items():
            if c["n"] == n:
                self.occ[(c["x"], c["z"])] = {**c, "t": "r"} if c.get("road") and not c["gate"] else c
        o = n % 2
        arms = [((1, 0) if o else (0, -1), -1 if o else 1)]
        if n:
            arms.append(((0, 1) if o else (-1, 0), -1 if o else 1))
        for (dx, dz), s in arms:
            for i in (1, 2, 3):
                self.occ.setdefault((dx * i, dz * i), {"x": dx * i, "z": dz * i, "h": s if i > 2 else 0, "t": "r", "tall": 0})
        if not o:
            for x, z in ((-3, -5), (-3, -6), (-2, -5), (-5, -3), (-6, -3), (-5, -2)):
                self.occ.setdefault((x, z), {"x": x, "z": z, "h": 2, "t": "n", "tall": 0})
        for r in st["rows"].get(n, ()):
            if r[0] == "pool" and r[12]:
                self.hid.add((r[1] + 1, r[2]))

    def free(self, x, z) -> bool:
        return inside(x, z) and (x, z) not in self.occ and (x, z) not in self.hid

    def seen(self, x, z, h, tall, me=None) -> bool:
        """Would a piece here hide something behind it, or be hidden by something in front?"""
        at = self.occ.get
        for d in range(1, 17):
            for X, Z, k, back in ((x - d, z - d, d - 1, 1), (x + d, z + d, d - 1, 0), (x - d, z - d + 1, d, 1),
                                  (x - d + 1, z - d, d, 1), (x + d, z + d - 1, d, 0), (x + d - 1, z + d, d, 0)):
                q = at((X, Z))
                if q is None or q is me:
                    continue
                if (h + tall > q["h"] + k) if back else (q["h"] + q.get("tall", 0) > h + k):
                    return False
        return True

    def tops(self):
        return sorted((c for c in self.occ.values() if c["t"] == "f"), key=lambda c: (-c["h"], c["x"] + c["z"]))

    def way_up(self) -> bool:
        """Is there still a way for the village to go on climbing (a few storeys ahead)?"""
        tries = [2500]

        def go(b, k):
            if not k or b["x"] + b["z"] <= 6 - DEEP or b["h"] >= HIGH - 1:
                return True
            tries[0] -= 1
            if tries[0] < 0:
                return False
            for dx, dz in ((-1, 0), (0, -1)):
                x, z, h = b["x"] + dx, b["z"] + dz, b["h"] + 1
                x2, z2 = x + dx, z + dz
                if not self.free(x, z):
                    continue
                if self.free(x2, z2) and self.seen(x2, z2, h, 0, b) and self.seen(x, z, h - 1, 0, b):
                    self.occ[(x, z)] = {"x": x, "z": z, "h": h - .5, "t": "s", "tall": 0}
                    c = self.occ[(x2, z2)] = {"x": x2, "z": z2, "h": h, "t": "f", "tall": 0}
                    ok = go(c, k - 1)
                    del self.occ[(x, z)], self.occ[(x2, z2)]
                    if ok:
                        self.first = ("climb", x, z)            # (set on the way back out: ends as the first step)
                        return True
                if self.seen(x, z, b["h"], 0, b):
                    c = self.occ[(x, z)] = {"x": x, "z": z, "h": b["h"], "t": "f", "tall": 0}
                    ok = go(c, k)
                    del self.occ[(x, z)]
                    if ok:
                        self.first = ("floor", x, z)
                        return True
            return False
        self.first = None
        for c in self.tops()[:16]:
            if go(c, 6):
                return True
        return False


def _row(k, x, z, h, f, j=-1, v=None, a=0, b=0, dx=0, dz=0, side=0, solid=0, u=-1, by=-1):
    return [k, x, z, h, f["x"], f["z"], j, round(_h(x, z, len(k)) if v is None else v, 3), a, b, dx, dz, side, solid, u, by]


def options(world, n: int, kind: str) -> list[dict]:
    """Every place in region n where such a piece can be joined on now: {from, rows, s} (s: how good a place)."""
    P, st = Plan(world, n), state(world)
    out, rows = [], st["rows"].get(n, [])
    near = lambda x, z, k, d=4: any(r[0] == k and abs(r[1] - x) + abs(r[2] - z) < d for r in rows)     # noqa: E731
    level: dict = {}
    for c in P.occ.values():
        if c["t"] == "f":
            level[c["h"]] = level.get(c["h"], 0) + 1
    for b in [c for c in P.occ.values() if c["t"] == "f" and "nb" in c]:
        x0, z0, h0 = b["x"], b["z"], b["h"]
        if kind in FLATS or kind == "arch":
            if b.get("deco") or b.get("root"):
                continue
            if kind == "arch":
                nb = [(p[0] - base(n)[0], p[1] - base(n)[1]) for p in b["nb"]]
                if len(nb) != 2 or not (nb[0][0] == nb[1][0] or nb[0][1] == nb[1][1]) or near(x0, z0, "arch") \
                        or not P.seen(x0, z0, h0, 1.6, b):
                    continue
                out.append({"b": b, "s": h0, "tall": 1.6, "rows": [_row("arch", x0, z0, h0, b, v=int(nb[0][0] != x0))]})
            elif not near(x0, z0, kind) and not near(x0, z0, "tree", 2):
                out.append({"b": b, "s": _h(x0, z0), "tall": .5 if kind == "tree" else .3, "rows": [_row(kind, x0, z0, h0, b)]})
            continue
        for d, (dx, dz) in D4.items():
            x, z, up = x0 + dx, z0 + dz, d in ("w", "n")
            if not P.free(x, z):
                continue
            if kind == "floor":
                if level[h0] < 18 and P.seen(x, z, h0, 0, b):
                    q = sum(1 for ex, ez in D4.values() if (c := P.occ.get((x + ex, z + ez))) and c["t"] == "f" and c["h"] == h0)
                    out.append({"b": b, "s": q * 1.2 - level[h0] * .12 + h0 * .5, "rows": [_row("floor", x, z, h0, b, u=PAVE[int(_h(x, z, 5) * 7)])]})
            elif kind in ("climb", "down", "bridge"):
                x2, z2 = x + dx, z + dz
                h = h0 if kind == "bridge" else h0 + (1 if up else -1)
                if (kind == "climb") != up and kind != "bridge":
                    continue
                if not P.free(x2, z2) or not -2 <= h <= HIGH or not P.seen(x2, z2, h, 0, b) \
                        or not P.seen(x, z, max(h0, h) - (kind != "bridge"), 0, b) or (kind == "bridge" and near(x, z, "bridge")):
                    continue
                k = "bridge" if kind == "bridge" else "stair"
                mid = {"x": x, "z": z}
                out.append({"b": b, "s": h0 * (1.5 if kind == "climb" else -.5), "rows": [
                    _row(k, x, z, (h0 + h) / 2, b, a=h0, b=h, dx=dx, dz=dz, u=int(_h(x, z, 3) * (4 if kind == "bridge" else 3))),
                    _row("floor", x2, z2, h, mid, u=PAVE[int(_h(x2, z2, 5) * 7)])]})
            elif kind == "tower":
                if near(x, z, "roof"):
                    continue
                m = 1 + int(_h(x, z, 9) * 4)
                while m and not P.seen(x, z, h0, .8 + .875 * m, b):
                    m -= 1
                if m:
                    u = int(_h(x, z, 7) * 9) + 10 * int(_h(z, x, 7) * 3)
                    out.append({"b": b, "s": m, "tall": .8 + .875 * m, "rows": [_row("floor", x, z, h0, b, solid=1)]
                                + [_row("tower", x, z, h0, b, j=j, u=u) for j in range(m)] + [_row("roof", x, z, h0, b, j=m, u=u)]})
            elif kind == "plot":
                hi = -1
                for t in (0, .5, 1, 1.4, 2.3):
                    if not P.seen(x, z, h0, t, b):
                        break
                    hi = t
                if hi >= .5:
                    out.append({"b": b, "s": hi * 2 - h0 * .25, "tall": min(hi, 1.0), "rows": [_row("floor", x, z, h0, b, solid=1)]})
            elif kind in TALL:
                if P.seen(x, z, h0, TALL[kind], b):
                    side = int(P.free(x + 1, z)) if kind == "pool" else 0
                    out.append({"b": b, "s": (1.5 if not near(x, z, kind, 3) else 0) + h0 * .3, "tall": TALL[kind], "rows": [
                        _row("floor", x, z, h0, b, solid=1),
                        _row(kind, x, z, h0, b, side=side, u=int(_h(x, z, 2) * 4) if kind == "garden" else -1)]})
    bx, by, _ = base(n)
    for o in out:
        o["from"] = (o["b"]["x"] + bx, o["b"]["z"] + by)
    return out


PAVE = (0, 0, 0, 1, 2, 3, 4)


def pick(world, n: int, kind: str, salt: int = 0, at=None) -> dict | None:
    """The best place for such a piece (from tile `at` if given) that leaves the village a way up."""
    st = state(world)
    key = (st["ver"], n, kind, at)
    memo = world.__dict__.setdefault("_land_memo", {})
    if key in memo:
        return memo[key]
    if len(memo) > 400:
        memo.clear()
    ops = [o for o in options(world, n, kind) if at is None or o["from"] == tuple(at)]
    if kind == "floor" and at is None and not options(world, n, "climb"):      # the flagstone the next stair will need
        P0 = Plan(world, n)
        if P0.way_up() and P0.first and P0.first[0] == "floor":
            for o in ops:
                if (o["rows"][-1][1], o["rows"][-1][2]) == P0.first[1:]:
                    o["s"] += 50
    ops.sort(key=lambda o: (-(o["s"] + 1.6 * _h(o["rows"][-1][1], o["rows"][-1][2], st["ver"] % 97)), o["from"]))
    found, P = None, Plan(world, n)
    had = kind in FLATS or P.way_up()
    for o in ops[:14]:
        if kind in FLATS or not had or _still(P, o):
            found = o
            break
    memo[key] = found
    return found


def _still(P: Plan, o: dict) -> bool:
    new, old = [], None
    for r in o["rows"]:
        p = (r[1], r[2])
        if p not in P.occ:
            P.occ[p] = {"x": r[1], "z": r[2], "h": r[3], "t": "x" if r[13] else r[0][0] if r[0] in ("stair", "bridge") else "f", "tall": 0}
            new.append(p)
    c = P.occ[(o["rows"][-1][1], o["rows"][-1][2])]
    old, c["tall"] = c.get("tall", 0), max(c.get("tall", 0), o.get("tall", 0))
    side = [(r[1] + 1, r[2]) for r in o["rows"] if r[0] == "pool" and r[12]]
    P.hid.update(side)
    ok = P.way_up()
    P.hid.difference_update(side)
    c["tall"] = old
    for p in new:
        del P.occ[p]
    return ok


# ---------------------------------------------------------------- laying it

def _lay(world, n: int, o: dict, by) -> list:
    st = state(world)
    bx, by_, _ = base(n)
    num = int(by[1:]) if isinstance(by, str) and by[1:].isdigit() else -1
    kind = o["rows"][-1][0]
    solid = next((r for r in o["rows"] if r[13]), None)
    for r in o["rows"]:
        r = list(r)
        r[15] = num
        st["rows"][n].append(r)
        pos, frm = (r[1] + bx, r[2] + by_), (r[4] + bx, r[5] + by_)
        c = st["cells"].get(pos)
        if c is None:
            t = "x" if r[13] else r[0][0] if r[0] in ("stair", "bridge") else "f"
            c = st["cells"][pos] = {"n": n, "x": r[1], "z": r[2], "h": r[3], "t": t, "nb": [], "tall": 0, "deco": 0}
            sym = "p"
            if solid:
                sym = PIECES.get(kind, {}).get("sym", "p") if kind != "floor" else "G"
            _terrain(world, pos, sym)
            if kind in ("tower",) or kind == "roof":
                world.tiles[pos].terrain = SKY                         # nobody walks through a tower
            else:
                _join(world, frm, pos)
                if t == "f":                                          # floors side by side at one height are one floor
                    for dx, dz in D4.values():
                        q = (pos[0] + dx, pos[1] + dz)
                        e = st["cells"].get(q)
                        if e and e["n"] == n and e["t"] == "f" and e["h"] == c["h"]:
                            _join(world, pos, q)
        if r[0] == "arch" or r[0] in FLATS:
            c["deco"] = 1
    last = st["cells"][(o["rows"][-1][1] + bx, o["rows"][-1][2] + by_)]
    last["tall"] = max(last["tall"], o.get("tall", 0))
    st["ver"] += 1
    st["made"] += 1
    return [last["x"] + bx, last["z"] + by_]


def next_road(world) -> int | None:
    """The region the next road leads to, if the world has room for it."""
    n = len(state(world)["open"])
    return n if n < MAX_N else None


def road_from(world, n: int):
    done = state(world)["road"].get(n, 0)
    return base(n - 1)[:2] if not done else road_path(n)[done - 1][0]


def road_cost(n: int, i: int) -> dict:
    return {"wood": 4} if i == 3 else {"stone": 3} if i in (1, 5) else {"stone": 2}


def cost(world, person, piece: str) -> dict:
    if piece == "road":
        n = next_road(world)
        return road_cost(n, state(world)["road"].get(n, 0)) if n else {}
    return PIECES[piece]["cost"]


# ---------------------------------------------------------------- the action

def validate(world, person, params) -> str | None:
    if not enabled(world):
        return "the ground is not made by people in this world"
    k = params.get("piece")
    if k not in PIECES:
        return f"piece must be one of {', '.join(PIECES)}"
    need = PIECES[k].get("known")
    if need and need not in person.known_recipes:
        return f"nobody here knows {need} yet"
    if person.energy < 2:
        return "too tired to lay land"
    c = cost(world, person, k)
    if not person.has_all(c):
        return "you need " + ", ".join(f"{v} {n}" for n, v in c.items())
    here = tuple(person.pos)
    if k == "road":
        n = next_road(world)
        if n is None:
            return "the sky ends here"
        return None if here == tuple(road_from(world, n)) else "the road goes on from its end"
    cell = state(world)["cells"].get(here)
    if cell is None or cell["t"] != "f":
        return "land is joined on from a floor"
    return None if choose(world, cell["n"], k, here, params.get("to")) else f"a {k} can't be joined on here"


def choose(world, n: int, kind: str, at, to=None):
    """몬이 고른 바로 그 자리. `to`: 새 조각의 지역 안 위치 [x, z]."""
    if to is None:
        return pick(world, n, kind, at=at)
    for o in options(world, n, kind):
        if o["from"] == tuple(at) and [o["rows"][-1][1], o["rows"][-1][2]] == list(to):
            P = Plan(world, n)
            return o if kind in FLATS or not P.way_up() or _still(P, o) else None
    return None


def spots(world, n: int, kind: str, limit: int = 4) -> list:
    """이런 조각을 붙일 수 있는 자리들을 고르게 펼쳐서 보여 준다. 어디가 좋은지는 말하지 않는다."""
    memo, key = world.__dict__.setdefault("_land_spots", {}), (state(world)["ver"], n, kind)
    if key in memo:
        return memo[key]
    if len(memo) > 200:
        memo.clear()
    P, out, seen = Plan(world, n), [], set()
    up = kind in FLATS or P.way_up()
    ops = sorted(options(world, n, kind), key=lambda o: _h(o["rows"][-1][1], o["rows"][-1][2], len(kind)))
    for fresh in (1, 0):                                   # 먼저 높이와 방향이 서로 다른 자리부터
        for o in ops:
            r = o["rows"][-1]
            tag = (r[3], r[1] - r[4], r[2] - r[5])
            if len(out) >= limit or o in out or (fresh and tag in seen):
                continue
            if kind in FLATS or not up or _still(P, o):
                seen.add(tag)
                out.append(o)
    memo[key] = out
    return out


def apply(world, person, params) -> None:
    """One turn's work; the piece stands when its hours are done."""
    k, here, st = params["piece"], tuple(person.pos), state(world)
    w = person.__dict__.get("laying")
    if not w or w["piece"] != k or w["at"] != here or w.get("to") != params.get("to"):
        w = person.__dict__["laying"] = {"piece": k, "at": here, "to": params.get("to"), "done": 0}
    from civsim.world import clock
    w["done"] += clock.hours_per_turn(world)
    if w["done"] + 1e-9 < PIECES[k]["hours"]:
        return
    person.__dict__.pop("laying")
    person.remove_all(cost(world, person, k))
    person.energy = max(0, person.energy - 2)
    if k == "road":
        n = next_road(world)
        i = st["road"][n] = st["road"].get(n, 0) + 1
        _road_cells(world, n)
        pos = list(road_path(n)[i - 1][0])
        world.emit("land_laid", person.id, {"piece": k, "pos": pos, "region": n, "part": i, "open": i >= 7})
        return
    n = st["cells"][here]["n"]
    pos = _lay(world, n, choose(world, n, k, here, params.get("to")), person.id)
    world.emit("land_laid", person.id, {"piece": k, "pos": pos, "region": n})


def work_of(world, person):
    """What somebody is laying right now, for the screen: (region, rows, how far along), or None."""
    w = person.__dict__.get("laying")
    if not w or w["at"] != tuple(person.pos):
        return None
    f = w["done"] / PIECES[w["piece"]]["hours"]
    st = state(world)
    if w["piece"] == "road":
        n = next_road(world)
        return None if n is None else (n, st["road"].get(n, 0), f)
    n = st["cells"][w["at"]]["n"]
    o = choose(world, n, w["piece"], w["at"], w.get("to"))
    return (n, o["rows"], f) if o else None


# ---------------------------------------------------------------- walking: only where pieces are joined

def way(world, a, to) -> str | None:
    """The first step of the shortest walk from a to `to` over joined land (a pool is walked up to, not into)."""
    a, to = tuple(a), tuple(to)
    st = state(world)
    cells = st["cells"]
    if a not in cells or to not in cells or a == to:
        return None
    memo = world.__dict__.setdefault("_land_ways", {})
    key = (st["ver"], to)
    dist = memo.get(key)
    if dist is None:
        if len(memo) > 160:
            memo.clear()
        dist, q = {to: 0}, [to]
        for c in q:
            for e in cells[c]["nb"]:
                if e not in dist:
                    dist[e] = dist[c] + 1
                    q.append(e)
        memo[key] = dist
    if a not in dist:
        return None
    for d, (dx, dz) in D4.items():
        q = (a[0] + dx, a[1] + dz)
        if dist.get(q, 9e9) == dist[a] - 1 and q in cells[a]["nb"] and world.walkable(q):
            return d
    return None


# ---------------------------------------------------------------- what people see of it

def home_region(world, person) -> int:
    from civsim.world import works
    h = works.home(world, person.id)
    st = state(world)
    c = st["cells"].get(tuple(h)) if h else None
    if c is None:
        c = st["cells"].get(tuple(person.pos))
    return c["n"] if c else 0


def view(world, person) -> dict:
    """What someone knows of their own region's land: how much there is of each kind, who lives here, what could be
    joined on and from where. Shared by everybody of the region until the land changes."""
    st = state(world)
    n = home_region(world, person)
    memo = world.__dict__.setdefault("_land_view", {})
    key = (st["ver"], n, len(world.buildings), world.turn // 24)
    v = memo.get(key)
    if v is None:
        if len(memo) > 60:
            memo.clear()
        have: dict = {}
        for r in st["rows"][n]:
            have[r[0]] = have.get(r[0], 0) + 1
        plots = [p for p, c in st["cells"].items() if c["n"] == n and world.tiles[p].terrain == "grass"]
        have["plot"] = len(plots)
        open_ = sorted(list(p) for p in plots if world.tiles[p].building_id is None)
        v = memo[key] = {"region": n, "have": have, "free_plots": len(open_), "plots": open_,
                         "huts": sum(1 for b in world.buildings.values() if b.type == "hut" and st["cells"].get(tuple(b.pos), {}).get("n") == n),
                         "people": sum(1 for q in world.living_ids() if home_region(world, world.people[q]) == n),
                         "cost": {k: d["cost"] for k, d in PIECES.items() if k != "road"}, "root": list(base(n)[:2]),
                         "sites": _Sites(world, n), "last": n == len(st["open"]) - 1}
    road = next_road(world)
    here = st["cells"].get(tuple(person.pos))
    return {**v, "find": _Find(world, person.pos), "ways": [d for d, (dx, dz) in D4.items() if here and (person.pos[0] + dx, person.pos[1] + dz) in here["nb"]],
            "road": {"n": road, "from": list(road_from(world, road)), "cost": road_cost(road, st["road"].get(road, 0)),
                     "begun": bool(st["road"].get(road))} if road else None,
            "empty": [list(base(m)[:2]) for m in st["open"] if m not in _lived(world)]}


class _Find:
    """Where the nearest of something is, over joined land: folk of one people know where each other's groves are."""

    def __init__(self, world, pos):
        self._w = (world, tuple(pos))

    def __call__(self, res):
        world, a = self._w
        cells = state(world)["cells"]
        if a not in cells:
            return None
        seen, q = {a}, [a]
        for c in q:
            if world.tiles[c].resources.get(res, 0) > 0 and world.walkable(c):
                return c
            for e in cells[c]["nb"]:
                if e not in seen:
                    seen.add(e)
                    q.append(e)
        return None

    def __reduce__(self):
        return (_nowhere, ())


def _nowhere():
    return lambda res: None


def _lived(world) -> set:
    from civsim.world import villages
    c = state(world)["cells"]
    return {c[tuple(p)]["n"] for p in villages.places(world) if tuple(p) in c}


class _Sites(dict):
    """Where each kind of piece could go from, worked out only when somebody asks."""

    def __init__(self, world, n):
        super().__init__()
        self._w = (world, n)

    def __missing__(self, k):
        world, n = self._w
        o = pick(world, n, k)
        self[k] = list(o["from"]) if o else None
        return self[k]

    def __reduce__(self):
        return (dict, (dict(self),))
