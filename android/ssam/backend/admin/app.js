// 쌤 관리자 화면. 받은 글자는 모두 글자로만 넣는다(innerHTML을 쓰지 않는다)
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
const AI = { base: "기본 제공", openai: "내 OpenAI", claude: "내 Claude", gemini: "내 Gemini", gemma: "폰 안의 Gemma" };
const KIND = { session: "대화", class: "수업", profile: "프로필", hub: "계획·메모", kept: "관심 과정·교재", school: "시험지 선택", likes: "찜한 책", phrase: "저장한 표현" };
const CORNER = { ride: "오늘의 과정", moods: "상황", path: "다음 순서", mine: "펴 둔 책", series: "시리즈", shelf: "책 진열", subjects: "과목", box: "정체불명 책", note: "안내 띠" };
let timer;
function toast(t) { const e = $("toast"); e.textContent = t; e.className = "on"; clearTimeout(timer); timer = setTimeout(() => (e.className = ""), 3200); }
async function api(method, path, data) {
  let r;
  try { r = await fetch("/admin/api" + path, { method, headers: { "x-ssam-admin": "1", ...(data ? { "content-type": "application/json" } : {}) }, body: data ? JSON.stringify(data) : undefined }); }
  catch { throw Error("서버에 연결하지 못했어요"); }
  const o = await r.json().catch(() => ({}));
  if (r.status === 401 && me) { me = null; start(); throw Error("다시 로그인해 주세요"); }
  if (!r.ok) throw Error(o.error || "잠깐 문제가 생겼어요");
  return o;
}
/** 누르는 동안 잠그고, 안 되면 이유를 알린다 */
const act = (fn, done) => async (ev) => {
  ev?.preventDefault?.();
  const b = ev?.submitter || (ev?.currentTarget?.tagName === "BUTTON" ? ev.currentTarget : null);
  if (b) b.disabled = true;
  try { const r = await fn(ev); if (done) toast(done); return r; } catch (e) { toast(e.message); } finally { if (b) b.disabled = false; }
};
const when = (t) => (t ? new Date(t).toLocaleString("ko-KR", { timeZone: "Asia/Seoul", year: "2-digit", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" }) : "-");
const n = (x) => Number(x || 0).toLocaleString("ko-KR");
const F = (label, input) => h("label.f", {}, h("span", {}, label), input);
const C = (label, input) => h("label.c", {}, input, label);
const box = (checked) => h("input", { type: "checkbox", checked: !!checked });
const card = (title, ...x) => h("section.card", {}, title && h("h2", {}, title), ...x);
const tag = (t, c = "") => h("span.tag" + (c && "." + c), {}, t);
/** 앱의 구매하기 버튼이 여는 곳. 주소가 없으면 교보문고에서 책 이름으로 찾는다 (앱의 shopUrl과 같다) */
const shop = (title, url) => url || "https://search.kyobobook.co.kr/search?keyword=" + encodeURIComponent(title);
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

const PAGES = {
  home: ["대시보드", async () => {
    const o = await api("GET", "/overview"), max = Math.max(1, ...o.days.map((d) => d.calls));
    const cell = (t, v, go, sub) => h("div.card", {}, h("div.soft.small", {}, t), h("div.num", {}, v), sub && h("div.soft.small", {}, sub), go && h("a.small", { href: "#" + go }, "보기"));
    const bars = h("div.bars", { role: "img", "aria-label": "최근 14일 AI 사용: " + o.days.map((d) => `${d.day} ${d.calls}번`).join(", ") }, o.days.map((d, i) => { const b = h("i", {}); b.style.height = (d.calls / max) * 80 + "%"; return h("div", {}, d.calls ? n(d.calls) : "", b, i % 2 ? "\u00a0" : d.day); }));
    return [!o.keys && h("div.notice", {}, "기본 AI 키가 없어요. 키를 넣기 전에는 고객이 기본 제공 AI를 쓸 수 없어요. ", h("a", { href: "#ai" }, "키 넣기")),
      !o.books && h("div.notice", {}, "책방이 비어 있어요. 앱에는 견본만 보여요. ", h("a", { href: "#files" }, "책 파일 올리기")),
      h("div.grid", {}, cell("고객", n(o.accounts), "accounts", `이번 주 +${n(o.fresh)}`), cell("하루 안에 쓴 고객", n(o.active)), cell("기기", n(o.devices), "devices"), cell("오늘 AI 답변", n(o.ai), "ai", `기본 제공 ${n(o.base)}번`), cell("확인할 책 파일", n(o.files), "files"), cell("답할 문의", n(o.tickets), "tickets"), cell("확인할 이름표", n(o.labels), "labels"), cell("하루 안의 앱 오류", n(o.errors), "errors"), cell("DB 크기", (o.bytes / 1e6).toFixed(0) + "MB")),
      card("최근 14일 AI 답변", bars)];
  }],
  accounts: ["고객 계정", async () => [list("/accounts", "아이디, 이름, 학교", (rows) => table(["아이디", "이름", "학교", "상태", "마지막 사용"], rows.map((r) => ({ go: () => (location.hash = "account/" + r.id), cells: [r.login, r.name, [r.school, r.grade].filter(Boolean).join(" ") || "-", r.status === "active" ? tag("사용 중", "ok") : tag("정지", "bad"), when(r.last_at)] })), "아직 가입한 고객이 없어요"))]],
  devices: ["기기", async () => [list("/devices", "기종, 아이디, 앱 버전", (rows) => table(["기종", "안드로이드", "앱 버전", "고객", "마지막 사용"], rows.map((r) => ({ go: r.account_id && (() => (location.hash = "account/" + r.account_id)), cells: [r.model || "-", r.android || "-", `${r.app_name} (${r.app_code})`, r.login || "로그인 안 함", when(r.last_at)] }))))]],
  ai: ["AI 쌤", async () => {
    const o = await api("GET", "/ai"), s = o.set, key = o.keys[0];
    const on = box(s.default_on), model = h("input", { value: s.model }), lim = h("input", { type: "number", min: 0, value: s.daily_limit }), ps = Object.fromEntries(Object.keys(s.providers).map((k) => [k, box(s.providers[k])]));
    const typed = h("input", { type: "password", autocomplete: "off", placeholder: "sk-…", "aria-label": "OpenAI 키" }), note = h("p.small", { "aria-live": "polite" });
    return [card("기본 OpenAI 키", h("p.soft", {}, "고객이 AI를 따로 고르지 않았을 때만 로그인한 앱에 내려가요. 사용 한도를 건 전용 키를 넣어 주세요."),
        h("p", {}, key ? [tag("등록됨", "ok"), ` ${key.hint} · ${when(key.updated_at)}`] : tag("없음", "warn")),
        can("owner") && h("form", { onsubmit: act(async () => { await api("PUT", "/ai/key", { key: typed.value }); typed.value = ""; show(); }, "키를 저장했어요") }, F(key ? "새 키로 바꾸기" : "키 넣기", typed), h("div.row", {}, h("button.main", {}, "키 저장"), key && h("button", { type: "button", onclick: act(async () => { note.textContent = "확인하고 있어요…"; const r = await api("POST", "/ai/check", {}); note.className = "small " + (r.ok ? "ok" : "bad"); note.textContent = r.note; }) }, "연결 확인"), key && h("button.danger", { type: "button", onclick: () => sure("기본 키를 지울까요?", "지우면 AI를 고르지 않은 고객은 답을 받을 수 없어요.", "지우기", async () => { await api("DELETE", "/ai/key"); show(); }) }, "지우기")), note)),
      card("기본 AI 설정", h("form", { onsubmit: act(() => api("PUT", "/ai", { default_on: on.checked, model: model.value, daily_limit: lim.value, providers: Object.fromEntries(Object.entries(ps).map(([k, b]) => [k, b.checked])) }), "저장했어요") },
        C("기본 AI 제공하기", on), h("div.two", {}, F("모델", model), F("한 사람이 하루에 쓸 수 있는 횟수 (0은 제한 없음)", lim)), h("p.soft.small", {}, "고객이 앱에서 고를 수 있는 AI"), Object.entries(ps).map(([k, b]) => C(AI[k], b)), can("editor") && h("button.main", {}, "저장"))),
      card("최근 14일 사용", table(["날짜", "AI", "#답변", "#실패", "#고객"], o.usage.map((u) => [u.day, AI[u.provider] || u.provider, n(u.calls), n(u.failed), n(u.people)])))];
  }],
  store: ["책방", async (only) => {
    const o = await api("GET", "/store");
    const names = (rows) => rows.map((r) => [r.code, r.name]);
    const course = pick([["", "모든 과정"], ...names(o.courses)]), subject = pick([["", "모든 과목"], ...names(o.subjects)]), file = pick([["", "모든 책"], ["yes", "파일이 연결된 책"], ["no", "파일이 없는 책"]]), buy = pick([["", "모든 구매 연결"], ["yes", "직접 연결한 책"], ["no", "교보문고 검색"]]), cover = pick([["", "표지 모두"], ["yes", "표지 있는 책"], ["no", "표지 없는 책"]]);
    if (only === "covers") cover.value = "yes";
    if (only === "files") file.value = "yes";
    const edit = (b, load) => {
      const inside = h("div", {}, h("p.soft", {}, "불러오는 중…"));
      const t = h("input", { value: b.title }), se = h("input", { value: b.series }), li = h("input", { value: b.line }), u = h("input", { value: b.buy_url, placeholder: "https://" }), v = box(b.visible), su = pick(names(o.subjects), b.subject), co = pick(names(o.courses), b.course), mo = pick(names(o.moods), b.mood);
      const d = dialog("책 수정", b.cover && h("div.row", {}, h("img.cover.big", { src: b.cover, alt: b.title + " 표지" }), can("editor") && h("button", { type: "button", onclick: act(async () => { await api("DELETE", `/books/${b.id}/cover`); d.close(); load(1); }, "표지를 뺐어요") }, "표지 빼기")), h("form", { onsubmit: act(async () => { await api("PUT", "/books/" + b.id, { title: t.value, series: se.value, line: li.value, buy_url: u.value, visible: v.checked, subject: su.value, course: co.value, mood: mo.value }); d.close(); load(1); }, "저장했어요") }, F("책 이름", t), F("시리즈", se), F("한 줄 소개", li), F("구매하기 버튼이 여는 주소", u), h("div.row.between", {}, h("span.soft.small", {}, "출판사나 서점의 이 책 페이지 주소를 넣으세요. 비워 두면 교보문고에서 책 이름으로 찾아요."), h("button", { type: "button", onclick: () => window.open(shop(t.value.trim(), u.value.trim()), "_blank", "noopener") }, "열어 보기")), h("div.two", {}, F("과목", su), F("과정", co), F("상황", mo)), C("앱에 보이기", v), can("editor") && h("button.main", {}, "저장")), h("h2.gap", {}, "파일"), inside);
      api("GET", `/books/${b.id}/files`).then((o) => inside.replaceChildren(table(["문서 ID", "구성", "파일"], o.rows.map((f) => [f.document_id, f.part, f.url ? h("a", { href: f.url }, `${f.file_name} (${size(f.file_size)})`) : h("span.soft", {}, "없음")]))), (e) => toast(e.message));
    };
    return [card("책방 자료", h("p", {}, `책 ${n(o.books)}권, 문서 ${n(o.items)}개`), h("p.soft.small", {}, "책은 '책 파일' 메뉴에서 파일을 올려 넣어요. 고친 내용은 앱에 1분 안에 반영돼요."), o.books ? h("p", {}, `표지 있는 책 ${n(o.covers.ok)}권` + (o.covers.checking ? ` · AI가 확인 중 ${n(o.covers.checking)}권` : "")) : null, h("div.row", {}, o.books && can("editor") && h("button", { onclick: act(coverDialog) }, "표지 가져오기 명령"), h("a", { href: "#files" }, "책 파일 올리기"))),
      o.books ? h("div", {}, h("h2", {}, "책 목록"), list("/books", "책 이름, 시리즈", (rows, load) => table(["표지", "책", "과정", "과목", "#문서", "#파일", "구매하기", "상태"], rows.map((b) => ({ go: () => edit(b, load), cells: [b.cover ? h("img.cover", { src: b.cover, alt: "", loading: "lazy" }) : "", b.title, o.courses.find((c) => c.code === b.course)?.name || b.course, o.subjects.find((c) => c.code === b.subject)?.name || b.subject, n(b.items), b.files ? n(b.files) : h("span.soft", {}, "없음"), h("a", { href: shop(b.title, b.buy_url), target: "_blank", rel: "noopener noreferrer", onclick: (e) => e.stopPropagation() }, b.buy_url ? new URL(b.buy_url).hostname.replace(/^www\./, "") : "교보문고 검색"), b.visible ? tag("보임", "ok") : tag("숨김")] }))), [["cover", cover], ["file", file], ["buy", buy], ["course", course], ["subject", subject]])) : null,
      o.books ? card("책방 화면 순서", table(["#순서", "종류", "제목", "덧붙임", "보이기", ""], o.sections.map((s) => { const so = h("input", { type: "number", value: s.sort, "aria-label": "순서" }), t = h("input", { value: s.title, "aria-label": "제목" }), no = h("input", { value: s.note, "aria-label": "덧붙임" }), v = box(s.visible); v.setAttribute("aria-label", "보이기"); return [so, CORNER[s.kind] || s.kind, t, no, v, can("editor") && h("button", { onclick: act(async () => { await api("PUT", "/sections/" + s.id, { sort: so.value, title: t.value, note: no.value, visible: v.checked }); show(); }, "저장했어요") }, "저장")]; }))) : null,
      o.books ? card("문구", o.texts.map((t) => { const i = h("input", { value: t.value }); return h("div.row", {}, h("div.grow", {}, F(t.key, i)), can("editor") && h("button", { onclick: act(() => api("PUT", "/store/text", { key: t.key, value: i.value }), "저장했어요") }, "저장")); })) : null];
  }],
  files: ["책 파일", filesPage],
  labels: ["책 이름표", async () => { const o = await api("GET", "/labels"); return [card("", h("p.soft", {}, "고객이 정체불명 책에 붙인 이름표예요. 승인하면 모든 고객의 책방에 반영돼요."), table(["제안한 이름", "분류", "고객", "상태", ""], o.rows.map((r) => [h("div", {}, r.title, h("div.soft.small", {}, "지금: " + (r.now_title || "없음"))), `${r.course_name || r.course} · ${r.subject_name || r.subject}`, r.login || "-", r.status === "open" ? tag("확인 전", "warn") : r.status === "done" ? tag("승인", "ok") : tag("거절"), r.status === "open" && can("editor") && h("div.row", {}, h("button.main", { onclick: act(async () => { await api("PUT", "/labels/" + r.id, { status: "done" }); show(); }, "승인했어요") }, "승인"), h("button", { onclick: act(async () => { await api("PUT", "/labels/" + r.id, { status: "no" }); show(); }, "거절했어요") }, "거절"))])))]; }],
  app: ["앱 버전·기능", async () => {
    const o = await api("GET", "/app"), fs = Object.fromEntries(Object.keys(flags).map((k) => [k, box(o.set.flags[k])])), closed = box(o.set.closed), note = h("input", { value: o.set.closed_note, placeholder: "예) 오후 3시까지 점검해요" });
    const form = (v = {}) => { const c = h("input", { type: "number", min: 1, value: v.code || "" }), na = h("input", { value: v.name || "", placeholder: "0.11.0" }), u = h("input", { value: v.url || "", placeholder: "https://" }), t = h("textarea", { value: v.note || "" }), r = box(v.required), s = box(v.visible !== false); const d = dialog(v.code ? "버전 수정" : "버전 등록", h("form", { onsubmit: act(async () => { await api("POST", "/versions", { code: c.value, name: na.value, url: u.value, note: t.value, required: r.checked, visible: s.checked }); d.close(); show(); }, "저장했어요") }, h("div.two", {}, F("버전 번호 (versionCode)", c), F("이름", na)), F("받을 주소", u), F("바뀐 점", t), C("앱에 알리기", s), C("꼭 업데이트해야 쓸 수 있게 하기", r), h("button.main", {}, "저장"))); };
    return [card("앱 버전", h("p.soft.small", {}, "여기에 등록한 번호보다 낮은 앱에 업데이트 안내가 떠요."), table(["번호", "이름", "종류", "#기기", ""], o.versions.map((v) => [v.code, v.name, v.required ? tag("필수", "bad") : v.visible ? tag("안내", "ok") : tag("숨김"), n(v.devices), can("editor") && h("div.row", {}, h("button", { onclick: () => form(v) }, "수정"), h("button.danger", { onclick: () => sure("이 버전을 지울까요?", `${v.name} 안내가 사라져요.`, "지우기", async () => { await api("DELETE", "/versions/" + v.code); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button", { onclick: () => form() }, "버전 등록"))),
      card("기능 켜기", h("form", { onsubmit: act(() => api("PUT", "/app", { closed: closed.checked, closed_note: note.value, flags: Object.fromEntries(Object.entries(fs).map(([k, b]) => [k, b.checked])) }), "저장했어요. 앱을 다시 열면 반영돼요") }, Object.entries(fs).map(([k, b]) => C(flags[k], b)), h("p", {}), C("점검 중 안내 띄우기", closed), F("점검 안내 문구", note), can("editor") && h("button.main", {}, "저장")))];
  }],
  notices: ["공지사항", async () => {
    const o = await api("GET", "/notices");
    const form = (v = {}) => { const t = h("input", { value: v.title || "" }), b = h("textarea", { value: v.body || "" }), s = box(v.visible !== false); const d = dialog(v.id ? "공지 수정" : "공지 쓰기", h("form", { onsubmit: act(async () => { await api(v.id ? "PUT" : "POST", "/notices" + (v.id ? "/" + v.id : ""), { title: t.value, body: b.value, visible: s.checked }); d.close(); show(); }, "저장했어요") }, F("제목", t), F("내용", b), C("앱에 보이기", s), h("button.main", {}, "저장"))); };
    return [card("", table(["제목", "상태", "쓴 때", ""], o.rows.map((r) => [r.title, r.visible ? tag("보임", "ok") : tag("숨김"), when(r.created_at), can("editor") && h("div.row", {}, h("button", { onclick: () => form(r) }, "수정"), h("button.danger", { onclick: () => sure("공지를 지울까요?", r.title, "지우기", async () => { await api("DELETE", "/notices/" + r.id); show(); }) }, "지우기"))])), can("editor") && h("p", {}, h("button.main", { onclick: () => form() }, "공지 쓰기")))];
  }],
  tickets: ["문의", async () => { const o = await api("GET", "/tickets"); return [o.rows.length ? o.rows.map((r) => { const t = h("textarea", { value: r.reply, "aria-label": "답변" }); return card("", h("div.row.between", {}, h("div", {}, h("a", { href: "#account/" + r.account_id }, `${r.name} (${r.login})`), h("span.soft.small", {}, ` · ${r.app_name} · ${when(r.created_at)}`)), r.status === "open" ? tag("답변 전", "warn") : tag("답변함", "ok")), h("p", {}, r.body), can("editor") ? [t, h("p", {}), h("button.main", { onclick: act(async () => { await api("PUT", "/tickets/" + r.id, { reply: t.value }); show(); }, "답변을 보냈어요") }, r.reply ? "답변 고치기" : "답변하기")] : h("p.soft", {}, r.reply)); }) : card("", h("p.soft", {}, "아직 문의가 없어요"))]; }],
  errors: ["앱 오류", async () => [list("/errors", "오류, 기종, 앱 버전", (rows) => h("div", {}, rows.length ? rows.map((r) => h("details", {}, h("summary", {}, r.message, h("span.soft.small", {}, ` · ${r.phone} · ${r.app_name} · ${r.login || "로그인 안 함"} · ${when(r.created_at)}`)), h("pre", {}, r.stack || "자세한 내용 없음"))) : h("p.soft", {}, "모인 오류가 없어요")))]],
  admins: ["관리자", async () => {
    const o = await api("GET", "/admins"), l = h("input", { autocomplete: "off" }), p = h("input", { type: "password", autocomplete: "new-password" }), r = pick([["viewer", "보기"], ["editor", "편집"], ["owner", "소유자"]], "viewer"), old = h("input", { type: "password", autocomplete: "current-password" }), nw = h("input", { type: "password", autocomplete: "new-password" });
    return [card("관리자 목록", table(["아이디", "권한", "마지막 사용", ""], o.rows.map((a) => [a.login, ROLE[a.role], when(a.last_at), can("owner") && a.login !== me.login && h("button.danger", { onclick: () => sure("관리자를 지울까요?", a.login, "지우기", async () => { await api("DELETE", "/admins/" + a.id); show(); }) }, "지우기")]))),
      can("owner") && card("관리자 추가", h("form", { onsubmit: act(async () => { await api("POST", "/admins", { login: l.value, password: p.value, role: r.value }); show(); }, "추가했어요") }, h("div.two", {}, F("아이디", l), F("처음 비밀번호 (8자 이상)", p), F("권한", r)), h("button.main", {}, "추가"))),
      card("내 비밀번호 바꾸기", h("form", { onsubmit: act(async () => { await api("POST", "/password", { old: old.value, password: nw.value }); old.value = nw.value = ""; }, "바꿨어요") }, h("div.two", {}, F("지금 비밀번호", old), F("새 비밀번호 (8자 이상)", nw)), h("button", {}, "바꾸기")))];
  }],
  audit: ["작업 이력", async () => [list("/audit", "관리자, 작업", (rows) => table(["언제", "관리자", "작업", "대상", "내용"], rows.map((r) => [when(r.at), r.admin, r.action, r.target, h("span.small.soft", {}, Object.keys(r.detail || {}).length ? JSON.stringify(r.detail) : "")])))]],
};
async function account(id) {
  const o = await api("GET", "/accounts/" + id), name = h("input", { value: o.name }), memo = h("textarea", { value: o.memo }), lim = h("input", { type: "number", min: 0, value: o.ai_limit ?? "", placeholder: "전체 설정을 따름" }), blocked = o.status !== "active", pw = h("input", { type: "password", autocomplete: "new-password" });
  const patch = (x) => api("PATCH", "/accounts/" + id, x);
  return [h("p", {}, h("a", { href: "#accounts" }, "‹ 고객 계정")),
    card("", h("div.row.between", {}, h("h2", {}, `${o.name} (${o.login})`), blocked ? tag("정지", "bad") : tag("사용 중", "ok")), h("p.soft", {}, `${[o.school, o.grade].filter(Boolean).join(" ") || "학교 설정 안 함"} · 가입 ${when(o.created_at)} · 마지막 사용 ${when(o.last_at)}`),
      can("editor") && [h("form", { onsubmit: act(async () => { await patch({ name: name.value, memo: memo.value, ai_limit: lim.value }); }, "저장했어요") }, h("div.two", {}, F("이름", name), F("하루 기본 AI 횟수", lim)), F("관리자 메모 (고객에게 안 보임)", memo), h("button.main", {}, "저장")), h("p", {}),
        h("div.row", {}, h("button", { onclick: () => sure(blocked ? "다시 쓸 수 있게 할까요?" : "이 계정을 정지할까요?", blocked ? "고객이 다시 로그인할 수 있어요." : "모든 기기에서 로그아웃되고 다시 로그인할 수 없어요.", blocked ? "정지 풀기" : "정지", async () => { await patch({ status: blocked ? "active" : "blocked" }); show(); }) }, blocked ? "정지 풀기" : "계정 정지"),
          h("button", { onclick: act(async () => { await api("POST", `/accounts/${id}/signout`, {}); show(); }, "모든 기기에서 로그아웃했어요") }, "모든 기기 로그아웃"),
          h("button", { onclick: () => { const d = dialog("비밀번호 재설정", h("form", { onsubmit: act(async () => { await api("POST", `/accounts/${id}/password`, { password: pw.value }); d.close(); }, "바꿨어요") }, F("새 비밀번호 (8자 이상)", pw), h("button.main", {}, "바꾸기"))); } }, "비밀번호 재설정"),
          can("owner") && h("button.danger", { onclick: () => sure("계정을 지울까요?", "서버에 있는 이 고객의 기록이 모두 사라지고 되돌릴 수 없어요.", "계정 지우기", async () => { await api("DELETE", "/accounts/" + id); location.hash = "accounts"; }) }, "계정 지우기"))]),
    card("기기", table(["기종", "앱 버전", "상태", "마지막 사용"], o.devices.map((d) => [`${d.model} · 안드로이드 ${d.android}`, d.app_name, d.on ? tag("로그인 중", "ok") : tag("로그아웃"), when(d.last_at)]))),
    card("수업", table(["수업", "과목", "쌤", "#완료한 날"], o.classes.map((c) => [c.name || "-", c.subject || "-", c.teacher || "-", n(c.done)]), "아직 동기화된 수업이 없어요")),
    card("서버에 저장된 기록", h("p.soft.small", {}, "대화 내용은 여기서 볼 수 없어요."), table(["종류", "#개수", "마지막 저장"], o.counts.map((c) => [KIND[c.kind] || c.kind, n(c.n), when(c.at)]))),
    card("AI 사용", table(["날짜", "AI", "#답변", "#실패"], o.usage.map((u) => [u.day, AI[u.provider] || u.provider, n(u.calls), n(u.failed)])))];
}

// ---- 책 파일: 파일은 이 브라우저에서 버킷으로 바로 간다. 서버에는 이름과 크기만 묻는다
const size = (b) => (b >= 1e9 ? (b / 1e9).toFixed(1) + "GB" : b >= 1e6 ? Math.round(b / 1e6) + "MB" : (b ? Math.max(1, Math.round(b / 1e3)) : 0) + "KB");
const jobs = [];
let tray, trayFolded = false, onSent = null;
const STATE = { wait: "기다리는 중", go: "", end: "마무리하는 중", done: "연결됨", check: "확인 필요", have: "이미 있음", no: "올릴 수 없음", fail: "실패", stop: "취소함" };
function drawTray() {
  if (!jobs.length) { tray?.remove(); tray = null; return; }
  const left = jobs.filter((j) => ["wait", "go", "end"].includes(j.state)).length;
  if (!tray) { tray = h("section", { id: "tray", "aria-label": "올리는 파일" }); document.body.append(tray); }
  const fold = h("button.link", { onclick: () => { trayFolded = !trayFolded; drawTray(); } }, trayFolded ? "펴기" : "접기");
  tray.replaceChildren(h("div.row.between", {}, h("b", {}, left ? `올리는 중 ${jobs.length - left}/${jobs.length}` : `${jobs.length}개 처리함`), h("div.row", {}, fold, !left && h("button.link", { onclick: () => { jobs.length = 0; drawTray(); } }, "닫기"))),
    !trayFolded && h("div.list", {}, jobs.map((j) => j.el)));
}
function paint(j) {
  const p = j.state === "go" ? Math.floor((j.sent / j.file.size) * 100) : ["end", "done", "check", "have"].includes(j.state) ? 100 : 0;
  const kind = { done: "ok", have: "ok", check: "warn", fail: "bad", no: "bad" }[j.state] || "", live = ["wait", "go"].includes(j.state);
  const bar = h("div.bar" + (kind && "." + kind), { role: "progressbar", "aria-valuenow": p, "aria-valuemin": 0, "aria-valuemax": 100, "aria-label": j.file.name }, h("i", {})); bar.firstChild.style.width = p + "%";
  j.el.replaceChildren(h("div.row.between", {}, h("span.fname", { title: j.file.name }, j.file.name), live ? h("button.link", { "aria-label": j.file.name + " 취소", onclick: () => { j.state = "stop"; j.xhr?.abort(); paint(j); drawTray(); pump(); } }, "취소") : j.state === "fail" ? h("button.link", { onclick: () => { j.state = "wait"; j.tries = 0; j.sent = 0; paint(j); drawTray(); pump(); } }, "다시") : null),
    bar, h("div.small.soft", {}, j.state === "go" ? `${p}% · ${size(j.sent)} / ${size(j.file.size)}` : [STATE[j.state], j.note].filter(Boolean).join(" · ")));
}
const set = (j, state, note = "") => { j.state = state; j.note = note; paint(j); };
function take(files) {
  if (!can("editor")) return toast("보기만 할 수 있는 계정이에요");
  for (const f of files) {
    if (jobs.some((j) => j.file.name === f.name && j.file.size === f.size && !["fail", "stop", "no"].includes(j.state))) continue;
    const j = { file: f, state: "wait", sent: 0, tries: 0, note: "", el: h("div.job", {}) }; jobs.push(j); paint(j);
  }
  trayFolded = false; drawTray(); pump();
}
let asking = false;
/** 임시 주소는 여러 개씩 받고, 파일은 세 개씩 같이 보낸다 */
async function pump() {
  if (asking) return;
  const need = jobs.filter((j) => j.state === "wait" && !j.plan).slice(0, 40);
  if (need.length) {
    asking = true;
    try {
      const o = await api("POST", "/files/sign", { files: need.map((j) => ({ name: j.file.name, size: j.file.size })) });
      need.forEach((j, i) => { const p = o.files[i]; if (j.state !== "wait") return; if (p.state === "put") j.plan = p; else set(j, p.state === "have" ? "have" : "no", p.note); });
    } catch (e) { need.forEach((j) => j.state === "wait" && set(j, "fail", e.message)); }
    asking = false; drawTray(); onSent?.();
  }
  while (jobs.filter((j) => ["go", "end"].includes(j.state)).length < 3) { const j = jobs.find((x) => x.state === "wait" && x.plan); if (!j) break; send(j); }
  if (!asking && jobs.some((j) => j.state === "wait" && !j.plan)) pump();
}
function send(j) {
  set(j, "go"); drawTray();
  const x = (j.xhr = new XMLHttpRequest()); let last = 0;
  x.open("PUT", j.plan.url);
  x.upload.onprogress = (e) => { j.sent = e.loaded; if (Date.now() - last > 200 && j.state === "go") { last = Date.now(); paint(j); } };
  const wrong = (why) => { if (j.state === "stop") return; j.plan = null; j.sent = 0; if (++j.tries < 3) { set(j, "wait", "다시 시도해요"); setTimeout(pump, 1500 * j.tries); } else { set(j, "fail", why); drawTray(); pump(); } };
  x.onerror = () => wrong("버킷에 연결하지 못했어요");
  x.onload = async () => {
    if (x.status !== 200) return wrong(`버킷이 ${x.status}로 답했어요`);
    set(j, "end");
    try { const r = await api("POST", "/files/done", { id: j.plan.id }); set(j, r.status === "done" ? "done" : "check", r.status === "done" ? "문서 " + j.plan.doc : r.note); } catch (e) { return wrong(e.message); }
    drawTray(); onSent?.(); pump();
  };
  x.send(j.file);
}
addEventListener("beforeunload", (e) => { if (jobs.some((j) => ["wait", "go", "end"].includes(j.state))) e.preventDefault(); });
/** 끌어다 놓은 폴더 안의 파일까지 모은다 */
async function dropped(list) {
  const out = [], walk = async (en) => { if (en.isFile) out.push(await new Promise((a, b) => en.file(a, b))); else { const rd = en.createReader(); for (;;) { const some = await new Promise((a, b) => rd.readEntries(a, b)); if (!some.length) break; for (const e of some) await walk(e); } } };
  const ens = [...list.items].map((i) => i.webkitGetAsEntry?.()).filter(Boolean);
  if (!ens.length) return [...list.files];
  for (const e of ens) await walk(e);
  return out.filter((f) => !f.name.startsWith("."));
}
/** 터미널 명령을 컴퓨터 종류별로. more는 프로그램에 더 알려 줄 값 */
function commands(o, more = {}) {
  const all = { SSAM_TOKEN: o.token, ...more };
  const mac = Object.entries(all).map(([k, v]) => `${k}=${v}`).join(" ") + ` python3 -c "$(curl -fsSL ${o.url})"`;
  const win = Object.entries({ SSAM_PATH: "", SSAM_WHAT: "", SSAM_LIMIT: "", ...all }).map(([k, v]) => `$env:${k}='${v}'; `).join("") + `irm ${o.url} -OutFile "$env:TEMP\\ssam_bulk.py"; python "$env:TEMP\\ssam_bulk.py"`;
  const part = (t, sub, c) => h("div.cmd", {}, h("div.row.between", {}, h("b", {}, t), h("button", { onclick: act(() => navigator.clipboard.writeText(c), "복사했어요") }, "복사")), h("p.soft.small", {}, sub), h("pre", { tabindex: 0 }, c));
  const both = [part("맥 · 리눅스", "터미널에 붙여 넣으세요.", mac), part("윈도우", "PowerShell에 붙여 넣으세요. 파이썬이 설치되어 있어야 해요.", win)];
  return /Win/.test(navigator.platform) ? both.reverse() : both;
}
const secret = () => h("p.soft.small", {}, "이 명령어는 하루 동안만 쓸 수 있어요. 다른 사람에게 보여 주지 마세요.");
async function commandDialog() {
  dialog("대량 올리기 명령", h("p", {}, "책 파일이 있는 컴퓨터에 붙여 넣고, 파일이나 폴더를 끌어다 놓으세요. 파일은 서버를 거치지 않고 버킷으로 바로 가요."), commands(await api("POST", "/files/command", {})),
    h("ul.small", {}, h("li", {}, "파일 이름의 끝이나 맨 앞에 문서 ID가 있으면 그 책에 바로 연결돼요."), h("li", {}, "ID가 없으면 AI가 분류를 채우고 여기서 확인해요."), h("li", {}, "폴더에 분류표 CSV가 있으면 책과 문서도 함께 넣어요."), h("li", {}, "끊기면 같은 명령을 다시 실행하세요. 이어서 올려요.")), secret());
}
async function coverDialog() {
  dialog("표지 가져오기 명령", h("p", {}, "PDF가 있는 컴퓨터에 붙여 넣고 폴더를 끌어다 놓으세요. PDF는 올리지 않고 첫 장 그림만 보내요."), commands(await api("POST", "/files/command", {}), { SSAM_WHAT: "covers" }),
    h("ul.small", {}, h("li", {}, "파일 이름의 끝이나 맨 앞에 있는 문서 ID로 책을 찾아요."), h("li", {}, "AI가 표지가 맞는지, 그 책이 맞는지 보고 맞는 것만 붙여요."), h("li", {}, "표지가 없는 책은 앱이 그린 표지가 나와요.")), secret());
}
async function newBookDialog() {
  dialog("새 책 만들기 명령", h("p", {}, "직접 산 책을 스캔한 PDF가 있는 컴퓨터에 붙여 넣으세요. 그 컴퓨터의 Gemma가 새 책을 쓰고, 다 만든 새 책만 버킷에 올려요."), commands(await api("POST", "/files/command", {}), { SSAM_WHAT: "newbook" }),
    h("ul.small", {}, h("li", {}, "처음 한 번 ollama.com/download 에서 Ollama를 설치해야 해요."), h("li", {}, "원본과 겹치는 글이나 답이 안 맞는 문제는 빼요."), h("li", {}, "끊기면 같은 명령을 다시 실행하세요. 이어서 만들어요.")), secret());
}
async function filesPage() {
  let o = await api("GET", "/files"); const base = await api("GET", "/store"), cards = new Map();
  const input = h("input", { type: "file", multiple: true, accept: ".pdf,.epub,.hwp,.hwpx", hidden: true, onchange: () => { take([...input.files]); input.value = ""; } });
  const zone = h("div.drop", {}, h("p", {}, h("b", {}, "파일이나 폴더를 여기에 끌어다 놓으세요")), h("p.soft.small", {}, "PDF, EPUB, HWP · 한 개에 5GB까지"), h("button.main", { onclick: () => input.click() }, "파일 고르기"), input);
  for (const t of ["dragenter", "dragover"]) zone.addEventListener(t, (e) => { e.preventDefault(); zone.classList.add("over"); });
  zone.addEventListener("dragleave", (e) => { if (!zone.contains(e.relatedTarget)) zone.classList.remove("over"); });
  zone.addEventListener("drop", async (e) => { e.preventDefault(); zone.classList.remove("over"); take(await dropped(e.dataTransfer)); });
  const info = h("div.row.small.soft", {}), title = h("h2", {}), all = box(false), listEl = h("div", {}), bulk = h("div.row.pick", {});
  const names = (rows, none) => [["", none], ...rows.map((r) => [r.code, r.name])];
  const courses = [["", "골라 주세요"], ...base.courses.map((c) => [c.code, (base.levels.find((l) => l.code === c.level)?.name || "") + " · " + c.name])];
  const complete = (c) => c.known || c.book.value !== "0" || (c.title.value.trim() && c.subject.value && c.course.value && c.mood.value);
  const draft = (c) => ({ id: c.id, book: Number(c.book?.value || 0), title: c.title?.value, series: c.series?.value, subject: c.subject?.value, course: c.course?.value, mood: c.mood?.value, part: c.part?.value, edition: c.edition?.value });
  const send = async (cs) => { const r = await api("POST", "/files/confirm", { rows: cs.map(draft) }); toast(`${n(r.n)}개를 책방에 넣었어요`); await load(); };
  const away = (cs) => sure("이 파일을 뺄까요?", `${cs.length}개를 버킷에서도 지워요. 내 컴퓨터의 원본은 그대로예요.`, "빼기", async () => { await api("POST", "/files/drop", { ids: cs.map((c) => c.id) }); await load(); });
  function make(r) {
    const c = { id: r.id, known: r.known, ready: r.known || !!r.guess, on: box(false) }; c.on.setAttribute("aria-label", r.name + " 선택"); c.on.addEventListener("change", count);
    const headRow = h("div.row.between", {}, h("label.c.grow", {}, c.on, h("b.fname", { title: r.name }, r.name)), h("span.small.soft", {}, size(r.size)));
    const buttons = () => can("editor") && h("div.row.end", {}, h("button", { onclick: () => away([c]) }, "빼기"), h("button.main", { onclick: act(async () => { if (!complete(c)) throw Error("과목, 과정, 종류를 모두 골라 주세요"); await send([c]); }) }, "확인"));
    const note = r.note && h("p.small.warnt", {}, r.note);
    if (r.known) { c.el = card("", headRow, h("p", {}, `문서 ID ${r.doc}번에 연결할 파일이에요.`), note, buttons()); return c; }
    if (!r.guess) { c.el = card("", headRow, h("p.soft", {}, "AI가 분류를 고르고 있어요…")); return c; }
    const g = r.guess, near = g.near || [];
    c.sure = !!g.sure;
    c.book = pick([["0", "새 책으로 등록"], ...near.map((b) => [String(b.id), `기존 책: ${b.title}`])], String(g.book || 0));
    c.title = h("input", { value: g.title }); c.series = h("input", { value: g.series });
    c.subject = pick(names(base.subjects, "골라 주세요"), g.subject); c.course = pick(courses, g.course); c.mood = pick(names(base.moods, "골라 주세요"), g.mood);
    c.part = pick(o.parts.map((x) => [x, x]), g.part); c.edition = pick(o.editions.map((x) => [x, x || "모름"]), g.edition);
    const fresh = h("div.two", {}, F("책 이름", c.title), F("시리즈", c.series), F("과목", c.subject), F("과정", c.course), F("종류", c.mood), F("개정", c.edition));
    const mark = () => { fresh.hidden = c.book.value !== "0"; for (const s of [c.subject, c.course, c.mood]) s.classList.toggle("todo", !s.value); };
    [c.book, c.subject, c.course, c.mood].forEach((s) => s.addEventListener("change", () => { mark(); count(); })); mark();
    c.el = card("", headRow, h("p.small", {}, g.fail ? tag(g.fail, "warn") : g.sure ? tag("AI 확신 높음", "ok") : tag("AI 확신 낮음 · 확인해 주세요", "warn"), g.fail && can("editor") && h("button.link", { onclick: act(async () => { await api("POST", "/files/again", { ids: [c.id] }); await load(); }) }, "AI로 다시")), note,
      h("div.two", {}, F("연결", c.book), F("구성", c.part)), fresh, buttons());
    return c;
  }
  const chosen = () => [...cards.values()].filter((c) => c.on.checked);
  function count() {
    const cs = chosen(), fill = (label, rows, key) => { const s = pick([["", label], ...rows.filter(([v]) => v)], ""); s.setAttribute("aria-label", "고른 파일의 " + label); s.addEventListener("change", () => { for (const c of cs) if (c[key]) { c[key].value = s.value; c[key].dispatchEvent(new Event("change")); } s.value = ""; }); return s; };
    const good = [...cards.values()].filter((c) => c.ready && (c.known ? false : c.sure) && complete(c));
    bulk.replaceChildren(...[h("label.c", {}, all, cs.length ? `${cs.length}개 고름` : "모두 고르기"),
      cs.length && [fill("과목 바꾸기", names(base.subjects, ""), "subject"), fill("과정 바꾸기", courses, "course"), fill("종류 바꾸기", names(base.moods, ""), "mood"), h("button", { onclick: () => away(cs) }, "빼기"), h("button.main", { onclick: act(async () => { const ok = cs.filter((c) => c.ready && complete(c)); if (!ok.length) throw Error("과목, 과정, 종류를 모두 골라 주세요"); await send(ok); if (ok.length < cs.length) toast(`${ok.length}개를 넣었어요. ${cs.length - ok.length}개는 분류를 더 골라 주세요`); }) }, `${cs.length}개 확인`)],
      !cs.length && good.length && h("button", { onclick: act(() => send(good)) }, `확신 높은 ${good.length}개 모두 확인`)].flat(3).filter(Boolean));
  }
  all.addEventListener("change", () => { for (const c of cards.values()) c.on.checked = all.checked; count(); });
  /** 새로 온 것만 그린다. 고치고 있던 칸은 그대로 둔다 */
  function draw() {
    const rows = o.rows.filter((r) => r.status === "wait"), ids = new Set(rows.map((r) => r.id));
    for (const [id, c] of cards) if (!ids.has(id)) { c.el.remove(); cards.delete(id); }
    for (const r of rows) { const old = cards.get(r.id); if (old && (old.ready || (!r.guess && !r.known))) continue; const c = make(r); if (old) { c.on.checked = old.on.checked; old.el.replaceWith(c.el); } else listEl.append(c.el); cards.set(r.id, c); }
    info.replaceChildren(o.linked ? h("a", { href: "#store/files" }, "연결된 책 보기") : "", `${o.linked ? " · " : ""}파일이 연결된 문서 ${n(o.linked)}개 · 파일이 없는 문서 ${n(o.missing)}개 · 모두 ${size(o.bytes || 0)}`);
    title.textContent = `확인할 파일 ${n(o.wait)}개`; bulk.hidden = !cards.size; if (!cards.size) all.checked = false; count();
    none.hidden = !!cards.size;
  }
  const none = h("p.soft", {}, "확인할 파일이 없어요. 이름 끝에 문서 ID가 있는 파일은 바로 연결돼요.");
  async function load() { o = await api("GET", "/files"); draw(); }
  const tick = async () => { if (!zone.isConnected) { onSent = null; return; } if (o.rows.some((r) => r.status === "sending" || (r.status === "wait" && !r.guess && !r.known))) await load().catch(() => {}); setTimeout(tick, 2500); };
  setTimeout(tick, 2500); onSent = () => load().catch(() => {});
  draw();
  return [!o.ready && h("div.notice", {}, "버킷이 서버에 연결되지 않아 파일을 올릴 수 없어요."), can("editor") && zone, h("div.row.between.under", {}, info, can("editor") && h("div.row", {}, h("button", { onclick: act(newBookDialog) }, "새 책 만들기 명령"), h("button", { onclick: act(commandDialog) }, "대량 올리기 명령"))), title, bulk, none, listEl];
}

const MENU = ["home", "accounts", "devices", "ai", "files", "store", "labels", "app", "notices", "tickets", "errors", "admins", "audit"];
let turn = 0;
async function show() {
  if (!me) return;
  const [name, id] = (location.hash.slice(1) || "home").split("/"), my = ++turn, key = name === "account" ? "accounts" : PAGES[name] ? name : "home";
  const main = h("main", {}, h("p.soft", {}, "불러오는 중…"));
  const nav = h("nav", { "aria-label": "관리 메뉴" }, h("div.name", {}, "쌤 관리"), MENU.map((k) => h(k === key ? "a.on" : "a", { href: "#" + k, "aria-current": k === key ? "page" : null, onclick: () => nav.classList.remove("open") }, PAGES[k][0])),
    h("div.me", {}, h("div.small.soft", {}, `${me.login} · ${ROLE[me.role]}`), h("button.link", { onclick: act(async () => { await api("POST", "/logout", {}); me = null; start(); }) }, "로그아웃")));
  const btn = h("button", { "aria-expanded": "false", onclick: () => btn.setAttribute("aria-expanded", nav.classList.toggle("open")) }, "메뉴");
  $("root").replaceChildren(h("div.top", {}, "쌤 관리", btn), h("div.shell", {}, nav, main));
  try {
    const parts = name === "account" ? await account(id) : await PAGES[key][1](id);
    if (my === turn) main.replaceChildren(h("div.head", {}, h("h1", {}, name === "account" ? "고객 상세" : PAGES[key][0])), ...parts.flat(9).filter(Boolean));
  } catch (e) { if (my === turn && me) main.replaceChildren(h("p.bad", {}, e.message), h("button", { onclick: show }, "다시 불러오기")); }
}
async function start() {
  let s, note = "";
  // 주인만 아는 링크로 들어왔으면 바로 연다. 값은 주소창과 방문 기록에서 지운다
  const pass = location.hash.match(/^#in=([\w-]+)$/)?.[1];
  if (pass) { history.replaceState(null, "", location.pathname); try { await api("POST", "/enter", { code: pass }); } catch (e) { note = e.message; } }
  try { s = await api("GET", "/state"); } catch (e) { return $("root").replaceChildren(h("div.gate", {}, h("p", {}, e.message), h("button", { onclick: start }, "다시 시도"))); }
  flags = s.flags; me = s.admin;
  if (me) return show();
  const l = h("input", { autocomplete: "username", autocapitalize: "none" }), p = h("input", { type: "password", autocomplete: "current-password" });
  $("root").replaceChildren(h("div.gate", {}, h("h1", {}, "쌤 관리"), note && h("p.bad", {}, note), h("p.soft", {}, "관리자 링크를 누르면 바로 들어가요."),
    !s.fresh && h("form.card", { onsubmit: act(async () => { await api("POST", "/login", { login: l.value, password: p.value }); await start(); }) }, F("아이디", l), F("비밀번호", p), h("button.main", {}, "로그인"))));
}
addEventListener("hashchange", () => location.hash.startsWith("#in=") ? start() : show());
start();
