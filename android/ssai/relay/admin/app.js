// SSAI 관리자 화면. 받은 글자는 모두 글자로만 넣는다(innerHTML을 쓰지 않는다)
"use strict";
const $ = (id) => document.getElementById(id);
function h(tag, props, ...kids) {
  const [name, ...cls] = tag.split("."), e = document.createElement(name || "div");
  if (cls.length) e.className = cls.join(" ");
  for (const [k, v] of Object.entries(props || {})) {
    if (v == null || v === false) continue;
    if (k.startsWith("on")) e.addEventListener(k.slice(2), v);
    else if (["value", "checked", "disabled"].includes(k)) e[k] = v;
    else e.setAttribute(k, v === true ? "" : v);
  }
  for (const c of kids.flat(9)) if (c != null && c !== false) e.append(c.nodeType ? c : String(c));
  return e;
}
let me = null, flags = {}, open = {};
const can = (r) => ({ viewer: 0, editor: 1, owner: 2 })[me.role] >= { viewer: 0, editor: 1, owner: 2 }[r];
const ROLE = { owner: "소유자", editor: "편집", viewer: "보기" };
let timer;
/** 열린 창 위에도 보이도록 맨 위 층에 띄운다 */
function toast(t) { const e = $("toast"); e.textContent = t; if (e.matches(":popover-open")) e.hidePopover(); e.showPopover(); clearTimeout(timer); timer = setTimeout(() => e.hidePopover(), 4000); }
async function api(method, path, data) {
  let r;
  try { r = await fetch("/admin/api" + path, { method, headers: { "x-ssai-admin": "1", ...(data ? { "content-type": "application/json" } : {}) }, body: data ? JSON.stringify(data) : undefined }); }
  catch { throw Error("서버에 연결하지 못했어요"); }
  const o = await r.json().catch(() => ({}));
  if (r.status === 401 && me) { me = null; start(); throw Error("다시 로그인해 주세요"); }
  if (!r.ok) throw Error(o.error || "잠깐 문제가 생겼어요");
  return o;
}
/** 누르는 동안 잠그고, 안 되면 이유를 알린다 */
const act = (fn, done) => async (ev, ...rest) => {
  ev?.preventDefault?.();
  const b = ev?.submitter || (ev?.currentTarget?.tagName === "BUTTON" ? ev.currentTarget : null);
  if (b) b.disabled = true;
  try { const r = await fn(ev, ...rest); if (done) toast(done); return r; } catch (e) { toast(e.message); } finally { if (b) b.disabled = false; }
};
const when = (t) => (t ? new Date(t).toLocaleString("ko-KR", { timeZone: "Asia/Seoul", year: "2-digit", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" }) : "-");
const n = (x) => Number(x || 0).toLocaleString("ko-KR");
const F = (label, input) => h("label.f", {}, h("span", {}, label), input);
const C = (label, input) => h("label.c", {}, input, label);
const box = (checked) => h("input", { type: "checkbox", checked: !!checked });
const card = (title, ...x) => h("section.card", {}, title && h("h2", {}, title), ...x);
const tag = (t, c = "") => h("span.tag" + (c && "." + c), {}, t);
const pick = (rows, value) => { const s = h("select", {}, rows.map(([v, t]) => h("option", { value: v }, t))); s.value = value ?? ""; return s; };
function table(heads, rows, none = "아직 없어요") {
  if (!rows.length) return h("p.soft", {}, none);
  return h("div.wrap", {}, h("table", {}, h("thead", {}, h("tr", {}, heads.map((t) => h(t[0] === "#" ? "th.n" : "th", {}, t.replace("#", ""))))),
    h("tbody", {}, rows.map((r) => { const cells = r.cells || r; return h(r.go ? "tr.go" : "tr", r.go ? { tabindex: 0, onclick: r.go, onkeydown: (e) => e.key === "Enter" && r.go() } : {}, cells.map((c, i) => h(heads[i][0] === "#" ? "td.n" : "td", {}, c))); }))));
}
function dialog(title, ...x) {
  const d = h("dialog", {}, h("div.row.between", {}, h("h2", {}, title), h("button.link", { onclick: () => d.close() }, "닫기")), ...x);
  d.addEventListener("close", () => d.remove()); document.body.append(d); d.showModal(); return d;
}
function sure(title, text, label, go) {
  const d = dialog(title, h("p", {}, text), h("div.row", {}, h("button.danger", { onclick: act(async () => { await go(); d.close(); }) }, label), h("button", { onclick: () => d.close() }, "취소")));
}
function pager(o, go) { const last = Math.max(1, Math.ceil(o.total / 30)); return h("div.row.between", {}, h("span.soft.small", {}, `모두 ${n(o.total)}개`), last > 1 && h("div.row", {}, h("button", { disabled: o.page <= 1, onclick: () => go(o.page - 1) }, "이전"), h("span", {}, `${o.page} / ${last}`), h("button", { disabled: o.page >= last, onclick: () => go(o.page + 1) }, "다음"))); }
/** 찾기 칸과 쪽 넘기기가 있는 목록 */
function list(path, hint, draw, more = []) {
  const out = h("div", {}), q = h("input", { type: "search", placeholder: hint, "aria-label": hint });
  const load = act(async (p = 1) => { const o = await api("GET", `${path}?page=${Number(p) || 1}&q=${encodeURIComponent(q.value)}` + more.map(([k, s]) => `&${k}=${encodeURIComponent(s.value)}`).join("")); out.replaceChildren(draw(o.rows, load), pager(o, load)); });
  more.forEach(([, s]) => s.addEventListener("change", () => load(1)));
  load(1);
  return h("div.card", {}, h("form.find", { onsubmit: (e) => { e.preventDefault(); load(1); } }, q, more.map(([, s]) => s), h("button", {}, "찾기")), out);
}

const PHOTO = { office: "사무실", bus: "버스", cafe: "카페", product: "상품", home: "집", clinic: "병원", travel: "여행", study: "공부", auto: "자동차", flat: "원룸", seoul: "서울", market: "시장", phone: "전화", night: "밤거리", man: "여행자", papers: "서류", repair: "수리", shop: "매장", walking: "걷는 사람" };
const photos = new Set(Object.keys(PHOTO)), icons = new Set("bag bell book bus camera car chat food grid home house languages map phone pin plane plus scan smartphone star tool train utensils walk".split(" "));
const LAY = { topics: "분야 탭과 큰 배너", shortcuts: "동그란 바로가기", recent: "이어서 대화하기", shared: "새로 공유된 스킬", photos: "사진 카드", compare: "여러 앱 비교 카드", heading: "제목만", hero: "큰 사진 한 장", rows: "한 줄 부탁 목록", people: "AI 상담사", near: "주변 찾기", snaps: "사진으로 물어보기", tiles: "사진 두 줄 타일", watch: "계속 확인할 조건", mine: "나를 대신하는 AI", directory: "전체 분야" };
const SHARE = { none: ["공유 안 함", ""], shared: ["공유됨", "ok"], stopped: ["중지", "bad"] };
const slots = (goal) => [...goal.matchAll(/\{([^{}]+)\}/g)].map((m) => m[1]);
const rate = (g, f) => (g + f ? `${n(g)}/${n(g + f)}번 성공` : "아직 없음");
const words = (x) => (Array.isArray(x) ? x[0] : x || "");
const area = (v, rows) => h("textarea", { value: v ?? "", ...(rows ? { rows } : {}) });
const steps = (file) => { try { return JSON.parse(file.split("```ssai-steps")[1].split("\n```")[0]).steps; } catch { return []; } };
const DOES = { open: "앱 열기", link: "주소로 열기", search: "앱 안에서 찾기", shortcut: "바로가기", tap: "누르기", hold: "길게 누르기", type: "글 넣기", enter: "입력 완료", scroll: "내리기", back: "뒤로", home: "홈으로" };
const stepList = (file) => h("div", {}, steps(file).map((s, i) => h("div.step", {}, h("i", {}, i + 1), h("div.grow", {}, [DOES[s.kind] || s.kind, s.mark?.label || s.text || s.mark?.anchor].filter(Boolean).join(": ")))));

/** 글 한 칸. 세 나라 말로 적힌 것은 세 칸으로 보인다. */
function wordField(o, k, label, long) {
  const v = o[k], one = (val, set, t) => { const e = long ? area(val, 2) : h("input", { value: val ?? "" }); e.addEventListener("input", () => set(e.value)); return F(t, e); };
  if (Array.isArray(v)) return ["한국어", "영어", "베트남어"].map((t, i) => one(v[i], (x) => (v[i] = x), `${label} (${t})`));
  return one(v, (x) => (x ? (o[k] = x) : delete o[k]), label);
}
function pickField(o, k, label, rows) { const s = pick(rows, o[k] ?? ""); s.addEventListener("change", () => (s.value ? (o[k] = s.value) : delete o[k])); return F(label, s); }
function photoField(o) {
  const far = (o.photo || "").startsWith("https://"), url = h("input", { value: far ? o.photo : "", placeholder: "https:// (직접 올린 사진 주소)" }), s = pick([["", "사진 없음"], ...[...photos].sort().map((p) => [p, PHOTO[p] || p]), ["*", "주소로 넣기"]], far ? "*" : o.photo ?? ""), box2 = F("사진 주소", url);
  box2.hidden = !far;
  const set = () => { box2.hidden = s.value !== "*"; const v = s.value === "*" ? url.value.trim() : s.value; v ? (o.photo = v) : delete o.photo; };
  s.addEventListener("change", set); url.addEventListener("input", set); return [F("사진", s), box2];
}
/** 누르면 하는 일: 할 말, 이어지는 스킬과 빈칸 */
function doField(d, skills) {
  const out = h("div", {});
  const draw = () => {
    const use = d.use || [];
    out.replaceChildren(...[wordField(d, "say", "누르면 보낼 말"), d.go && F("여는 화면", h("input", { value: d.go, disabled: true })),
      use.map((u, i) => {
        const now = skills.find((s) => s.id === u.skill), s = pick(skills.map((k) => [k.id, `${k.app} · ${k.title}`]), u.skill);
        s.addEventListener("change", () => { u.skill = s.value; const old = u.values || {}; u.values = Object.fromEntries(slots(skills.find((k) => k.id === s.value).goal).map((k) => [k, old[k] || ""])); draw(); });
        return h("fieldset", {}, h("legend", {}, `스킬 ${i + 1}`), F("스킬", s), h("div.two", {}, (now ? slots(now.goal) : []).map((k) => { u.values ||= {}; const e = h("input", { value: u.values[k] || "" }); e.addEventListener("input", () => (u.values[k] = e.value)); return F(k, e); })), h("button.danger", { type: "button", onclick: () => { use.splice(i, 1); if (!use.length) delete d.use; draw(); } }, "이 스킬 빼기"));
      }),
      use.length < 4 && skills.length > 0 && h("button", { type: "button", onclick: () => { d.use = [...use, { skill: skills[0].id, values: Object.fromEntries(slots(skills[0].goal).map((k) => [k, ""])) }]; draw(); } }, use.length ? "스킬 하나 더 잇기" : "스킬 잇기"),
      C("사진부터 고르게 하기", (() => { const b = box(d.photo); b.addEventListener("change", () => (b.checked ? (d.photo = true) : delete d.photo)); return b; })())].flat(9).filter(Boolean));
  };
  draw(); return out;
}
/** 카드 여러 장: 더하기, 빼기, 순서 */
function cards(arr, name, title, draw, make, most = 12) {
  const out = h("div", {});
  const paint = () => out.replaceChildren(...arr.map((it, i) => { const d = h("details", {}, h("summary", {}, `${name} ${i + 1}. ${title(it) || "(비어 있음)"}`)); let made = false;
    d.addEventListener("toggle", () => { if (d.open && !made) { made = true; d.append(h("div", {}, h("p", {}), draw(it), h("div.row", {}, h("button", { type: "button", disabled: !i, onclick: () => { arr.splice(i - 1, 0, arr.splice(i, 1)[0]); paint(); } }, "위로"), h("button", { type: "button", disabled: i === arr.length - 1, onclick: () => { arr.splice(i + 1, 0, arr.splice(i, 1)[0]); paint(); } }, "아래로"), h("button.danger", { type: "button", disabled: arr.length < 2, onclick: () => { arr.splice(i, 1); paint(); } }, "빼기")))); } });
    if (it.fresh) { delete it.fresh; d.open = true; } return d; }), ...(arr.length < most ? [h("p", {}), h("button", { type: "button", onclick: () => { arr.push({ ...make(), fresh: true }); paint(); } }, name + " 더하기")] : []));
  paint(); return out;
}
const NEW = { photos: { title: "", items: [{ label: "", photo: "cafe", do: { say: "" } }] }, compare: { title: "", items: [{ label: "", button: "비교해 줘", do: { say: "" } }] }, rows: { title: "", items: [{ say: "" }] }, heading: { title: "" }, hero: { title: "", eyebrow: "", photo: "seoul", icon: "star", size: "small", do: { say: "" }, buttons: [] }, tiles: { items: [{ label: "", photo: "home", icon: "home", do: { say: "" } }] } };
function sectionForm(r, skills) {
  const b = r.body, k = r.kind, out = [];
  if (k !== "topics" && k !== "shortcuts" && k !== "tiles") out.push(wordField(b, "title", k === "hero" ? "큰 글자 (줄 바꿈은 그대로 보여요)" : "제목", k === "hero"));
  if (k === "compare" || k === "watch") out.push(wordField(b, "note", "작은 안내"));
  if (k === "hero") out.push(wordField(b, "eyebrow", "윗줄 작은 글자"), h("div.two", {}, photoField(b), pickField(b, "size", "크기", [["small", "보통"], ["large", "크게"]])), h("fieldset", {}, h("legend", {}, "사진을 누르면"), doField((b.do ||= {}), skills)));
  const item = (it) => [["photos", "snaps", "tiles"].includes(k) && photoField(it), wordField(it, "label", "이름", k === "tiles"), k === "compare" && wordField(it, "button", "버튼 글"), (k === "shortcuts" || k === "tiles" || k === "hero") && pickField(it, "icon", "그림", [...icons].sort().map((x) => [x, x])), doField((it.do ||= {}), skills)];
  if (["photos", "compare", "snaps", "shortcuts", "tiles"].includes(k)) out.push(h("h2", {}, "카드"), cards((b.items ||= []), "카드", (it) => words(it.label), item, () => ({ label: "", ...(k === "compare" ? { button: "비교해 줘" } : k === "shortcuts" ? { icon: "star", back: "#EAF2FF", tint: "#265EED" } : { photo: "cafe" }), do: { say: "" } }), k === "shortcuts" ? 5 : 12));
  if (k === "hero") out.push(h("h2", {}, "버튼"), cards((b.buttons ||= []), "버튼", (it) => words(it.label), item, () => ({ label: "", icon: "star", do: { say: "" } }), 2));
  if (k === "rows" || k === "watch") out.push(h("h2", {}, "부탁"), cards((b.items ||= []), "부탁", (it) => words(it.say), (it) => doField(it, skills), () => ({ say: "", ...(k === "watch" ? { watch: true } : {}) })));
  if (k === "near") { const e = h("input", { value: (b.items || []).join(", ") }); e.addEventListener("input", () => (b.items = e.value.split(",").map((x) => x.trim()).filter(Boolean))); out.push(F("찾을 것 (쉼표로 나눠 적기)", e), pickField(b, "skill", "쓸 스킬", [["", "없음"], ...skills.filter((s) => slots(s.goal).length === 1).map((s) => [s.id, `${s.app} · ${s.title}`])])); }
  if (k === "topics") out.push(h("h2", {}, "분야"), cards(b.topics, "분야", (t) => t.name, (t) => [wordField(t, "name", "이름"), h("div.two", {}, photoField(t), pickField(t, "icon", "그림", [...icons].sort().map((x) => [x, x]))), cards((t.items ||= []), "부탁", (it) => words(it.say), (it) => doField(it, skills), () => ({ say: "" }))], () => ({ name: "", photo: "home", icon: "star", items: [{ say: "" }] }), 30),
    h("h2.gap", {}, "첫 화면 큰 배너"), cards(b.deck, "배너", (d) => d.title, (d) => [wordField(d, "title", "큰 글자", true), wordField(d, "button", "버튼 글"), (() => { const s = pick(b.topics.map((t, i) => [String(i), t.name]), String(d.topic)); s.addEventListener("change", () => (d.topic = Number(s.value))); return F("사진과 이름을 가져올 분야", s); })(), doField((d.do ||= {}), skills)], () => ({ topic: 0, title: "", button: "시작하기", do: { say: "" } }), 20));
  return out;
}

const PAGES = {
  home: ["대시보드", async () => {
    const o = await api("GET", "/overview"), max = Math.max(1, ...o.days.map((d) => d.calls));
    const cell = (t, v, go, sub) => h("div.card", {}, h("div.soft.small", {}, t), h("div.num", {}, v), sub && h("div.soft.small", {}, sub), go && h("a.small", { href: "#" + go }, "보기"));
    const bars = h("div.bars", { role: "img", "aria-label": "최근 14일 영상 상담: " + o.days.map((d) => `${d.day} ${d.calls}건`).join(", ") }, o.days.map((d, i) => { const b = h("i", {}); b.style.height = (d.calls / max) * 80 + "%"; return h("div", {}, d.calls ? n(d.calls) : "", b, i % 2 ? "\u00a0" : d.day); }));
    return [!me.linked && can("owner") && h("div.notice", {}, "내 앱 계정을 연결하면 폰에서 버튼 하나로 들어올 수 있어요. ", h("a", { href: "#admins" }, "연결하기")), o.shares > 0 && h("div.notice", {}, `확인할 스킬 공유 신청이 ${n(o.shares)}개 있어요. `, h("a", { href: "#shares" }, "심사하기")),
      o.broken.length > 0 && h("div.notice", {}, "실패가 많은 스킬이 있어요: ", o.broken.map((b) => h("a", { href: "#skill/" + b.id }, `${b.title} (${rate(b.good, b.failed)}) `))),
      !o.versions && h("div.notice", {}, "등록한 앱 버전이 없어 앱에 업데이트 안내가 뜨지 않아요. ", h("a", { href: "#app" }, "버전 등록")),
      h("div.grid", {}, cell("고객 계정", n(o.accounts), "accounts", `이번 주 +${n(o.fresh)}`), cell("기기", n(o.devices), "devices", `하루 안에 쓴 기기 ${n(o.active)}`), cell("스킬", n(o.skills), "skills", `공유됨 ${n(o.shared)}개`), cell("심사할 스킬", n(o.shares), "shares"), cell("답할 문의", n(o.tickets), "tickets"), cell("하루 안의 앱 오류", n(o.errors), "errors"), cell("영상 상담 링크", n(o.links), null, `걸려 온 상담 ${n(o.calls)}건`), cell("DB 크기", (o.bytes / 1e6).toFixed(0) + "MB")),
      card("최근 14일 영상 상담", bars)];
  }],
  accounts: ["고객 계정", async () => [list("/accounts", "이메일, 아이디, 이름", (rows) => table(["계정", "이름", "로그인", "상태", "#기기", "가입", "마지막 사용"], rows.map((r) => ({ go: () => (location.hash = "account/" + r.id), cells: [r.email || r.login, r.name, r.google ? tag("구글") : "아이디", r.status === "active" ? tag("사용 중", "ok") : tag("정지", "bad"), n(r.devices), when(r.created), when(r.last)] })), "아직 가입한 고객이 없어요"))]],
  devices: ["기기", async () => [list("/devices", "기종, 아이디, 가게, 앱 버전", (rows) => table(["기종", "안드로이드", "앱 버전", "가게", "고객", "마지막 사용"], rows.map((r) => ({ go: r.account && (() => (location.hash = "account/" + r.account)), cells: [r.model || "알 수 없음", r.android || "-", r.app_code ? `${r.app_name} (${r.app_code})` : "0.9.5 이하", r.shop || "-", r.login || "로그인 안 함", when(r.seen)] }))))]],
  app: ["앱 버전과 기능", async () => {
    const o = await api("GET", "/app"), s = o.set, fs = Object.fromEntries(Object.keys(flags).map((k) => [k, box(s.flags[k])])), closed = box(s.closed), note = area(s.closed_note);
    const form = (v = {}) => { const c = h("input", { type: "number", min: 1, value: v.code ?? "", disabled: !!v.code }), na = h("input", { value: v.name || "", placeholder: "0.9.6" }), u = h("input", { value: v.url || "", placeholder: "https://" }), t = area(v.note), r = box(v.required), sh = box(v.shown !== false);
      const d = dialog(v.code ? "버전 수정" : "버전 등록", h("form", { onsubmit: act(async () => { await api("POST", "/versions", { code: c.value, name: na.value, url: u.value, note: t.value, required: r.checked, shown: sh.checked }); d.close(); show(); }, "저장했어요") }, h("div.two", {}, F("버전 번호 (versionCode)", c), F("이름", na)), F("APK를 받을 주소", u), F("바뀐 점", t), C("앱에 알리기", sh), C("꼭 업데이트해야 쓸 수 있게 하기", r), h("button.main", {}, "저장"))); };
    return [card("앱 버전", h("p.soft.small", {}, "여기에 등록한 번호보다 낮은 앱에 업데이트 안내가 떠요. 0.9.6부터 안내를 볼 수 있어요."), table(["번호", "이름", "종류", "#기기", ""], o.versions.map((v) => [v.code, v.name, v.required ? tag("필수", "bad") : v.shown ? tag("안내", "ok") : tag("숨김"), n(v.devices), can("editor") && h("div.row", {}, h("button", { onclick: () => form(v) }, "수정"), h("button.danger", { onclick: () => sure("이 버전을 지울까요?", `${v.name} 안내가 사라져요.`, "지우기", async () => { await api("DELETE", "/versions/" + v.code); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button.main", { onclick: () => form() }, "버전 등록"))),
      card("기능 켜기", h("form", { onsubmit: act(() => api("PUT", "/app", { closed: closed.checked, closed_note: note.value, flags: Object.fromEntries(Object.entries(fs).map(([k, b]) => [k, b.checked])) }), "저장했어요. 앱을 다시 열면 반영돼요") }, Object.entries(fs).map(([k, b]) => C(flags[k], b)), h("p", {}), C("앱에 점검 안내 띄우기", closed), F("점검 안내 문구", note), can("editor") && h("button.main", {}, "저장")))];
  }],
  layout: ["홈 화면", async () => {
    const o = await api("GET", "/home"), all = JSON.stringify(o.rows.map((r) => r.body)); for (const m of all.matchAll(/"photo":"([a-z0-9-]+)"/g)) photos.add(m[1]); for (const m of all.matchAll(/"icon":"([\w-]+)"/g)) icons.add(m[1]);
    const edits = can("editor"), today = new Date(Date.now() + 9 * 36e5).toISOString().slice(0, 10);
    const edit = (r, fresh) => {
      r = structuredClone(r); const on = box(r.shown), s = h("input", { type: "date", value: r.starts || "" }), e = h("input", { type: "date", value: r.ends || "" }), id = h("input", { value: r.id || "", placeholder: "예: newyear", autocapitalize: "none" }), [a, b] = r.body.hours || ["", ""], from = h("input", { type: "number", min: 0, max: 23, value: a }), to = h("input", { type: "number", min: 0, max: 24, value: b });
      const d = dialog(fresh ? "새 칸" : LAY[r.kind], h("form", { onsubmit: act(async () => {
        if (from.value !== "" && to.value !== "") r.body.hours = [Number(from.value), Number(to.value)]; else delete r.body.hours;
        await api(fresh ? "POST" : "PUT", "/home" + (fresh ? "" : "/" + r.id), { id: id.value, kind: r.kind, shown: on.checked, starts: s.value, ends: e.value, body: r.body }); d.close(); show();
      }, "저장했어요. 앱에는 몇 분 안에 보여요") }, fresh && F("번호 (영문, 관리용)", id), C("앱에 보이기", on), h("div.two", {}, F("보이기 시작하는 날 (비우면 늘)", s), F("끝나는 날", e)), h("div.two", {}, F("몇 시부터 (비우면 하루 종일)", from), F("몇 시까지", to)), ...sectionForm(r, o.skills), edits && h("p", {}), edits && h("button.main", {}, "저장")));
    };
    const move = act(async (i, by) => { const ids = o.rows.map((r) => r.id); ids.splice(i + by, 0, ids.splice(i, 1)[0]); await api("POST", "/home/order", { ids }); show(); });
    const add = () => { const k = pick(Object.keys(NEW).map((x) => [x, LAY[x]]), "photos"), d = dialog("새 칸 만들기", F("모양", k), h("button.main", { onclick: () => { d.close(); edit({ id: "", kind: k.value, shown: true, body: structuredClone(NEW[k.value]) }, true); } }, "다음")); };
    return [h("p.soft", {}, "앱의 홈은 이 순서대로 보여요. 고치면 앱을 다시 깔지 않아도 바뀌어요."), edits && h("p", {}, h("button.main", { onclick: add }, "새 칸 만들기")),
      o.rows.map((r, i) => { const late = r.ends && r.ends < today, early = r.starts && r.starts > today, cut = r.body.hours; return h("div.block" + (!r.shown || late || early ? ".off" : ""), {}, edits && h("div.move", {}, h("button", { disabled: !i, "aria-label": "위로", onclick: () => move(i, -1) }, "▲"), h("button", { disabled: i === o.rows.length - 1, "aria-label": "아래로", onclick: () => move(i, 1) }, "▼")),
        h("div.grow", {}, h("b", {}, words(r.body.title).replace(/\n/g, " ") || LAY[r.kind]), h("span.soft.small", {}, [LAY[r.kind], cut && `${cut[0]}시~${cut[1]}시`, (r.starts || r.ends) && `${r.starts || ""}~${r.ends || ""}`].filter(Boolean).join(" · "))), !r.shown ? tag("숨김") : late ? tag("기간 지남") : early ? tag("예정", "warn") : tag("보임", "ok"),
        h("div.row", {}, h("button", { onclick: () => edit(r) }, edits ? "고치기" : "보기"), edits && r.kind !== "topics" && h("button.danger", { onclick: () => sure("이 칸을 지울까요?", "앱의 홈에서 사라지고 되돌릴 수 없어요. 잠깐 빼려면 ‘앱에 보이기’를 끄세요.", "지우기", async () => { await api("DELETE", "/home/" + r.id); show(); }) }, "지우기"))); })];
  }],
  skills: ["스킬", async () => {
    const o = await api("GET", "/skills"), cat = pick([["", "모든 분류"], ...[...new Set(o.rows.map((r) => r.category))].map((c) => [c, c])]), out = h("div", {});
    const draw = () => out.replaceChildren(table(["스킬", "분류", "앱", "공유", "성공"], o.rows.filter((r) => !cat.value || r.category === cat.value).map((r) => ({ go: () => (location.hash = "skill/" + r.id), cells: [h("div", {}, r.title, h("div.soft.small", {}, r.goal)), r.category, r.app_name, tag(...SHARE[r.shared]), r.failed > r.good ? h("span.bad", {}, rate(r.good, r.failed)) : rate(r.good, r.failed)] }))));
    cat.addEventListener("change", draw); draw();
    const appForm = (a = {}) => { const id = h("input", { value: a.id || "", disabled: !!a.id }), na = h("input", { value: a.name || "" }), p = h("input", { value: a.package || "", placeholder: "com.example.app", autocapitalize: "none" }); const d = dialog(a.id ? "앱 수정" : "앱 추가", h("form", { onsubmit: act(async () => { await api(a.id ? "PUT" : "POST", "/apps" + (a.id ? "/" + a.id : ""), { id: id.value, name: na.value, package: p.value }); d.close(); show(); }, "저장했어요") }, F("번호 (영문, 관리용)", id), F("앱 이름", na), F("패키지 이름 (모르면 비워 두세요. 이름으로 찾아요)", p), h("button.main", {}, "저장"))); };
    return [card("", h("div.find", {}, cat, can("editor") && h("button", { type: "button", onclick: () => skillForm({}, o.apps) }, "스킬 추가")), out),
      card("앱", table(["이름", "패키지", "#스킬", ""], o.apps.map((a) => [a.name, a.package || h("span.soft", {}, "이름으로 찾음"), n(a.skills), can("editor") && h("div.row", {}, h("button", { onclick: () => appForm(a) }, "수정"), !a.skills && h("button.danger", { onclick: () => sure("앱을 지울까요?", a.name, "지우기", async () => { await api("DELETE", "/apps/" + a.id); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button", { onclick: () => appForm() }, "앱 추가")))];
  }],
  shares: ["스킬 심사", async () => {
    const o = await api("GET", "/shares");
    return [h("p.soft", {}, "고객이 자기 폰에서 성공한 스킬을 올린 것이에요. 순서와 개인정보를 확인하고 공개하면 모든 앱에서 쓸 수 있어요."), o.rows.length ? o.rows.map((r) => {
      const c = h("input", { placeholder: "예: 이동" }), t = h("input", { value: r.goal.slice(0, 60) }), why = h("input", { placeholder: "고객에게 보이는 까닭" });
      return card("", h("div.row.between", {}, h("h2", {}, r.goal), r.status === "wait" ? tag("확인 전", "warn") : r.status === "yes" ? tag("공개함", "ok") : tag("돌려보냄", "bad")), h("p.soft.small", {}, `${r.app} ${r.app_version} (${r.package}) · ${r.phone} · ${r.login || "탈퇴한 계정"} · ${when(r.created)}`), stepList(r.file), h("details", {}, h("summary", {}, "파일 전체 보기"), h("pre", {}, r.file)), r.note && h("p", {}, "돌려보낸 까닭: " + r.note),
        r.status === "wait" && can("editor") && [h("p", {}), h("form", { onsubmit: act(async () => { await api("POST", "/shares/" + r.id, { ok: true, category: c.value, title: t.value }); show(); }, "공개했어요") }, h("div.two", {}, F("분류", c), F("이름", t)), h("p.soft.small", {}, "같은 앱의 같은 일이 이미 있으면 그 스킬의 새 순서가 돼요."), h("button.main", {}, "공개하기")), h("p", {}), h("form.find", { onsubmit: act(async () => { await api("POST", "/shares/" + r.id, { ok: false, note: why.value }); show(); }, "돌려보냈어요") }, why, h("button.danger", {}, "돌려보내기"))]);
    }) : card("", h("p.soft", {}, "아직 올라온 스킬이 없어요"))];
  }],
  crews: ["추천 크루", async () => {
    const o = await api("GET", "/sectors"); o.rows.forEach((r) => photos.add(r.photo));
    const edit = (r) => { const fresh = !r; r = structuredClone(r || { name: "", photo: "shop", kind: "매장", shown: true, place: 1000, crews: [["", "", ""]] }); const items = r.crews.map(([name, work, keys]) => ({ name, work, keys })), on = box(r.shown), place = h("input", { type: "number", min: 0, value: r.place });
      const d = dialog(fresh ? "업종 추가" : r.name, h("form", { onsubmit: act(async () => { await api(fresh ? "POST" : "PUT", "/sectors" + (fresh ? "" : "/" + r.id), { ...r, shown: on.checked, place: place.value, crews: items.map((i) => [i.name, i.work, i.keys]) }); d.close(); show(); }, "저장했어요") }, wordField(r, "name", "업종 이름"), h("div.two", {}, pickField(r, "photo", "사진", [...photos].sort().map((p) => [p, PHOTO[p] || p])), pickField(r, "kind", "종류", ["교육", "매장", "전문", "개인", ...new Set(o.rows.map((x) => x.kind))].filter((x, i, l) => l.indexOf(x) === i).map((x) => [x, x])), F("순서 (작을수록 앞)", place)), C("앱에 보이기", on), h("h2", {}, "크루"), cards(items, "크루", (i) => i.name, (i) => [wordField(i, "name", "이름"), wordField(i, "work", "하는 일", true), wordField(i, "keys", "찾는 말 (쉼표로)")], () => ({ name: "", work: "", keys: "" }), 20), h("p", {}), can("editor") && h("button.main", {}, "저장"))); };
    return [h("p.soft", {}, "앱의 AI 크루 › 채용에 보이는 추천 목록이에요."), card("", table(["업종", "크루", "상태", ""], o.rows.map((r) => [r.name, r.crews.map((c) => c[0]).join(", "), r.shown ? tag("보임", "ok") : tag("숨김"), can("editor") && h("div.row", {}, h("button", { onclick: () => edit(r) }, "고치기"), h("button.danger", { onclick: () => sure("업종을 지울까요?", r.name, "지우기", async () => { await api("DELETE", "/sectors/" + r.id); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button.main", { onclick: () => edit() }, "업종 추가")))];
  }],
  notices: ["공지사항", async () => {
    const o = await api("GET", "/notices");
    const form = (v = {}) => { const t = h("input", { value: v.title || "" }), b = area(v.body), s = box(v.shown !== false), p = box(false); const d = dialog(v.id ? "공지 수정" : "공지 쓰기", h("form", { onsubmit: act(async () => { const r = await api(v.id ? "PUT" : "POST", "/notices" + (v.id ? "/" + v.id : ""), { title: t.value, body: b.value, shown: s.checked, push: p.checked }); d.close(); show(); toast(p.checked ? `저장하고 ${n(r.sent)}대에 알림을 보냈어요` : "저장했어요"); }) }, F("제목", t), F("내용", b), C("앱에 보이기", s), can("owner") && C("지금 폰으로 알림도 보내기 (0.9.6 이상)", p), h("button.main", {}, "저장"))); };
    return [card("", table(["제목", "상태", "쓴 때", ""], o.rows.map((r) => [r.title, r.shown ? tag("보임", "ok") : tag("숨김"), when(r.created), can("editor") && h("div.row", {}, h("button", { onclick: () => form(r) }, "수정"), h("button.danger", { onclick: () => sure("공지를 지울까요?", r.title, "지우기", async () => { await api("DELETE", "/notices/" + r.id); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button.main", { onclick: () => form() }, "공지 쓰기")))];
  }],
  tickets: ["문의", async () => { const o = await api("GET", "/tickets"); return [o.rows.length ? o.rows.map((r) => { const t = area(r.reply); t.setAttribute("aria-label", "답변"); return card("", h("div.row.between", {}, h("div", {}, r.account ? h("a", { href: "#account/" + r.account }, `${r.name} (${r.login})`) : "로그인 안 함", h("span.soft.small", {}, ` · ${r.model} · ${r.app_name} · ${when(r.created)}`)), r.replied ? tag("답변함", "ok") : tag("답변 전", "warn")), h("p", {}, r.body), can("editor") ? h("form", { onsubmit: act(async () => { await api("PUT", "/tickets/" + r.id, { reply: t.value }); show(); }, "답변을 보냈어요") }, t, h("p", {}), h("button.main", {}, r.replied ? "답변 고치기" : "답변 보내기")) : r.reply && h("p.soft", {}, r.reply)); }) : card("", h("p.soft", {}, "아직 문의가 없어요"))]; }],
  errors: ["앱 오류", async () => [list("/errors", "오류, 앱 버전, 기종", (rows) => (rows.length ? h("div", {}, rows.map((r) => h("details", {}, h("summary", {}, r.message, h("span.soft.small", {}, ` · ${r.app_name} · ${r.phone} · ${when(r.created)}`)), h("pre", {}, r.stack || "자세한 기록이 없어요")))) : h("p.soft", {}, "오류가 없어요")))]],
  admins: ["관리자", async () => {
    const o = await api("GET", "/admins"), mine = o.rows.find((r) => r.id === o.me), rows = o.accounts.map((x) => [x.id, `${x.name} (${x.login})`]), self = pick(rows, rows[0]?.[0]), who = pick(rows, rows[0]?.[0]), role = pick([["viewer", "보기"], ["editor", "편집"], ["owner", "소유자"]], "viewer"), none = h("p.soft", {}, "앱에서 구글로 로그인한 계정이 아직 없어요. 앱에서 로그인하면 여기에 보여요.");
    return [card("다른 기기에서 열기", h("p.soft", {}, "10분 동안 한 번 쓸 수 있는 주소를 만들어요. 그 기기에서 누르면 바로 열려요."), h("button.main", { onclick: act(async () => { const u = location.origin + (await api("POST", "/pass", {})).url, box = h("input", { value: u, readonly: true, onclick: () => box.select() }); dialog("이 주소를 다른 기기에서 누르세요", F("주소", box), h("button.main", { onclick: act(async () => { await navigator.clipboard.writeText(u); }, "복사했어요") }, "복사")); }) }, "주소 만들기")),
      !mine.linked && card("내 앱과 연결하기", h("p.soft", {}, "연결하면 SSAI 앱의 메뉴에서 ‘관리 서버’를 눌러 바로 들어와요."), rows.length ? h("div.find", {}, self, h("button.main", { onclick: act(async () => { await api("POST", "/admins", { me: true, account: self.value }); me.linked = true; show(); }, "연결했어요") }, "내 계정으로 연결")) : none),
      card("관리자 목록", table(["계정", "이름", "권한", "마지막 사용", ""], o.rows.map((r) => [r.login, r.name || "-", ROLE[r.role], when(r.last), can("owner") && r.id !== o.me && h("button.danger", { onclick: () => sure("관리자에서 뺄까요?", r.login, "빼기", async () => { await api("DELETE", "/admins/" + r.id); show(); }) }, "빼기")]))),
      can("owner") && card("관리자 추가", h("p.soft", {}, "앱에 로그인한 계정을 골라 주세요. 그 사람의 앱 메뉴에 ‘관리 서버’가 생겨요."), rows.length ? [h("div.two", {}, F("계정", who), F("권한", role)), h("button.main", { onclick: act(async () => { await api("POST", "/admins", { account: who.value, role: role.value }); show(); }, "추가했어요") }, "추가")] : none)];
  }],
  audit: ["작업 이력", async () => [list("/audit", "관리자, 작업", (rows) => table(["언제", "관리자", "작업", "대상", "내용"], rows.map((r) => [when(r.at), r.admin, r.action, r.target, h("span.small.soft", {}, Object.keys(r.detail || {}).length ? JSON.stringify(r.detail) : "")])))]],
};
function skillForm(s, apps) {
  const id = h("input", { value: s.id || "", disabled: !!s.id, placeholder: "예: taxi-call", autocapitalize: "none" }), c = h("input", { value: s.category || "" }), a = pick(apps.map((x) => [x.id, x.name]), s.app || apps[0]?.id), t = h("input", { value: s.title || "" }), g = area(s.goal), an = box(s.answer !== false), p = h("input", { type: "number", min: 0, value: s.place ?? 1000 });
  const d = dialog(s.id ? "스킬 수정" : "스킬 추가", h("form", { onsubmit: act(async () => { const r = await api(s.id ? "PUT" : "POST", "/skills" + (s.id ? "/" + s.id : ""), { id: id.value, category: c.value, app: a.value, title: t.value, goal: g.value, answer: an.checked, place: p.value }); d.close(); toast(r.unshared ? "저장했어요. 할 일이 달라져 공유는 껐어요" : "저장했어요"); s.id ? show() : (location.hash = "skill/" + id.value); }) }, h("div.two", {}, F("번호 (영문, 관리용)", id), F("분류", c), F("앱", a), F("순서 (작을수록 앞)", p)), F("이름", t), F("할 일 (바뀌는 말은 {출발지}처럼 적기)", g), C("결과를 읽어서 알려 주기", an), h("button.main", {}, "저장")));
}
async function skill(id) {
  const s = await api("GET", "/skills/" + id), apps = (await api("GET", "/skills")).apps, set = (to, ask) => h("button" + (to === "stopped" ? ".danger" : to === "shared" ? ".main" : ""), { onclick: () => sure(...ask, ask[2] ?? "확인", async () => { await api("POST", `/skills/${id}/share`, { shared: to }); show(); }) }, ask[2]);
  return [h("p", {}, h("a", { href: "#skills" }, "‹ 스킬")),
    card("", h("div.row.between", {}, h("h2", {}, s.title), tag(...SHARE[s.shared])), h("p", {}, s.goal), h("p.soft.small", {}, `${s.category} · ${apps.find((a) => a.id === s.app)?.name} · 고친 때 ${when(s.edited)}` + (s.used.length ? ` · 홈에서 쓰는 곳 ${s.used.length}칸` : "")),
      can("editor") && h("div.row", {}, h("button", { onclick: () => skillForm(s, apps) }, "수정"), s.shared !== "shared" && s.file && set("shared", ["이 스킬을 공유할까요?", "모든 앱이 이 순서를 받아 쓸 수 있어요.", "공유하기"]), s.shared === "shared" && set("none", ["공유를 끌까요?", "새로 받을 수 없어요. 이미 받은 폰에서는 계속 쓸 수 있어요.", "공유 끄기"]), s.shared !== "stopped" && set("stopped", ["이 스킬을 중지할까요?", "이미 받은 폰에서도 멈추고, 홈에서 눌러도 실행하지 않아요.", "중지"]), s.shared === "stopped" && set("none", ["중지를 풀까요?", "다시 쓸 수 있어요. 공유는 따로 켜 주세요.", "중지 풀기"]), h("button.danger", { onclick: () => sure("스킬을 지울까요?", s.title, "지우기", async () => { await api("DELETE", "/skills/" + id); location.hash = "skills"; }) }, "지우기"))),
    card("공유하는 순서", s.file ? [stepList(s.file), h("details", {}, h("summary", {}, "파일 전체 보기"), h("pre", {}, s.file))] : h("p.soft", {}, "아직 없어요. 앱에서는 폰 안의 AI가 직접 해 보며 배워요. 고객이 배운 스킬을 공유 신청하면 심사에서 공개할 수 있어요.")),
    card("앱 버전과 기종별 결과", h("p.soft.small", {}, "결과 보내기에 동의한 폰의 기록이에요."), table(["앱 버전", "기종", "성공", "막힌 단계", "마지막"], s.runs.map((r) => [r.app_version || "-", r.phone || "-", rate(r.good, r.failed), r.stuck || "-", when(r.at)])))];
}
async function account(id) {
  const o = await api("GET", "/accounts/" + id), name = h("input", { value: o.name }), memo = area(o.memo), blocked = o.status !== "active", pw = h("input", { type: "password", autocomplete: "new-password" }), patch = (x) => api("PATCH", "/accounts/" + id, x);
  return [h("p", {}, h("a", { href: "#accounts" }, "‹ 고객 계정")),
    card("", h("div.row.between", {}, h("h2", {}, `${o.name} (${o.email || o.login})`), blocked ? tag("정지", "bad") : tag("사용 중", "ok")), h("p.soft", {}, `${o.google ? "구글 로그인" : "아이디 로그인"} · 가입 ${when(o.created)} · 마지막 사용 ${when(o.last)} · ` + (o.backup ? `서버 보관 ${when(o.backup.at)}` : "서버에 보관한 것 없음")),
      can("editor") && [h("form", { onsubmit: act(async () => { await patch({ name: name.value, memo: memo.value }); }, "저장했어요") }, F("이름", name), F("관리자 메모 (고객에게 안 보임)", memo), h("button.main", {}, "저장")), h("p", {}),
        h("div.row", {}, h("button", { onclick: () => sure(blocked ? "다시 쓸 수 있게 할까요?" : "이 계정을 정지할까요?", blocked ? "고객이 다시 로그인할 수 있어요." : "모든 기기에서 로그아웃되고 다시 로그인할 수 없어요. 전화 응대처럼 폰에서 하는 일은 계속돼요.", blocked ? "정지 풀기" : "정지", async () => { await patch({ status: blocked ? "active" : "blocked" }); show(); }) }, blocked ? "정지 풀기" : "계정 정지"),
          h("button", { onclick: act(async () => { await api("POST", `/accounts/${id}/signout`, {}); show(); }, "모든 기기에서 로그아웃했어요") }, "모든 기기 로그아웃"),
          !o.google && h("button", { onclick: () => { const d = dialog("비밀번호 재설정", h("form", { onsubmit: act(async () => { await api("POST", `/accounts/${id}/password`, { password: pw.value }); d.close(); }, "바꿨어요") }, F("새 비밀번호 (8자 이상)", pw), h("button.main", {}, "바꾸기"))); } }, "비밀번호 재설정"),
          can("owner") && h("button.danger", { onclick: () => sure("계정을 지울까요?", "서버에 있는 이 고객의 보관 자료와 문의가 사라지고 되돌릴 수 없어요. 폰 안의 내용은 남아요.", "계정 지우기", async () => { await api("DELETE", "/accounts/" + id); location.hash = "accounts"; }) }, "계정 지우기"))]),
    card("기기", table(["기종", "안드로이드", "앱 버전", "#링크", "#영상 상담", "마지막 사용"], o.devices.map((d) => [d.model || "-", d.android || "-", d.app_name || "-", n(d.links), n(d.calls), when(d.seen)]))),
    card("공유한 스킬", table(["앱", "할 일", "상태", "올린 때"], o.shares.map((s) => [s.app, s.goal, s.status === "wait" ? tag("확인 전", "warn") : s.status === "yes" ? tag("공개함", "ok") : tag("돌려보냄", "bad"), when(s.created)]))),
    card("문의", table(["내용", "답변", "쓴 때"], o.tickets.map((t) => [t.body, t.reply || tag("답변 전", "warn"), when(t.created)])))];
}
const MENU = [["", ["home"]], ["고객", ["accounts", "devices", "tickets"]], ["앱", ["layout", "skills", "shares", "crews"]], ["운영", ["app", "notices", "errors"]], ["시스템", ["admins", "audit"]]];
const INSIDE = { account: ["accounts", "고객 상세", account], skill: ["skills", "스킬 상세", skill] };
let turn = 0;
async function show() {
  if (!me) return;
  const [name, id] = (location.hash.slice(1) || "home").split("/"), my = ++turn, deep = INSIDE[name], key = deep ? deep[0] : PAGES[name] ? name : "home", title = deep ? deep[1] : PAGES[key][0];
  const main = h("main", {}, h("p.soft", {}, "불러오는 중…"));
  const nav = h("nav", { "aria-label": "관리 메뉴" }, h("div.name", {}, "SSAI 관리"), MENU.map(([g, ks]) => [g && h("div.soft.small.group", {}, g), ks.map((k) => h(k === key ? "a.on" : "a", { href: "#" + k, "aria-current": k === key ? "page" : null, onclick: () => nav.classList.remove("open") }, PAGES[k][0]))]),
    h("div.me", {}, h("div.small.soft", {}, `${ROLE[me.role]}`), h("button.link", { onclick: () => sure("이 기기에서 나갈까요?", me.linked ? "다시 들어오려면 앱의 메뉴에서 관리 서버를 누르세요." : "아직 내 앱 계정을 연결하지 않아, 나가면 다시 들어오기 어려워요. 먼저 관리자 메뉴에서 연결해 주세요.", "나가기", async () => { await api("POST", "/logout", {}); me = null; start(); }) }, "이 기기에서 나가기")));
  const btn = h("button", { "aria-expanded": "false", onclick: () => btn.setAttribute("aria-expanded", nav.classList.toggle("open")) }, "메뉴");
  $("root").replaceChildren(h("div.top", {}, "SSAI 관리", btn), h("div.shell", {}, nav, main));
  try { const parts = deep ? await deep[2](id) : await PAGES[key][1](id); if (my === turn) main.replaceChildren(h("div.head", {}, h("h1", {}, title)), ...parts.flat(9).filter(Boolean)); }
  catch (e) { if (my === turn && me) main.replaceChildren(h("p.bad", {}, e.message), h("button", { onclick: show }, "다시 불러오기")); }
}
async function start() {
  // 주소에 든 열쇠로 바로 들어간다. 열쇠는 주소창과 방문 기록에서 지운다. 아이디와 비밀번호는 묻지 않는다.
  let s, note = ""; const code = location.hash.match(/^#in=([\w-]+)$/)?.[1];
  if (code) { history.replaceState(null, "", location.pathname); try { await api("POST", "/enter", { code }); } catch (e) { note = e.message; } }
  try { s = await api("GET", "/state"); } catch (e) { return $("root").replaceChildren(h("div.gate", {}, h("p", {}, e.message), h("button", { onclick: start }, "다시 시도"))); }
  flags = s.flags; me = s.admin; if (me) return show();
  $("root").replaceChildren(h("div.gate", {}, h("h1", {}, "SSAI 관리"), note && h("p.bad", {}, note), h("p", {}, "SSAI 앱의 메뉴 › 관리 서버를 누르거나, 관리 주소를 눌러 들어와 주세요.")));
}
addEventListener("hashchange", () => (location.hash.startsWith("#in=") ? start() : show()));
start();
