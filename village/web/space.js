import * as T from "three";
import { mergeGeometries } from "three/addons/utils/BufferGeometryUtils.js";
var W = Object.fromEntries(`wood 나무|stone 돌|flint 부싯돌|copper_ore 구리 돌|obsidian 흑요석|clay 찰흙|reeds 갈대|fiber 풀줄기|berries 열매|roots 뿌리|mushrooms 버섯|pale_caps 흰버섯|herbs 약초|meat 고기|hide 가죽|fish 물고기|grain 곡식|tin 주석|ochre 붉은 흙|crystal 수정|iron 철|flour 밀가루|bread 빵|stew 국|smoked_fish 훈제 물고기|dried_meat 말린 고기|planks 널빤지|bricks 벽돌|charcoal 숯|copper 구리|leather 다듬은 가죽|cloth 천|rope 밧줄|basket 바구니|stone_axe 돌도끼|copper_axe 구리 도끼|bronze_axe 청동 도끼|iron_axe 쇠도끼|bronze 청동|wrought_iron 쇠|fishing_rod 낚싯대|flint_knife 돌칼|torch 횃불|spear 창|bow 활|raft 뗏목|canoe 통나무배|boat 배|sailboat 돛단배|cart 수레|horse 말|sickle 낫|poultice 약|shield 방패|bronze_sword 청동 검|iron_sword 쇠 검|climbing_gear 등산 도구|longboat 큰 배|bronze_bell 청동 종|
fire 모닥불|hut 집|farm 밭|field 밭|storehouse 창고|store 창고|market 시장|granary 곳간|well 우물|lumber_mill 제재소|docks 부두|smithy 대장간|watchtower 망루|bridge 다리|windmill 풍차|watermill 물레방아|mine 광산|tavern 쉼터|temple 신전|stables 마구간|shipyard 배 짓는 곳|workshop 작업장|library 도서관|shrine 사당|pen 우리|aqueduct 물길 다리|academy 학당|observatory 천문대|courthouse 재판소|theatre 극장|printing_press 인쇄소|guild_hall 조합 회관|glasshouse 유리 공방|clock_tower 시계탑|quern 맷돌|oven 화덕|bed 침대|school 학교|university 대학|statue 조각상|stone_circle 돌 둘레|tower 탑|great_hall 큰 회관|town_wall 성벽|castle 성|lighthouse 등대|mage_tower 마법사 탑|citadel 요새|dungeon 지하 궁|
wall 벽|roof 지붕|door 문|floor 바닥|post 기둥|stairs 계단|hearth 화로|chest 상자|workbench 작업대|kiln 가마|rack 걸이|smelter 용광로|loom 베틀|
firemaking 불 피우기|flintwork 돌 다듬기|weaving 엮기|hunting 사냥|shelter 집 짓기|spirit_lore 옛이야기|agriculture 농사|pottery 도자기|animal_husbandry 짐승 기르기|masonry 돌쌓기|carpentry 나무 다루기|boatbuilding 배 만들기|hedge_magic 들판 마법|copper_working 구리 다루기|bronze_working 청동 다루기|the_wheel 바퀴|writing 글쓰기|sailing 돛 달기|trade 장사|lodecraft 광맥 찾기|iron_working 쇠 다루기|mathematics 셈|currency 돈|engineering 큰 건물 짓기|medicine 의술|warding 지킴|philosophy 생각하는 법|astronomy 별 보기|architecture 건축|law 법|drama 연극|high_sorcery 높은 마법|metallurgy 쇠 녹이기|printing 책 찍기|guilds 조합|glassmaking 유리 만들기|fortification 성 쌓기|navigation 뱃길 찾기|
farming 농사|foraging 채집|cooking 요리|making 만들기|building 짓기|scholarship 공부|woodwork 나무일|stonework 돌일|smithing 대장일|healing 돌보기|fishing 낚시|
joy 기쁨|pride 뿌듯함|gratitude 고마움|relief 안심|awe 놀라움|affection 정|hope 희망|fear 무서움|worry 걱정|anger 화|frustration 답답함|sadness 슬픔|grief 그리움|shame 부끄러움|loneliness 외로움|disgust 역겨움|misery 괴로움|
peak 산봉우리|lake 호수|waterfall 폭포|glacier 빙하|ruins 옛터|settlement 마을|wolf 늑대|deer 사슴|boar 멧돼지|rabbit 토끼|hamlet 작은 마을|village 마을|town 읍|city 도시`.replace(/\n/g, "").split("|").filter(Boolean).map((s) => {
  const i = s.indexOf(" ");
  return [s.slice(0, i), s.slice(i + 1)];
}));
Object.assign(W, { "cave mouth": "동굴", "crystal cavern": "수정 동굴", "great forest": "큰 숲", "hot springs": "온천", "river mouth": "강어귀", "great river's mouth": "큰 강어귀", "standing stones": "선돌", "glowworm grotto": "반딧불 동굴", "great chamber": "큰 동굴", hearth: "화로" });
var w = (k) => k ? W[k] || W[k.replace(/ /g, "_")] || W[k.toLowerCase().replace(/ /g, "_")] || null : null;
var josa = (t, a = "을", b = "를") => {
  const c = t.charCodeAt(t.length - 1) - 44032;
  return c >= 0 && c < 11172 && c % 28 ? a : b;
};
var ACT = { sleep: "자고 있어요", rest: "쉬고 있어요", travel: "걷고 있어요", move: "걷고 있어요", gather: "모으고 있어요", forage: "모으고 있어요", craft: "만들고 있어요", build: "짓고 있어요", study: "공부해요", talk: "이야기해요", lesson: "가르치고 있어요", eat: "밥을 먹어요", tend: "밭을 돌봐요", hunt: "사냥해요", place: "집 조각을 붙여요", shape: "집 조각을 다듬어요", wait: "둘러보고 있어요", watch: "밤을 지켜요", contribute: "다 같이 지어요", design: "새것을 만들어요", tinker: "궁리해요", art: "작품을 만들어요", perform: "노래해요", market: "장을 봐요", offer_trade: "물건을 바꾸자고 해요", respond_trade: "바꿀지 정해요", drop: "짐을 내려놓아요" };
var act = (k, x) => k == "lay_land" ? (LANDN[x] || "땅") + josa(LANDN[x] || "땅") + " 놓고 있어요" : (w(x) && /gather|forage|craft|build|study|lesson|shape/.test(k) ? w(x) + " " : "") + (ACT[k] || "움직이고 있어요");
var LANDN = { floor: "땅", plot: "집터", climb: "올라가는 계단", down: "내려가는 계단", bridge: "다리", grove: "숲", quarry: "돌산", pit: "진흙밭", garden: "텃밭", pool: "연못", mine: "광산", tower: "탑", arch: "아치", tree: "나무", bench: "긴 의자", flag: "깃발", lamp: "등불", road: "길", hut: "집" };
var $ = (i) => document.getElementById(i);
var calm = matchMedia("(prefers-reduced-motion:reduce)");
T.ColorManagement.enabled = false;
var P = { or: "#f0862f", co: "#ee644a", pk: "#f39ab0", te: "#35b5a8", gr: "#2f9a68", bl: "#4467d0", ye: "#f7c83c", cr: "#fff0d2", wh: "#fffdf6", nv: "#262b58", wa: "#8fe3da", wi: "#8a2f52" };
var SKY = [
  { a: "#fbe9a8", b: "#f3c650", c: "#ee8f4a", s: "#b8405f", ink: "#2a2750" },
  { a: "#ffe3cf", b: "#f6a9b0", c: "#b978b4", s: "#7a4aa0", ink: "#3a2350" },
  { a: "#e6e7bd", b: "#6cc8b8", c: "#1f8f99", s: "#1f5f94", ink: "#12384a" },
  { a: "#f7b9a5", b: "#8b7fce", c: "#3b4fa8", s: "#33307f", ink: "#2c1f56" },
  { a: "#fdeec4", b: "#a9d8c8", c: "#4f9fc4", s: "#3f5fae", ink: "#1f2f5c" },
  { a: "#f8efa6", b: "#a8cf7a", c: "#2f9a7c", s: "#1d6a78", ink: "#173f3c" },
  { a: "#ffd9a0", b: "#f28a5c", c: "#c04a72", s: "#7a2f78", ink: "#451a40" },
  { a: "#cfe9ee", b: "#7fb0e6", c: "#7a74cc", s: "#4a48a4", ink: "#242a63" }
];
var U = { sa: { value: new T.Color() }, sb: { value: new T.Color() }, sc: { value: new T.Color() }, sh: { value: new T.Color() }, res: { value: new T.Vector2() }, sx: { value: 0 }, ti: { value: 0 }, nt: { value: 0 }, fg: { value: 0 }, rain: { value: 0 }, snow: { value: 0 } };
var SKYFN = `uniform vec3 sa,sb,sc,sh;uniform vec2 res;
vec3 sky(vec2 f){float v=f.y/res.y;vec3 k=mix(sc,sb,smoothstep(-.05,.5,v));k=mix(k,sa,smoothstep(.42,1.05,v));vec2 q=(f-res*vec2(.5,.56))/res.y;k+=(sa-k)*.42*exp(-dot(q,q)*5.);return k;}
float gn(vec2 f){return (fract(52.9829*fract(dot(f,vec2(.06711,.00584))))-.5)/200.;}`;
var rn = new T.WebGLRenderer({ canvas: $("c"), antialias: true, powerPreference: "high-performance" });
rn.outputColorSpace = T.LinearSRGBColorSpace;
rn.shadowMap.enabled = true;
rn.shadowMap.type = T.PCFSoftShadowMap;
var sc = new T.Scene();
var cam = new T.OrthographicCamera(-1, 1, 1, -1, 1, 260);
var sun = new T.DirectionalLight("#fff", Math.PI);
sc.add(sun, sun.target);
sun.castShadow = true;
sun.shadow.mapSize.set(2048, 2048);
Object.assign(sun.shadow.camera, { left: -22, right: 22, top: 19, bottom: -19, near: 1, far: 150 });
sun.shadow.bias = -8e-4;
sun.shadow.normalBias = 0.04;
sun.shadow.radius = 3;
var skyM;
{
  const m = skyM = new T.Mesh(new T.PlaneGeometry(2, 2), new T.ShaderMaterial({ uniforms: U, depthTest: false, depthWrite: false, vertexShader: "void main(){gl_Position=vec4(position.xy,1.,1.);}", fragmentShader: SKYFN + `uniform float sx,nt,ti;
float h1(float n){return fract(sin(n*91.7)*4375.5);}
float tower(vec2 p,float w,float sd){float id=floor(p.x/w),x=fract(p.x/w)-.5,r=h1(id+sd),hw=.13+.13*h1(id+sd+7.),t=.12+.5*r;float d=step(abs(x),hw)*step(p.y,t);vec2 q=vec2(x*w,p.y-t);if(h1(id+sd+3.)>.4)d=max(d,step(length(q),hw*w));else d=max(d,step(abs(q.x),hw*w*(1.-q.y/(hw*w*1.9)))*step(0.,q.y));
 float ax=abs(x),ay=p.y-t+.1;float a=step(ax,hw*.42)*step(ay,0.)*step(-.07,ay);a=max(a,step(length(vec2(x*w,ay)),hw*w*.42));return d*(1.-a)*smoothstep(.0,.42,p.y+.08)*step(.25,h1(id+sd+11.));}
void main(){vec2 f=gl_FragCoord.xy,p=f/res.y;vec3 k=sky(f);float d=length((f-res*vec2(.5,.62))/res.y);k=mix(k,sa,.38*(1.-smoothstep(.235,.237,d)));
 k=mix(k,mix(k,sc,.24),tower(vec2(p.x+sx*.10,p.y),.34,1.));k=mix(k,mix(k,sc,.42),tower(vec2(p.x+sx*.22,p.y+.16),.46,40.));for(int i=0;i<2;i++){float z=float(i);vec2 g=p*(17.+z*13.)+vec2(sx*.4*(z+1.),0.),d=floor(g),e=fract(g)-.5;float r=h1(d.x*1.7+d.y*13.1+z*5.);k+=nt*step(.8,r)*(.5+.5*sin(ti*(.6+r)+r*40.))*.85*smoothstep(.075,.02,length(e-vec2(r-.9,fract(r*31.)-.5)*.6));}gl_FragColor=vec4(k+gn(f),1.);}` }));
  m.frustumCulled = false;
  m.renderOrder = -9;
  sc.add(m);
}
var RISE = `attribute float dl;uniform float pr;`;
var RISEV = `{float q=clamp(pr*1.9-dl*.9,0.,1.);q=1.-pow(1.-q,3.);transformed.y-=(1.-q)*(9.+dl*7.);}`;
var zero = { value: 0 };
var paint = (pr, base, mu = zero) => {
  const m = new T.MeshLambertMaterial({ color: "#fff" }), u = { ...U, pr, base, mu };
  m.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, u);
    s.vertexShader = s.vertexShader.replace("#include <common>", "#include <common>\n" + RISE + "attribute vec3 col;varying vec3 vC,vW,vN;").replace("#include <begin_vertex>", "#include <begin_vertex>\n" + RISEV + "vC=col;vW=(modelMatrix*vec4(transformed,1.)).xyz;vN=mat3(modelMatrix)*normal;");
    s.fragmentShader = s.fragmentShader.replace("#include <common>", "#include <common>\n" + SKYFN + "uniform float base,mu,fg,nt;varying vec3 vC,vW,vN;").replace("#include <opaque_fragment>", `
  vec3 n=normalize(vN),w=n*n;float up=step(0.,n.y);
  vec3 cT=mix(vC,vec3(1.,.95,.8),.26),cL=mix(vC,sb,.07),cR=mix(vC*vec3(.86,.78,.92),sh,.46);
  vec3 k=cT*w.y*up+cR*w.y*(1.-up)+(n.z>0.?cL:cR)*w.z+cR*w.x;
  float e=max(dot(n,normalize(vec3(-.36,1.,.42))),0.),z=e>.04?clamp(reflectedLight.directDiffuse.r/e,0.,1.):1.;
  k=mix(mix(k,sh,.44),k,z);
  float hy=vW.y-base;vec3 sk=sky(gl_FragCoord.xy);
  k=mix(k,mix(k,sc,.5),.62*(1.-smoothstep(-2.,3.6,hy)));   // whole building warms or cools toward the foot
  k=mix(k,sa,(.20-.14*nt)*smoothstep(3.,7.,hy));                      // tips catch the upper sky
  k=mix(sk,k,smoothstep(-8.6,-1.2,hy));                      // and the legs dissolve
  k=mix(k,k*vec3(.86,.84,1.)+sb*.03,nt*.4);k=mix(k,mix(sk,vec3(.93,.95,.95),.25),fg*(.34+.3*(1.-smoothstep(-2.,8.,hy))));k=mix(k,sk,mu);
  gl_FragColor=vec4(k+gn(gl_FragCoord.xy),1.);`);
  };
  return m;
};
var depth = (pr) => {
  const m = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
  m.onBeforeCompile = (s) => {
    s.uniforms.pr = pr;
    s.vertexShader = s.vertexShader.replace("#include <common>", "#include <common>\n" + RISE).replace("#include <begin_vertex>", "#include <begin_vertex>\n" + RISEV);
  };
  return m;
};
var bin = [];
var off = new T.Matrix4();
var dly = 0;
var O = new T.Object3D();
var K = new T.Color();
var put = (g, c, x, y, z, r, s) => {
  g = g.index ? g.toNonIndexed() : g;
  O.position.set(x, y, z);
  O.rotation.set(...r || [0, 0, 0]);
  O.scale.set(...s || [1, 1, 1]);
  O.updateMatrix();
  g.applyMatrix4(O.matrix);
  g.applyMatrix4(off);
  g.deleteAttribute("uv");
  K.set(c);
  const n = g.attributes.position.count, a = new Float32Array(n * 3), d = new Float32Array(n).fill(dly);
  for (let i = 0; i < n; i++) {
    a[i * 3] = K.r;
    a[i * 3 + 1] = K.g;
    a[i * 3 + 2] = K.b;
  }
  g.setAttribute("col", new T.BufferAttribute(a, 3));
  g.setAttribute("dl", new T.BufferAttribute(d, 1));
  bin.push(g);
};
var box = (x, y, z, w2, h, d, c) => put(new T.BoxGeometry(w2, h, d), c, x, y + h / 2, z);
var cyl = (x, y, z, a, b, h, c, n = 36) => put(new T.CylinderGeometry(a, b, h, n), c, x, y + h / 2, z);
var sph = (x, y, z, r, c, s) => put(new T.SphereGeometry(r, 22, 14), c, x, y, z, null, s);
var dome = (x, y, z, r, c, s) => put(new T.SphereGeometry(r, 36, 16, 0, 6.2832, 0, Math.PI / 2), c, x, y, z, null, s);
var cone = (x, y, z, r, h, c, n = 36) => put(new T.ConeGeometry(r, h, n), c, x, y + h / 2, z, n == 4 ? [0, Math.PI / 4, 0] : null);
var ring = (x, y, z, r, t, c, rot) => put(new T.TorusGeometry(r, t, 10, 36), c, x, y, z, rot);
var arc = (g, w2, h, hx = 0, hy2 = 0) => {
  const r = w2 / 2;
  g.moveTo(hx - r, hy2);
  g.lineTo(hx + r, hy2);
  g.lineTo(hx + r, hy2 + h - r);
  g.absarc(hx, hy2 + h - r, r, 0, Math.PI, false);
  g.lineTo(hx - r, hy2);
  return g;
};
var wall = (x, y, z, w2, h, d, c, holes, turn2) => {
  const q = new T.Shape();
  q.moveTo(-w2 / 2, 0);
  q.lineTo(w2 / 2, 0);
  q.lineTo(w2 / 2, h);
  q.lineTo(-w2 / 2, h);
  q.lineTo(-w2 / 2, 0);
  for (const [a, b, e, f = 0] of holes) q.holes.push(arc(new T.Path(), b, e, a, f + 2e-3));
  const g = new T.ExtrudeGeometry(q, { depth: d, bevelEnabled: false, curveSegments: 18 });
  g.translate(0, 0, -d / 2);
  put(g, c, x, y, z, turn2 ? [0, Math.PI / 2, 0] : null);
};
var door = (x, y, z, w2, h, c, turn2) => put(new T.ExtrudeGeometry(arc(new T.Shape(), w2, h), { depth: 0.02, bevelEnabled: false, curveSegments: 16 }), c, x, y, z, turn2 ? [0, Math.PI / 2, 0] : null);
var slit = (x, y, z, c, turn2, n = 3) => {
  for (let i = 0; i < n; i++) door(turn2 ? x : x + (i - (n - 1) / 2) * 0.34, y, turn2 ? z + (i - (n - 1) / 2) * 0.34 : z, 0.17, 0.5, c, turn2);
};
var teeth = (x, y, z, w2, c) => {
  for (let i = 0; i < 5; i++) for (const e of [-1, 1]) {
    const t = (i / 4 - 0.5) * (w2 - 0.2);
    box(x + t, y, z + e * (w2 / 2 - 0.1), 0.2, 0.22, 0.2, c);
    if (i % 4) box(x + e * (w2 / 2 - 0.1), y, z + t, 0.2, 0.22, 0.2, c);
  }
};
var daisy = (x, z, h, c) => {
  cyl(x, 0, z, 0.02, 0.025, h, P.gr, 6);
  for (let i = 0; i < 7; i++) {
    const t = i * 0.898;
    put(new T.SphereGeometry(0.075, 8, 6), c, x + Math.cos(t) * 0.12, h, z + Math.sin(t) * 0.12, null, [1, 0.5, 1]);
  }
  put(new T.SphereGeometry(0.07, 8, 6), P.ye, x, h + 0.03, z);
};
var bed = (x, z, c, f, r) => {
  box(x, 0, z, 1.35, 0.3, 1.35, c);
  box(x, 0.3, z, 1.15, 0.03, 1.15, P.gr);
  for (let i = 0; i < 6; i++) daisy(x - 0.4 + i % 3 * 0.4 + r() * 0.12, z - 0.28 + (i > 2 ? 0.5 : 0) + r() * 0.12, 0.62 + r() * 0.65, f);
};
var pine = (x, z, s, c) => {
  cyl(x, 0, z, 0.05 * s, 0.07 * s, 0.4 * s, P.wi, 10);
  sph(x, 0.95 * s, z, 0.36 * s, c, [1, 1.75, 1]);
};
var mL = (pts, c, x = 0, y = 0, z = 0, s = null, r = null, n = 40) => put(new T.LatheGeometry(pts.map((p) => new T.Vector2(...p)), n), c, x, y, z, r, s);
var mC = (a, b, r, c, r2 = r) => {
  const A = new T.Vector3(...a), B = new T.Vector3(...b), d = B.clone().sub(A), g = new T.CylinderGeometry(r2, r, d.length(), 12);
  g.applyQuaternion(new T.Quaternion().setFromUnitVectors(new T.Vector3(0, 1, 0), d.normalize()));
  put(g, c, (A.x + B.x) / 2, (A.y + B.y) / 2, (A.z + B.z) / 2);
};
var mB = (x, y, z, w2, h, d, c, r = null) => put(new T.BoxGeometry(w2, h, d), c, x, y, z, r);
var IV = "#fff3df";
var TA = "#dca079";
var BR = "#8d533c";
var DP = "#43283f";
var PB = "#cfe3e6";
var INK = "#2b2350";
var mLeg = (c = INK, h = 0.4, dx = 0.065) => {
  for (const e of [-1, 1]) {
    mC([e * dx, 0.03, 0], [e * dx, h, 0], 0.024, c);
    sph(e * dx, 0.025, 0.035, 0.04, c, [0.8, 0.55, 1.6]);
  }
};
var mH = (y, skin, hair, k = 1) => {
  sph(0, y, 0.012, 0.112 * k, skin, [0.88, 1.12, 0.9]);
  if (hair) sph(0, y + 0.018 * k, -0.03, 0.122 * k, hair, [0.95, 1.1, 0.92]);
};
var mA = (c, y = 0.86, to = [0.2, 0.56, 0.06], to2 = null, hand2 = IV) => {
  for (const e of [1, -1]) {
    const q = e > 0 ? to : to2 || [-to[0], to[1], to[2]];
    mC([e * 0.075, y, 0], q, 0.026, c, 0.02);
    sph(...q, 0.03, hand2);
  }
};
var FR = [
  ["토리봉", "꽃밭의 첫 줄을 심는 사람", "walk", () => {
    mLeg();
    for (let i = 0; i < 7; i++) {
      const t = i * 0.8976;
      put(new T.SphereGeometry(0.13, 18, 12), i % 2 ? "#f26d5b" : "#e2503f", Math.sin(t) * 0.13, 0.52, Math.cos(t) * 0.13, [Math.cos(t) * 0.32, 0, -Math.sin(t) * 0.32], [0.85, 1.75, 0.6]);
    }
    mL([[0, 0.6], [0.1, 0.62], [0.075, 0.86], [0.05, 0.93], [0, 0.94]], IV);
    mA("#f26d5b", 0.87, [0.2, 0.62, 0.1]);
    mH(1.04, TA, DP);
    mL([[0, 0], [0.15, 0], [0.13, 0.1], [0.05, 0.24], [0.012, 0.3], [0.012, 0.42], [0, 0.42]], "#2f8f73", 0, 1.1, -0.02);
  }],
  ["퐁이", "물길이 갈 곳을 듣는 사람", "walk", () => {
    mL([[0, 0.02], [0.3, 0.02], [0.24, 0.2], [0.13, 0.56], [0.075, 0.88], [0, 0.95]], "#1d8f99");
    mL([[0.301, 0.02], [0.246, 0.19], [0.24, 0.2], [0, 0.2]], "#8fe0d6");
    mL([[0, 0.86], [0.15, 0.88], [0.17, 1.02], [0.12, 1.18], [0.05, 1.34], [0, 1.5]], "#27a7ac");
    sph(0, 1.03, 0.105, 0.095, PB, [0.85, 1.15, 0.55]);
    mA("#1d8f99", 0.8, [0.2, 0.58, 0.14], [-0.2, 0.58, 0.14], PB);
    sph(0, 0.6, 0.2, 0.085, "#c9fff6");
  }],
  ["별콩", "하늘의 자리를 재는 사람", "float", () => {
    mL([[0, 0.04], [0.2, 0.05], [0.17, 0.3], [0.1, 0.7], [0.07, 0.92], [0, 0.96]], "#3a3f9e");
    for (const [x, y] of [[-0.08, 0.3], [0.06, 0.45], [-0.02, 0.62], [0.1, 0.24]]) sph(x, y, 0.17 - y * 0.12, 0.014, "#ffe08a");
    mA("#3a3f9e", 0.88, [0.22, 0.98, 0.1], [-0.16, 0.6, 0.08]);
    mH(1.06, IV, "#24245e");
    put(new T.TorusGeometry(0.2, 0.018, 10, 40), "#f7c83c", 0, 1.27, -0.03);
    sph(0, 1.27, -0.03, 0.05, "#ffe9a0");
    mC([0.22, 0.98, 0.1], [0.22, 1.42, 0.1], 0.01, "#f7c83c");
    sph(0.22, 1.45, 0.1, 0.035, "#f7c83c");
  }],
  ["막둥이", "사람들을 불러 모으는 사람", "walk", () => {
    mLeg("#57204f");
    mL([[0, 0.36], [0.3, 0.36], [0.12, 0.66], [0.07, 0.9], [0, 0.95]], "#e2486a", 0, 0, 0, null, null, 8);
    for (let i = 0; i < 8; i += 2) {
      const t = i * 0.785;
      mC([Math.sin(t + 0.39) * 0.27, 0.37, Math.cos(t + 0.39) * 0.27], [Math.sin(t + 0.39) * 0.11, 0.68, Math.cos(t + 0.39) * 0.11], 0.022, "#ffd08a");
    }
    ring(0, 0.92, 0, 0.1, 0.035, "#ffd08a", [1.57, 0, 0]);
    mA("#e2486a", 0.87, [0.3, 1.02, 0.06], [-0.3, 1, 0.06]);
    mH(1.06, TA, "#57204f");
    mC([0, 1.15, -0.05], [0.16, 1.52, -0.16], 0.03, "#ffd08a", 6e-3);
    mC([0, 1.15, -0.05], [-0.12, 1.44, -0.2], 0.03, "#f58a3c", 6e-3);
  }],
  ["갯돌", "값을 정하고 셈하는 사람", "walk", () => {
    mLeg();
    mL([[0, 0.3], [0.23, 0.3], [0.2, 0.6], [0.1, 0.88], [0, 0.95]], "#2f6fb0");
    mB(0, 0.6, 0.16, 0.3, 0.05, 0.16, "#ffcf86");
    for (const [x, c] of [[-0.09, "#f26d5b"], [0, "#ffe08a"], [0.09, "#3aa884"]]) sph(x, 0.66, 0.17, 0.045, c);
    mA("#2f6fb0", 0.87, [0.15, 0.62, 0.16]);
    mH(1.05, BR, INK);
    for (let i = 0; i < 4; i++) mL([[0, 0], [0.17 - i * 0.04, 0], [0.15 - i * 0.04, 0.07], [0, 0.08]], i % 2 ? "#fff3df" : "#f58a6c", i * 0.012, 1.12 + i * 0.07, -0.02 - i * 8e-3);
  }],
  ["뿌리사슴", "숲의 나이를 세는 사람", "walk", () => {
    for (const [y, r, c] of [[0.04, 0.3, "#1f6b57"], [0.3, 0.24, "#2f8a68"], [0.55, 0.17, "#55a97a"]]) mL([[0, 0], [r, 0], [r * 0.45, 0.36], [0, 0.4]], c, 0, y, 0, null, null, 9);
    mH(1.03, TA, "#5b3440");
    for (let i = 0; i < 5; i++) {
      const t = (i - 2) * 0.42;
      put(new T.SphereGeometry(0.055, 12, 10), i % 2 ? "#7cc48a" : "#2f8a68", Math.sin(t) * 0.13, 1.2 + Math.cos(t) * 0.05, -0.02, [0, 0, -t], [0.6, 1.9, 0.35]);
    }
    mA("#1f6b57", 0.82, [0.21, 0.6, 0.08]);
    mC([0.21, 0.02, 0.08], [0.21, 1.3, 0.08], 0.014, "#6b3f36");
  }],
  ["솜구름", "바람의 길을 읽는 사람", "float", () => {
    mL([[0, 0.1], [0.17, 0.14], [0.12, 0.55], [0.065, 0.88], [0, 0.94]], IV);
    mH(1.04, PB, "#6f7fc0");
    ring(0, 0.9, 0, 0.085, 0.04, "#f7a24a", [1.57, 0, 0]);
    for (let i = 0; i < 6; i++) put(new T.SphereGeometry(0.07, 14, 10), i % 2 ? "#f7a24a" : "#f58a3c", -0.05 - i * 0.03, 0.9 + Math.sin(i * 1.1) * 0.05, -0.12 - i * 0.1, [0, 0.2, 0], [0.45, 0.75, 1.15]);
    mL([[0, 0], [0.2, 0], [0.12, 0.05], [0.02, 0.12], [0, 0.13]], "#6f7fc0", 0, 1.12, -0.01);
    mA(IV, 0.86, [0.24, 0.8, 0.04], [-0.24, 0.8, 0.04], PB);
  }],
  ["딸랑이", "쉴 자리를 펴 주는 사람", "walk", () => {
    mL([[0, 0.02], [0.27, 0.02], [0.28, 0.12], [0.2, 0.5], [0.1, 0.84], [0, 0.92]], "#8a78c4");
    mL([[0, 0.84], [0.19, 0.82], [0.2, 0.95], [0.16, 1.14], [0.08, 1.28], [0, 1.33]], "#a493dc");
    sph(0, 1.02, 0.13, 0.095, IV, [0.9, 1.1, 0.5]);
    mC([0, 1.3, -0.03], [-0.02, 1.42, -0.2], 0.05, "#a493dc", 0.02);
    sph(-0.02, 1.36, -0.26, 0.045, "#ffe08a");
    mA("#8a78c4", 0.8, [0.13, 0.52, 0.2]);
    mB(0, 0.5, 0.22, 0.26, 0.12, 0.12, "#fff3df");
  }],
  ["이끼북", "흙을 되살리는 사람", "walk", () => {
    mL([[0, 0.04], [0.26, 0.04], [0.24, 0.4], [0.13, 0.82], [0, 0.9]], "#4a6f4e", 0, 0, 0, null, null, 7);
    dome(0, 0.42, -0.16, 0.23, "#79b06a", [1, 1.35, 0.7]);
    for (const [x, y, z] of [[-0.08, 0.75, -0.2], [0.09, 0.7, -0.24]]) {
      mC([x, y - 0.05, z], [x, y + 0.12, z], 0.012, "#2f5a45");
      sph(x, y + 0.15, z, 0.045, "#a9d98a", [1.4, 0.6, 0.8]);
    }
    mH(1, BR, "#2f3b34");
    mL([[0, 0], [0.21, 0], [0.19, 0.03], [0.08, 0.09], [0, 0.1]], "#c9a45e", 0, 1.06, -0.01);
    mA("#4a6f4e", 0.8, [0.2, 0.52, 0.1]);
  }],
  ["몽글이", "새 씨앗을 만드는 사람", "walk", () => {
    mLeg("#1d6b74");
    mL([[0, 0.3], [0.12, 0.3], [0.22, 0.44], [0.22, 0.58], [0.1, 0.82], [0, 0.9]], "#69c9bd");
    mA("#69c9bd", 0.82, [0.14, 0.68, 0.16]);
    sph(0, 0.7, 0.2, 0.07, "#ffd6a0", [0.8, 1.2, 0.8]);
    mH(1.02, IV, null);
    dome(0, 1.04, 0, 0.17, "#c9f3ec", [1, 1.15, 1]);
    ring(0, 1.05, 0, 0.17, 0.012, "#1d6b74", [1.57, 0, 0]);
    mC([0, 1.22, 0], [0, 1.34, 0], 0.01, "#1d6b74");
    sph(0, 1.36, 0, 0.03, "#f26d5b");
  }],
  ["붕붕콩", "벌과 이야기하는 사람", "walk", () => {
    mLeg("#4a2c1f");
    for (let i = 0; i < 5; i++) mL([[0, 0], [0.21 - i * 0.028, 0], [0.2 - i * 0.03, 0.1], [0, 0.1]], i % 2 ? "#4a2c3a" : "#f5b52e", 0, 0.34 + i * 0.105, 0);
    mH(1.02, IV, "#4a2c3a");
    mL([[0, 0], [0.27, 0], [0.26, 0.015], [0.1, 0.05], [0.09, 0.12], [0, 0.13]], "#ffe9b0", 0, 1.1, 0);
    for (const e of [-1, 1]) put(new T.SphereGeometry(0.12, 16, 12), "#fffaf0", e * 0.17, 0.72, -0.14, [0.3, e * 0.5, e * 0.5], [0.55, 1.5, 0.12]);
    mA("#f5b52e", 0.82, [0.2, 0.58, 0.1]);
  }],
  ["두더기", "땅과 계단을 놓는 사람", "walk", () => {
    mLeg("#5a2f2c", 0.34, 0.08);
    put(new T.CylinderGeometry(0.13, 0.33, 0.5, 4), "#d8873c", 0, 0.6, 0, [0, 0.785, 0]);
    put(new T.CylinderGeometry(0.262, 0.292, 0.07, 4), "#8f3f3a", 0, 0.47, 0, [0, 0.785, 0]);
    mA("#b86a34", 0.82, [0.27, 0.52, 0.06], null, BR);
    mH(0.98, BR, "#3a2233");
    mL([[0, 0], [0.24, 0], [0.22, 0.035], [0.11, 0.07], [0.09, 0.13], [0, 0.14]], "#f7c83c", 0, 1.05, 0);
    mC([0.27, 0.06, 0.06], [0.27, 0.82, 0.06], 0.016, "#5a2f2c");
    mC([0.27, 0.82, -0.1], [0.27, 0.86, 0.22], 0.022, "#c9d3d8", 0.012);
  }],
  ["흙뭉이", "흙의 무게를 아는 사람", "walk", () => {
    mLeg("#5a2f2c", 0.3, 0.08);
    mL([[0, 0.26], [0.24, 0.26], [0.27, 0.42], [0.2, 0.66], [0.1, 0.84], [0, 0.88]], "#b3684a");
    mL([[0, 0], [0.29, 0], [0.22, 0.1], [0, 0.1]], "#e0a066", 0, 0.5, 0, null, null, 5);
    mA("#b3684a", 0.8, [0.19, 0.86, -0.04], [-0.19, 0.86, -0.04], TA);
    mH(0.97, TA, "#4a2630");
    mL([[0, 0], [0.1, 0], [0.19, 0.09], [0.2, 0.2], [0.17, 0.2], [0, 0.18]], "#8a4a38", 0, 1.08, 0);
    sph(0, 1.28, 0, 0.15, "#6b3a2e", [1, 0.45, 1]);
  }],
  ["가마동", "불의 온도를 지키는 사람", "walk", () => {
    mL([[0, 0.03], [0.26, 0.03], [0.23, 0.34], [0.14, 0.7], [0.09, 0.86], [0, 0.92]], "#a83246");
    mL([[0, 0.03], [0.17, 0.03], [0.12, 0.44], [0, 0.46]], "#f58a3c", 0, 0.01, 0.105, [1, 1, 0.75]);
    mA("#a83246", 0.82, [0.2, 0.6, 0.12]);
    mH(1.02, DP, null);
    for (const [x, z, h, c] of [[0, -0.03, 0.42, "#f26d3c"], [-0.07, -0.05, 0.28, "#f7a24a"], [0.075, -0.04, 0.3, "#ffcf5a"]]) mL([[0, 0], [0.075, 0.03], [0.08, 0.09], [0.03, h * 0.7], [0, h]], c, x, 1.06, z);
  }],
  ["대장쿵", "쇠의 모양을 바꾸는 사람", "walk", () => {
    mLeg("#2b2350", 0.34, 0.09);
    mL([[0, 0.3], [0.2, 0.3], [0.19, 0.5], [0.24, 0.78], [0.12, 0.9], [0, 0.93]], "#4d5a86");
    mB(0, 0.52, 0.17, 0.24, 0.42, 0.04, "#c9573f");
    mA("#4d5a86", 0.84, [0.31, 0.62, 0.1], [-0.29, 0.54, 0.06], BR);
    mH(1.03, BR, null, 1.05);
    mL([[0, 0], [0.135, 0], [0.125, 0.09], [0.07, 0.15], [0, 0.16]], "#c9573f", 0, 1.06, -0.01);
    mC([0.31, 0.4, 0.1], [0.31, 0.98, 0.1], 0.018, "#6b3f36");
    mB(0.31, 1, 0.1, 0.13, 0.12, 0.26, "#c9d3d8");
  }],
  ["갉작이", "나무의 결을 읽는 사람", "walk", () => {
    mLeg("#4a2c1f");
    mL([[0, 0.32], [0.2, 0.32], [0.13, 0.62], [0.08, 0.88], [0, 0.93]], "#c98a4a");
    for (let i = 0; i < 3; i++) mL([[0.205 - i * 0.032, 0], [0.192 - i * 0.032, 0.03], [0, 0.03]], "#7a4526", 0, 0.36 + i * 0.13, 0);
    mA("#c98a4a", 0.86, [0.18, 0.7, 0.1], [-0.18, 0.56, 0.1], IV);
    mH(1.03, IV, "#7a4526");
    mB(0, 1.17, -0.02, 0.21, 0.06, 0.25, "#2f8a68", [0, 0, 0]);
    for (let i = 0; i < 3; i++) mB(0.02, 0.78 + i * 0.045, 0.02, 0.86, 0.035, 0.09, i % 2 ? "#e6b87a" : "#c98a4a", [0, 1.25, 0.06]);
  }],
  ["찌릿콩", "불빛의 길을 잇는 사람", "walk", () => {
    mLeg("#1c2a5e");
    put(new T.OctahedronGeometry(0.3), "#23a6b8", 0, 0.62, 0, [0, 0.5, 0], [0.7, 1.12, 0.7]);
    put(new T.OctahedronGeometry(0.1), "#ffe066", 0, 0.64, 0.17, [0, 0, 0], [0.6, 1.3, 0.5]);
    mA("#23a6b8", 0.8, [0.24, 0.86, 0.05], [-0.22, 0.52, 0.05], PB);
    mH(1.04, PB, "#1c2a5e");
    mC([0, 1.14, -0.03], [0, 1.5, -0.03], 0.012, "#1c2a5e");
    for (const [y, r] of [[1.28, 0.07], [1.36, 0.05], [1.44, 0.03]]) ring(0, y, -0.03, r, 0.011, "#ffe066", [1.57, 0, 0]);
    sph(0.24, 0.9, 0.05, 0.045, "#ffe066");
  }],
  ["딸깍이", "기계를 깨우는 사람", "walk", () => {
    for (const e of [-1, 1]) mC([e * 0.08, 0.02, 0], [e * 0.08, 0.36, 0], 0.035, "#33406e");
    mB(0, 0.58, 0, 0.32, 0.44, 0.22, "#e8ecec");
    mB(0, 0.6, 0.115, 0.2, 0.22, 0.02, "#33406e");
    for (const [x, y, c] of [[-0.05, 0.65, "#ffe066"], [0.05, 0.65, "#f26d5b"], [-0.05, 0.55, "#23a6b8"], [0.05, 0.55, "#fff3df"]]) sph(x, y, 0.13, 0.022, c);
    mA("#33406e", 0.76, [0.26, 0.5, 0.08], null, "#ffe066");
    mC([0, 0.8, 0], [0, 0.92, 0], 0.04, "#33406e");
    put(new T.CylinderGeometry(0.15, 0.15, 0.16, 28), "#23a6b8", 0, 1.03, 0, [1.57, 0, 0]);
    put(new T.CylinderGeometry(0.09, 0.09, 0.02, 28), "#fff3df", 0, 1.03, 0.085, [1.57, 0, 0]);
    mC([0, 1.18, 0], [0.08, 1.34, 0], 0.01, "#33406e");
  }],
  ["다리몽", "건너편을 이어 주는 사람", "walk", () => {
    mLeg("#5b2a5e", 0.5, 0.11);
    put(new T.TorusGeometry(0.2, 0.075, 12, 30, Math.PI), "#d3699a", 0, 0.44, 0, null, [1, 1.5, 1]);
    mL([[0, 0.66], [0.14, 0.68], [0.08, 0.9], [0, 0.94]], "#d3699a");
    mA("#d3699a", 0.86, [0.34, 0.86, 0.02], [-0.34, 0.86, 0.02]);
    mC([-0.5, 0.8, 0.02], [0.5, 0.8, 0.02], 0.018, "#ffcf86");
    for (const e of [-1, 1]) mC([e * 0.5, 0.8, 0.02], [e * 0.5, 0.62, 0.02], 0.01, "#ffcf86");
    mH(1.05, IV, "#5b2a5e");
    put(new T.TorusGeometry(0.13, 0.03, 10, 30, Math.PI), "#ffcf86", 0, 1.1, -0.02);
  }],
  ["뚝딱콩", "집의 첫 기둥을 세우는 사람", "walk", () => {
    mLeg();
    mB(0, 0.56, 0, 0.3, 0.44, 0.24, "#f0a3a8");
    mB(0, 0.56, 0.125, 0.2, 0.32, 0.02, "#fff3df");
    put(new T.CylinderGeometry(0.08, 0.2, 0.14, 4), "#f0a3a8", 0, 0.84, 0, [0, 0.785, 0]);
    mA("#f0a3a8", 0.8, [0.23, 0.56, 0.1], [-0.23, 0.72, 0.12], TA);
    mH(1.02, TA, null);
    put(new T.ConeGeometry(0.25, 0.28, 4), "#8f3f6a", 0, 1.26, -0.01, [0, 0.785, 0]);
    mB(0.09, 1.31, -0.05, 0.05, 0.16, 0.05, "#fff3df");
    mB(-0.23, 0.76, 0.12, 0.03, 0.3, 0.03, "#ffcf86");
  }],
  ["책갈피", "오래된 이야기를 지키는 사람", "walk", () => {
    mL([[0, 0.03], [0.21, 0.03], [0.18, 0.4], [0.09, 0.84], [0, 0.93]], "#2a2f7a");
    for (const e of [-1, 1]) {
      put(new T.BoxGeometry(0.27, 0.62, 0.02), e > 0 ? "#f3e4c4" : "#fff3df", e * 0.13, 0.55, 0.14, [0, e * -0.42, 0]);
      for (let i = 0; i < 4; i++) put(new T.BoxGeometry(0.15, 0.012, 0.01), "#8f8fc4", e * 0.14, 0.7 - i * 0.09, 0.165, [0, e * -0.42, 0]);
    }
    mH(1.04, BR, "#1c1c4e");
    mB(0, 1.18, -0.01, 0.3, 0.025, 0.3, "#2a2f7a", [0, 0.785, 0]);
    mC([0, 1.2, 0], [0.15, 1.12, 0.12], 7e-3, "#ffe08a");
    sph(0.15, 1.08, 0.12, 0.025, "#ffe08a");
  }],
  ["수레몽", "먼 길을 나르는 사람", "walk", () => {
    mLeg("#4a3560");
    mL([[0, 0.34], [0.17, 0.34], [0.13, 0.6], [0.075, 0.88], [0, 0.93]], "#f0f2ea");
    ring(0, 0.9, 0, 0.085, 0.035, "#e2486a", [1.57, 0, 0]);
    mA("#f0f2ea", 0.86, [0.13, 0.76, 0.1], null, BR);
    mB(0, 0.76, -0.21, 0.36, 0.4, 0.2, "#6f7fc0");
    mB(0, 1.02, -0.21, 0.28, 0.14, 0.18, "#f7a24a");
    mB(0.03, 1.14, -0.21, 0.18, 0.1, 0.15, "#3aa884");
    mH(1.04, BR, "#4a3560");
    mL([[0, 0], [0.13, 0], [0.12, 0.06], [0, 0.08]], "#e2486a", 0, 1.1, 0);
    mB(0, 1.11, 0.12, 0.18, 0.015, 0.1, "#e2486a");
  }],
  ["흥정게", "사람과 사람 사이를 잇는 상인", "walk", () => {
    mL([[0, 0.03], [0.3, 0.03], [0.22, 0.36], [0.11, 0.82], [0, 0.9]], "#1f5f8f");
    for (let i = 0; i < 5; i++) {
      const t = (i - 2) * 0.45;
      put(new T.SphereGeometry(0.16, 16, 10), i % 2 ? "#ffd9c2" : "#f58a6c", Math.sin(t) * 0.13, 0.92, -0.09 - Math.cos(t) * 0.02, [0, 0, -t], [0.42, 1.35, 0.16]);
    }
    mA("#1f5f8f", 0.8, [0.27, 0.74, 0.12], [-0.27, 0.74, 0.12], TA);
    mC([-0.3, 0.8, 0.12], [0.3, 0.8, 0.12], 0.01, "#f7c83c");
    for (const e of [-1, 1]) {
      mC([e * 0.28, 0.8, 0.12], [e * 0.28, 0.62, 0.12], 5e-3, "#f7c83c");
      mL([[0, 0], [0.075, 0.03], [0.07, 0.03], [0, 0.012]], "#f7c83c", e * 0.28, 0.58, 0.12);
    }
    mH(1.02, TA, "#17335e");
    mL([[0, 0], [0.13, 0], [0.15, 0.1], [0.05, 0.13], [0, 0.2]], "#f58a6c", 0, 1.09, -0.01);
  }],
  ["둥둥이", "축제의 박자를 여는 사람", "walk", () => {
    mLeg("#6b1f4a");
    mL([[0, 0.36], [0.24, 0.36], [0.12, 0.64], [0.07, 0.88], [0, 0.93]], "#f58a3c");
    put(new T.CylinderGeometry(0.17, 0.17, 0.2, 28), "#8f2f5e", 0, 0.58, 0.2, [1.35, 0, 0]);
    put(new T.CylinderGeometry(0.155, 0.155, 0.21, 28), "#fff3df", 0, 0.58, 0.2, [1.35, 0, 0]);
    mA("#f58a3c", 0.85, [0.2, 0.78, 0.26], [-0.2, 0.78, 0.26]);
    for (const e of [-1, 1]) mC([e * 0.2, 0.78, 0.26], [e * 0.08, 0.76, 0.38], 0.01, "#ffe08a");
    mH(1.03, IV, "#6b1f4a");
    for (let i = 0; i < 5; i++) {
      const t = (i - 2) * 0.5;
      mC([Math.sin(t) * 0.06, 1.14, -0.03], [Math.sin(t) * 0.24, 1.14 + Math.cos(t) * 0.28, -0.06], 0.022, ["#f58a3c", "#ffe08a", "#e2486a", "#ffe08a", "#f58a3c"][i], 8e-3);
    }
  }]
];
var bare = 0;
var above = 0;
var soil = (c) => {
  if (above) return;
  box(0, 0.04, 0, 1.36, 0.22, 1.36, c);
  box(0, 0.26, 0, 1.18, 0.03, 1.18, "#7a4638");
};
var grid = (n, f) => {
  for (let i = 0; i < n * n; i++) f((i % n - (n - 1) / 2) * (1.05 / n), (Math.floor(i / n) - (n - 1) / 2) * (1.05 / n), i);
};
var sprout = (x, z) => {
  if (bare) return;
  for (const e of [-1, 1]) sph(x + e * 0.05, 0.36, z, 0.06, "#7cc46a", [1.3, 0.5, 0.7]);
};
var IT = {
  berry: { g: 0, n: "딸기밭", c: 2, d: "미션을 할 때마다 자라요", b: (s) => {
    soil(P.pk);
    grid(3, (x, z, i) => {
      if (s < 1) return sprout(x, z);
      sph(x, 0.38, z, 0.1 + s * 0.028, P.gr, [1, 0.8, 1]);
      if (s > 2) for (let k = 0; k < 3; k++) sph(x + Math.cos(k * 2.1 + i) * 0.12, 0.38 + k % 2 * 0.08, z + 0.05 + Math.sin(k * 2.1 + i) * 0.1, 0.06, "#ee3f4d", [1, 1.2, 1]);
    });
  } },
  sun: { g: 0, n: "해바라기밭", c: 2, d: "키가 쑥쑥 자라요", b: (s) => {
    soil(P.te);
    grid(2, (x, z, i) => {
      if (s < 1) return sprout(x, z);
      const h = 0.25 + s * 0.28 + i % 2 * 0.12;
      cyl(x, 0.28, z, 0.028, 0.035, h, P.gr, 8);
      for (const e of [-1, 1]) sph(x + e * 0.11, 0.28 + h * 0.5, z, 0.1, "#58b45e", [1.3, 0.35, 0.7]);
      if (s < 3) sph(x, 0.3 + h, z, 0.09, "#a9d56a");
      else {
        for (let k = 0; k < 9; k++) {
          const t = k * 0.698;
          sph(x + Math.cos(t) * 0.16, 0.32 + h + Math.sin(t) * 0.16, z + 0.02, 0.08, P.ye, [1, 1, 0.5]);
        }
        sph(x, 0.32 + h, z + 0.05, 0.12, "#7a4526", [1, 1, 0.6]);
      }
    });
  } },
  pump: { g: 0, n: "호박밭", c: 3, d: "커다란 호박이 열려요", b: (s) => {
    soil(P.or);
    grid(2, (x, z, i) => {
      if (s < 1) return sprout(x, z);
      sph(x - 0.12, 0.34, z - 0.1, 0.13, P.gr, [1.2, 0.5, 1]);
      const r = [0, 0.09, 0.15, 0.22][s] * (i % 3 ? 1 : 0.8);
      for (let k = 0; k < 5; k++) {
        const t = k * 1.257;
        sph(x + Math.cos(t) * r * 0.45, 0.28 + r * 0.8, z + Math.sin(t) * r * 0.45, r * 0.75, s > 2 ? P.or : "#a9c45a", [1, 1.05, 1]);
      }
      cyl(x, 0.28 + r * 1.5, z, 0.025, 0.035, 0.1, P.gr, 8);
    });
  } },
  mush: { g: 0, n: "버섯밭", c: 3, d: "그늘에서 통통하게 자라요", b: (s) => {
    soil(P.bl);
    grid(3, (x, z, i) => {
      if (s < 1) return bare || sph(x, 0.3, z, 0.05, P.cr);
      const h = (0.08 + s * 0.07) * (1 + i % 3 * 0.28), r = 0.05 + s * 0.045;
      cyl(x, 0.28, z, 0.04, 0.055, h, P.cr, 12);
      dome(x, 0.28 + h, z, r, [P.co, P.pk, P.te][i % 3], [1, 0.85, 1]);
      if (s > 2) sph(x + 0.05, 0.28 + h + r * 0.7, z + 0.06, 0.028, P.wh);
    });
  } },
  water: { g: 1, n: "물뿌리개 탑", c: 4, d: "이 공간 농작물이 두 배로 빨리 자라요", y: 1.42, b: () => {
    for (const a of [-1, 1]) for (const b of [-1, 1]) cyl(a * 0.32, 0, b * 0.32, 0.045, 0.055, 0.75, P.wi, 10);
    cyl(0, 0.7, 0, 0.46, 0.46, 0.55, P.te, 30);
    cyl(0, 0.8, 0, 0.475, 0.475, 0.07, P.ye, 30);
    cone(0, 1.25, 0, 0.5, 0.18, P.co, 30);
  }, s: () => {
    put(new T.CylinderGeometry(0.03, 0.03, 1.15, 8), P.nv, 0, 0.06, 0, [0, 0, 1.57]);
    for (const e of [-1, 1]) {
      sph(e * 0.58, 0.02, 0, 0.08, P.ye);
      sph(e * 0.62, -0.16, 0, 0.055, "#bff3ff");
      sph(e * 0.66, -0.34, 0, 0.04, "#bff3ff");
    }
  }, v: 2.2 },
  robot: { g: 1, n: "수확 로봇", c: 5, d: "다 자란 농작물을 알아서 거둬요", y: 0, b: () => {
    cyl(0, 0.02, 0, 0.6, 0.6, 0.05, P.cr, 36);
  }, s: () => {
    box(0.3, 0.16, 0, 0.34, 0.36, 0.42, P.or);
    for (const z of [-0.24, 0.24]) put(new T.CylinderGeometry(0.12, 0.12, 0.09, 18), P.nv, 0.3, 0.14, z, [1.57, 0, 0]);
    box(0.3, 0.54, 0, 0.28, 0.22, 0.32, P.wh);
    sph(0.3, 0.66, 0.17, 0.045, P.nv);
    sph(0.2, 0.66, 0.17, 0.0451, P.nv);
    cyl(0.3, 0.76, 0, 0.015, 0.015, 0.18, P.nv, 6);
    sph(0.3, 0.97, 0, 0.05, P.co);
    put(new T.CylinderGeometry(0.03, 0.03, 0.4, 8), P.nv, 0.02, 0.4, 0.12, [0, 0, 1.2]);
    box(-0.3, 0.1, 0, 0.34, 0.24, 0.34, P.ye);
    for (let i = 0; i < 4; i++) sph(-0.38 + i % 2 * 0.15, 0.36, -0.07 + (i > 1 ? 0.14 : 0), 0.09, "#ee3f4d");
  }, v: -0.7 },
  snack: { g: 1, n: "간식 공장", c: 5, d: "미션마다 간식을 하나 만들어요", y: 0.62, z: 0.46, x: 0.18, ax: "z", b: () => {
    box(0, 0.02, 0, 1.1, 0.95, 0.86, P.pk);
    box(0, 0.97, 0, 1.2, 0.1, 0.96, P.cr);
    cyl(-0.32, 1.05, -0.15, 0.12, 0.15, 0.5, P.co, 20);
    sph(-0.32, 1.68, -0.15, 0.13, P.wh);
    sph(-0.2, 1.86, -0.15, 0.1, P.wh);
    cyl(0.28, 1.05, -0.05, 0.28, 0.12, 0.28, P.te, 24);
    door(-0.3, 0.1, 0.44, 0.34, 0.55, P.wi);
    box(0.2, 0.02, 0.6, 0.7, 0.14, 0.3, P.nv);
    for (let i = 0; i < 3; i++) sph(0 + i * 0.2, 0.23, 0.6, 0.075, P.or);
  }, s: () => {
    put(new T.CylinderGeometry(0.17, 0.17, 0.07, 20), P.ye, 0, 0, 0, [1.57, 0, 0]);
    for (let i = 0; i < 8; i++) {
      const t = i * 0.785;
      put(new T.BoxGeometry(0.08, 0.08, 0.07), P.ye, Math.cos(t) * 0.2, Math.sin(t) * 0.2, 0, [0, 0, t]);
    }
  }, v: 1.6 },
  house: { g: 2, n: "작은 집", c: 5, d: "이 공간에 친구가 하나 더 찾아와요", b: () => {
    box(0, 0, 0, 1.1, 0.12, 1.1, P.te);
    box(0, 0.12, 0, 0.92, 0.75, 0.88, P.cr);
    put(new T.ConeGeometry(0.86, 0.68, 4), P.co, 0, 1.21, 0, [0, 0.785, 0]);
    box(0.28, 1.05, -0.15, 0.15, 0.5, 0.15, P.wi);
    door(-0.12, 0.12, 0.45, 0.3, 0.52, P.bl);
    door(0.47, 0.35, 0, 0.26, 0.34, P.ye, 1);
    sph(0.32, 0.2, 0.5, 0.12, P.gr);
    sph(-0.4, 0.2, 0.5, 0.1, P.gr);
  } },
  fount: { g: 2, n: "분수", c: 3, d: "친구들이 물가에 모여 놀아요", y: 0.92, b: () => {
    cyl(0, 0.02, 0, 0.66, 0.7, 0.2, P.wh, 40);
    cyl(0, 0.19, 0, 0.58, 0.58, 0.05, P.wa, 40);
    cyl(0, 0.2, 0, 0.09, 0.13, 0.5, P.cr, 20);
    cyl(0, 0.66, 0, 0.34, 0.14, 0.12, P.pk, 30);
    cyl(0, 0.76, 0, 0.3, 0.3, 0.03, P.wa, 30);
  }, s: () => {
    for (let i = 0; i < 8; i++) {
      const t = i * 0.785;
      for (let j = 0; j < 4; j++) sph(Math.cos(t) * (0.06 + j * 0.1), 0.12 - j * j * 0.045 + j * 0.05, Math.sin(t) * (0.06 + j * 0.1), 0.055 - j * 7e-3, "#dffaff");
    }
  }, v: 1.1 },
  wheel: { g: 2, n: "관람차", c: 8, d: "마을 어디서나 보이는 큰 놀이기구예요", y: 1.28, ax: "z", b: () => {
    box(0, 0, 0, 1.3, 0.12, 0.8, P.ye);
    for (const z of [-0.24, 0.24]) for (const e of [-1, 1]) put(new T.CylinderGeometry(0.035, 0.045, 1.3, 8), P.bl, e * 0.25, 0.7, z, [0, 0, e * 0.38]);
    put(new T.CylinderGeometry(0.05, 0.05, 0.6, 10), P.nv, 0, 1.28, 0, [1.57, 0, 0]);
  }, s: () => {
    for (const z of [-0.13, 0.13]) ring(0, 0, z, 0.88, 0.032, P.co);
    for (let i = 0; i < 8; i++) {
      const t = i * 0.785;
      put(new T.CylinderGeometry(0.014, 0.014, 0.88, 6), P.wh, Math.cos(t) * 0.44, Math.sin(t) * 0.44, 0, [0, 0, t + 1.57]);
      sph(Math.cos(t) * 0.9, Math.sin(t) * 0.9, 0, 0.15, [P.ye, P.te, P.pk, P.or][i % 4]);
    }
  }, v: 0.45 }
};
var leaf = (x, y, z, r, c) => sph(x, y, z, r, c, [1, 0.9, 1]);
var post = (x, z, h, c, r = 0.045, y = 0) => cyl(x, y, z, r, r, h, c, 10);
var ball4 = (f) => {
  for (const a of [-1, 1]) for (const b of [-1, 1]) f(a, b);
};
Object.assign(IT, {
  gazebo: { n: "정자", t: 1.3, b: () => {
    cyl(0, 0, 0, 0.78, 0.82, 0.14, P.cr, 8);
    for (let i = 0; i < 8; i++) if (i != 1) post(Math.cos(i * 0.785 + 0.39) * 0.62, Math.sin(i * 0.785 + 0.39) * 0.62, 0.95, P.wh, 0.045, 0.14);
    cone(0, 1.08, 0, 0.86, 0.55, P.co, 8);
    sph(0, 1.66, 0, 0.07, P.ye);
  } },
  books: { n: "책방", t: 1.2, b: () => {
    box(0, 0, 0, 1.2, 0.95, 1, P.bl);
    box(0, 0.95, 0, 1.32, 0.1, 1.12, P.cr);
    for (let i = 0; i < 5; i++) box(-0.42 + i * 0.2, 1.05, 0, 0.15, 0.34 + i % 3 * 0.1, 0.5, [P.co, P.ye, P.te, P.pk, P.or][i]);
    door(-0.28, 0.02, 0.51, 0.34, 0.62, P.wi);
    for (let i = 0; i < 4; i++) box(0.1 + i * 0.11, 0.32, 0.51, 0.08, 0.26, 0.04, [P.ye, P.pk, P.wh, P.or][i]);
    door(0.61, 0.2, 0, 0.4, 0.5, P.ye, 1);
  } },
  glass: { n: "온실", t: 1, b: () => {
    box(0, 0, 0, 1.4, 0.2, 1.2, P.te);
    box(0, 0.2, 0, 1.24, 0.05, 1.04, P.gr);
    for (let i = 0; i < 6; i++) leaf(-0.42 + i % 3 * 0.42, 0.42, i > 2 ? 0.25 : -0.25, 0.15, [P.gr, P.pk, P.ye][i % 3]);
    for (const e of [-0.6, 0, 0.6]) put(new T.TorusGeometry(0.56, 0.03, 6, 24, Math.PI), P.wh, e, 0.24, 0, [0, Math.PI / 2, 0], [1, 1.15, 1]);
    for (const a of [0, 0.785, 1.57, 2.356, 3.1416]) put(new T.CylinderGeometry(0.022, 0.022, 1.22, 6), P.wh, 0, 0.24 + Math.sin(a) * 0.64, Math.cos(a) * 0.56, [0, 0, 1.57]);
  } },
  well: { n: "우물", t: 0.9, b: () => {
    cyl(0, 0, 0, 0.44, 0.48, 0.4, P.cr, 20);
    cyl(0, 0.38, 0, 0.34, 0.34, 0.04, P.wa, 20);
    for (const e of [-1, 1]) post(e * 0.38, 0, 1, P.wi, 0.045);
    put(new T.ConeGeometry(0.66, 0.42, 4), P.co, 0, 1.18, 0, [0, 0.785, 0]);
    put(new T.CylinderGeometry(0.035, 0.035, 0.76, 8), P.wi, 0, 0.82, 0, [0, 0, 1.57]);
    cyl(0, 0.5, 0, 0.09, 0.07, 0.14, P.ye, 12);
  } },
  stall: { n: "과일 가게", t: 1, b: () => {
    box(0, 0, 0.1, 1.25, 0.45, 0.6, P.or);
    ball4((a, b) => post(a * 0.6, b * 0.42, 1.1, P.wh, 0.035));
    for (let i = 0; i < 6; i++) put(new T.BoxGeometry(0.225, 0.05, 1.1), i % 2 ? P.wh : P.co, -0.56 + i * 0.225, 1.16, 0.02, [0.22, 0, 0]);
    for (let i = 0; i < 8; i++) sph(-0.48 + i % 4 * 0.32, 0.5, i > 3 ? 0.24 : 0, 0.1, [P.co, P.ye, P.gr, P.pk][(i + (i > 3)) % 4]);
  } },
  bake: { n: "빵집", t: 1.2, b: () => {
    box(0, 0, 0, 1.15, 0.8, 1, P.ye);
    dome(0, 0.8, 0, 0.58, P.or, [1, 0.75, 0.88]);
    cyl(0.32, 1.02, -0.2, 0.09, 0.11, 0.52, P.wi, 14);
    door(-0.2, 0.02, 0.51, 0.36, 0.55, P.wi);
    door(0.28, 0.25, 0.51, 0.26, 0.32, P.cr);
    sph(0, 1.34, 0.28, 0.16, "#d98b45", [1.5, 0.7, 0.8]);
    door(0.58, 0.2, 0.1, 0.4, 0.45, P.cr, 1);
  } },
  stage: { n: "작은 극장", t: 1.3, b: () => {
    box(0, 0, 0, 1.5, 0.26, 1.3, P.wi);
    box(0, 0.26, -0.5, 1.4, 1.15, 0.12, P.bl);
    for (const e of [-1, 1]) for (let i = 0; i < 3; i++) cyl(e * (0.66 - i * 0.12), 0.26, -0.38 + i * 0.02, 0.07, 0.09, 1.1, P.co, 10);
    box(0, 1.32, -0.42, 1.56, 0.16, 0.3, P.ye);
    for (let i = 0; i < 5; i++) dome(-0.56 + i * 0.28, 1.24, -0.26, 0.13, P.co, [1, -1, 0.5]);
    sph(0, 0.9, -0.42, 0.18, P.ye, [1, 1, 0.2]);
  } },
  hive: { n: "벌집", t: 0.8, b: () => {
    cyl(0, 0, 0, 0.09, 0.12, 0.4, P.wi, 10);
    for (let i = 0; i < 5; i++) cyl(0, 0.38 + i * 0.15, 0, [0.24, 0.36, 0.36, 0.27, 0.14][i], [0.18, 0.33, 0.38, 0.35, 0.25][i], 0.15, i % 2 ? P.or : P.ye, 22);
    sph(0, 0.62, 0.34, 0.08, P.wi);
    daisy(-0.5, 0.4, 0.45, P.pk);
    daisy(0.52, 0.3, 0.38, P.wh);
    daisy(0.4, -0.5, 0.5, P.co);
  } },
  slide: { n: "미끄럼틀", t: 1.1, b: () => {
    ball4((a, b) => post(-0.35 + a * 0.22, b * 0.25, 0.95, P.te, 0.04));
    box(-0.35, 0.93, 0, 0.6, 0.07, 0.62, P.ye);
    put(new T.BoxGeometry(1.15, 0.06, 0.44), P.co, 0.42, 0.5, 0, [0, 0, -0.88]);
    for (const e of [-1, 1]) put(new T.BoxGeometry(1.15, 0.14, 0.05), P.ye, 0.42, 0.54, e * 0.23, [0, 0, -0.88]);
    cone(-0.35, 1.3, 0, 0.5, 0.38, P.bl, 4);
    ball4((a, b) => post(-0.35 + a * 0.26, b * 0.26, 0.34, P.wh, 0.03, 1));
    for (let i = 0; i < 4; i++) box(-0.7, 0.16 + i * 0.2, 0, 0.05, 0.04, 0.4, P.wi);
  } },
  tent: { n: "천막", t: 0.9, b: () => {
    for (let i = 0; i < 10; i++) {
      const t = i * 0.628;
      put(new T.CylinderGeometry(0.04, 0.27, 1.05, 4), i % 2 ? P.wh : P.pk, Math.cos(t) * 0.36, 0.5, Math.sin(t) * 0.36, [Math.sin(t) * -0.42, -t, Math.cos(t) * 0.42]);
    }
    cone(0, 0.85, 0, 0.3, 0.45, P.co, 20);
    post(0, 0, 0.3, P.nv, 0.02, 1.25);
    box(0.12, 1.42, 0, 0.22, 0.13, 0.02, P.ye);
    door(0, 0.02, 0.66, 0.34, 0.5, P.wi);
  } },
  fire: { n: "모닥불", t: 0.3, b: () => {
    for (let i = 0; i < 9; i++) sph(Math.cos(i * 0.698) * 0.36, 0.07, Math.sin(i * 0.698) * 0.36, 0.1, P.cr);
    for (let i = 0; i < 4; i++) put(new T.CylinderGeometry(0.055, 0.055, 0.6, 8), P.wi, 0, 0.12, 0, [1.4, i * 0.785, 0]);
    cone(0, 0.14, 0, 0.19, 0.55, P.or, 8);
    cone(0.05, 0.14, 0.08, 0.12, 0.4, P.ye, 8);
    for (const [x, z] of [[-0.62, 0.3], [0.6, 0.35], [0.1, -0.68]]) cyl(x, 0, z, 0.13, 0.14, 0.2, "#a2664a", 12);
  } },
  statue: { n: "기념상", t: 1.2, b: () => {
    box(0, 0, 0, 0.9, 0.18, 0.9, P.cr);
    box(0, 0.18, 0, 0.62, 0.42, 0.62, P.wh);
    box(0, 0.6, 0, 0.72, 0.08, 0.72, P.cr);
    sph(0, 0.92, 0, 0.26, P.ye);
    sph(0, 1.26, 0.03, 0.2, P.ye);
    for (const e of [-1, 1]) {
      cone(e * 0.12, 1.38, 0.02, 0.07, 0.2, P.ye, 8);
      sph(e * 0.24, 1.02, 0.06, 0.08, P.ye);
    }
  } },
  grove: { n: "작은 숲", t: 1, b: () => {
    box(0, 0, 0, 1.5, 0.06, 1.5, "#6fb36a");
    for (const [x, z, q, c] of [[-0.42, -0.4, 1, P.gr], [0.35, -0.45, 0.8, P.te], [-0.1, 0.1, 0.9, P.or], [0.45, 0.3, 0.6, P.gr], [-0.5, 0.45, 0.55, P.pk]]) pine(x, z, q, c);
    cyl(0.1, 0.06, 0.55, 0.05, 0.05, 0.1, P.cr, 10);
    dome(0.1, 0.15, 0.55, 0.1, P.co);
  } },
  bed: { n: "꽃밭", t: 0.5, b: () => {
    bed(0, 0, P.te, [P.pk, P.wh, P.co, P.ye][Math.floor(Math.random() * 4)], Math.random);
  } },
  balloon: { n: "열기구", t: 2.3, y: 1.75, b: () => {
    box(0, 0, 0, 1.1, 0.1, 1.1, P.wi);
    box(0, 0.32, 0, 0.42, 0.32, 0.42, P.or);
    ball4((a, b) => post(a * 0.19, b * 0.19, 0.6, P.wi, 0.014, 0.6));
    for (const e of [-1, 1]) put(new T.CylinderGeometry(0.012, 0.012, 0.6, 5), P.nv, e * 0.36, 0.22, 0, [0, 0, e * 0.9]);
  }, s: () => {
    for (let i = 0; i < 10; i++) put(new T.SphereGeometry(0.62, 5, 16, i * 0.6283, 0.6284), i % 2 ? P.ye : P.co, 0, 0, 0, null, [1, 1.12, 1]);
    cyl(0, -0.78, 0, 0.24, 0.18, 0.16, P.bl, 14);
  }, v: 0.35 },
  merry: { n: "회전목마", t: 1.4, y: 0.16, b: () => {
    cyl(0, 0, 0, 0.8, 0.84, 0.14, P.ye, 30);
    cone(0, 1.12, 0, 0.88, 0.42, P.co, 12);
    cyl(0, 1.05, 0, 0.84, 0.84, 0.09, P.wh, 30);
    sph(0, 1.58, 0, 0.07, P.ye);
  }, s: () => {
    cyl(0, 0, 0, 0.1, 0.1, 0.92, P.pk, 14);
    for (let i = 0; i < 5; i++) {
      const t = i * 1.257, x = Math.cos(t) * 0.55, z = Math.sin(t) * 0.55;
      post(x, z, 0.9, P.ye, 0.016);
      sph(x, 0.36 + i % 2 * 0.16, z, 0.13, [P.wh, P.te, P.pk, P.bl, P.or][i], [0.75, 0.8, 1.3]);
      sph(x - Math.sin(t) * 0.13, 0.5 + i % 2 * 0.16, z + Math.cos(t) * 0.13, 0.075, [P.wh, P.te, P.pk, P.bl, P.or][i]);
    }
  }, v: 0.7 },
  dial: { n: "해시계", t: 0.5, b: () => {
    cyl(0, 0, 0, 0.66, 0.7, 0.12, P.cr, 30);
    cyl(0, 0.12, 0, 0.54, 0.54, 0.04, P.bl, 30);
    for (let i = 0; i < 12; i++) sph(Math.cos(i * 0.5236) * 0.44, 0.18, Math.sin(i * 0.5236) * 0.44, i % 3 ? 0.03 : 0.055, P.ye);
    put(new T.ConeGeometry(0.09, 0.6, 4), P.ye, 0, 0.4, 0, [0.35, 0.4, 0.35]);
  } },
  swing: { n: "그네", t: 1, b: () => {
    for (const e of [-1, 1]) for (const f of [-1, 1]) put(new T.CylinderGeometry(0.035, 0.045, 1.2, 8), P.te, e * 0.6, 0.56, f * 0.2, [-f * 0.35, 0, 0]);
    put(new T.CylinderGeometry(0.04, 0.04, 1.3, 8), P.ye, 0, 1.12, 0, [0, 0, 1.57]);
    for (const e of [-0.27, 0.27]) {
      for (const f of [-0.12, 0.12]) post(e + f, 0, 0.74, P.nv, 0.012, 0.38);
      box(e, 0.34, 0, 0.3, 0.05, 0.18, P.co);
    }
  } },
  mhouse: { n: "버섯집", t: 1.1, b: () => {
    cyl(0, 0, 0, 0.38, 0.48, 0.72, P.cr, 26);
    dome(0, 0.62, 0, 0.78, P.co, [1, 0.8, 1]);
    for (const [a, h, r] of [[0.5, 0.36, 0.13], [1.7, 0.44, 0.1], [2.4, 0.3, 0.12], [4, 0.4, 0.11], [5.4, 0.38, 0.12]]) sph(Math.cos(a) * 0.6 * (1 - h * 0.4), 0.66 + h, Math.sin(a) * 0.6 * (1 - h * 0.4), r, P.wh, [1, 0.7, 1]);
    door(0, 0.02, 0.46, 0.3, 0.46, P.wi);
    sph(0.52, 0.1, 0.4, 0.12, P.gr);
  } },
  thouse: { n: "나무집", t: 1.8, b: () => {
    cyl(0, 0, 0, 0.14, 0.24, 1.05, P.wi, 12);
    box(0, 0.95, 0, 1, 0.08, 0.9, P.or);
    box(0, 1.03, 0, 0.66, 0.5, 0.6, P.ye);
    put(new T.ConeGeometry(0.62, 0.42, 4), P.te, 0, 1.74, 0, [0, 0.785, 0]);
    door(-0.05, 1.05, 0.31, 0.2, 0.34, P.wi);
    for (const [x, y, z, r] of [[-0.55, 1.1, -0.35, 0.3], [0.5, 1, -0.42, 0.32], [-0.1, 1.55, -0.5, 0.32]]) leaf(x, y, z, r, P.gr);
    for (let i = 0; i < 5; i++) box(0.34, 0.12 + i * 0.17, 0.36, 0.24, 0.035, 0.04, P.cr);
  } },
  vane: { n: "큰 바람개비", t: 1.4, y: 1.3, z: 0.12, ax: "z", b: () => {
    cyl(0, 0, 0, 0.4, 0.46, 0.12, P.te, 20);
    post(0, 0, 1.32, P.wh, 0.05);
    daisy(-0.4, 0.35, 0.35, P.ye);
    daisy(0.42, 0.3, 0.3, P.pk);
  }, s: () => {
    for (let i = 0; i < 6; i++) {
      const t = i * 1.0472;
      put(new T.ConeGeometry(0.15, 0.56, 3), [P.co, P.ye, P.te][i % 3], Math.cos(t) * 0.3, Math.sin(t) * 0.3, 0, [0, 0, t + 1.57], [1, 1, 0.3]);
    }
    sph(0, 0, 0.05, 0.09, P.wh);
  }, v: 1.5 },
  lamp: { n: "등불", f: 1, t: 0.6, b: () => {
    cyl(-0.68, 0, -0.68, 0.09, 0.12, 0.08, P.nv, 12);
    cyl(-0.68, 0, -0.68, 0.03, 0.035, 1.05, P.nv, 8);
    sph(-0.68, 1.14, -0.68, 0.15, "#ffe9a0");
    cone(-0.68, 1.24, -0.68, 0.15, 0.13, P.nv, 10);
  } },
  bench: { n: "긴 의자", f: 1, t: 0.2, b: () => {
    box(-0.2, 0.2, -0.76, 1, 0.06, 0.28, P.or);
    box(-0.2, 0.34, -0.9, 1, 0.2, 0.05, P.or);
    for (const e of [-0.6, 0.2]) box(e, 0, -0.76, 0.07, 0.2, 0.26, P.nv);
  } },
  pots: { n: "화분", f: 1, t: 0.3, b: () => {
    for (const [x, z, c] of [[-0.72, -0.72, P.pk], [-0.38, -0.78, P.ye], [-0.78, -0.36, P.co]]) {
      cyl(x, 0, z, 0.12, 0.08, 0.18, P.wi, 12);
      leaf(x, 0.26, z, 0.13, P.gr);
      sph(x, 0.38, z, 0.07, c);
    }
  } },
  flag: { n: "깃발", f: 1, t: 0.7, b: () => {
    post(-0.78, -0.78, 1.5, P.wh, 0.025);
    for (const [y, c] of [[1.3, P.co], [1.02, P.ye]]) box(-0.56, y, -0.78, 0.4, 0.2, 0.025, c);
  } }
});
Object.assign(IT, {
  pit: { n: "흙 구덩이", t: 0.5, b: () => {
    box(0, 0, 0, 1.5, 0.08, 1.5, "#c99268");
    cyl(-0.15, 0.03, 0.1, 0.52, 0.52, 0.07, "#8a5638", 28);
    cyl(-0.15, 0.05, 0.1, 0.36, 0.36, 0.07, "#6b4029", 28);
    cone(0.42, 0.06, -0.42, 0.36, 0.5, "#b98058", 18);
    cone(0.1, 0.06, -0.55, 0.22, 0.28, "#a56e48", 16);
    cyl(0.45, 0.05, 0.35, 0.03, 0.03, 0.62, P.wi, 8);
    box(0.45, 0.02, 0.35, 0.2, 0.18, 0.04, P.nv);
    cyl(-0.52, 0.08, -0.42, 0.14, 0.11, 0.18, P.or, 14);
  } },
  kiln: { n: "벽돌 가마", t: 1.1, b: () => {
    box(0, 0, 0, 1.4, 0.1, 1.3, P.cr);
    dome(-0.12, 0.1, -0.05, 0.56, "#d8664a", [1, 1.25, 1]);
    for (const y of [0.28, 0.5]) ring(-0.12, y, -0.05, 0.57 - (y - 0.28) * 0.35, 0.02, P.cr, [1.57, 0, 0]);
    cyl(-0.12, 0.72, -0.05, 0.11, 0.16, 0.5, P.wi, 14);
    sph(-0.05, 1.38, -0.05, 0.12, P.wh);
    door(-0.12, 0.1, 0.5, 0.36, 0.42, P.wi);
    sph(-0.12, 0.2, 0.52, 0.1, P.or, [1.2, 0.8, 0.3]);
    for (let i = 0; i < 6; i++) box(0.5, 0.1 + Math.floor(i / 2) * 0.11, 0.1 + i % 2 * 0.24, 0.22, 0.1, 0.2, i % 3 ? "#d8664a" : "#c4553c");
  } },
  saw: { n: "제재소", t: 0.9, b: () => {
    box(0, 0, 0, 1.5, 0.08, 1.3, P.gr);
    ball4((a, b) => post(a * 0.55, b * 0.38 - 0.1, 0.85, P.wi, 0.045));
    put(new T.BoxGeometry(1.4, 0.07, 0.72), P.te, 0, 0.98, 0.2, [0.42, 0, 0]);
    put(new T.BoxGeometry(1.4, 0.07, 0.72), P.te, 0, 0.98, -0.42, [-0.42, 0, 0]);
    box(0, 0.08, -0.05, 1, 0.26, 0.4, "#c98a52");
    put(new T.CylinderGeometry(0.26, 0.26, 0.03, 26), P.wh, 0.1, 0.4, -0.05, [1.57, 0, 0]);
    for (let i = 0; i < 4; i++) box(-0.2, 0.08 + i * 0.07, 0.56, 0.9, 0.06, 0.18, i % 2 ? "#e0a868" : "#c98a52");
    for (const [x, y] of [[0.52, 0.17], [0.52, 0.36]]) put(new T.CylinderGeometry(0.1, 0.1, 0.5, 14), P.wi, x, y, 0.42, [1.57, 0, 0]);
  } },
  smith: { n: "부품 대장간", t: 1, b: () => {
    box(0, 0, 0, 1.4, 0.1, 1.3, "#8c93ad");
    box(-0.28, 0.1, -0.2, 0.74, 0.72, 0.7, "#6f7ca0");
    put(new T.ConeGeometry(0.62, 0.36, 4), P.nv, -0.28, 1, -0.2, [0, 0.785, 0]);
    cyl(-0.45, 0.95, -0.3, 0.09, 0.1, 0.42, P.wi, 12);
    door(-0.28, 0.1, 0.16, 0.32, 0.46, P.or);
    box(0.36, 0.1, 0.3, 0.2, 0.22, 0.24, P.wi);
    box(0.36, 0.32, 0.3, 0.44, 0.13, 0.26, P.nv);
    cone(0.62, 0.33, 0.3, 0.1, 0.12, P.nv, 8);
    for (let i = 0; i < 3; i++) box(0.4, 0.1 + i * 0.09, -0.4, 0.42, 0.08, 0.18, [P.ye, P.wh, P.ye][i]);
  } },
  compost: { n: "퇴비장", t: 0.4, b: () => {
    box(0, 0, 0, 1.4, 0.06, 1.3, "#7dbb6c");
    for (const e of [-1, 1]) {
      box(e * 0.55, 0.06, -0.05, 0.07, 0.42, 0.9, P.wi);
      box(0, 0.06, -0.05 + e * 0.45, 1.1, e > 0 ? 0.24 : 0.42, 0.07, P.wi);
    }
    sph(0, 0.12, -0.05, 0.42, "#7a4a34", [1.15, 0.75, 0.92]);
    for (const [x, y, z] of [[-0.15, 0.42, 0.05], [0.2, 0.38, -0.12], [0.05, 0.43, 0.15]]) sph(x, y, z, 0.08, "#7cc46a", [1.5, 0.4, 0.8]);
    cyl(0.52, 0.06, 0.55, 0.12, 0.09, 0.2, P.or, 12);
  } },
  volt: { n: "변전소", t: 1.3, b: () => {
    box(0, 0, 0, 1.4, 0.1, 1.2, P.cr);
    box(-0.25, 0.1, 0, 0.66, 0.6, 0.62, "#3fb7c9");
    box(-0.25, 0.7, 0, 0.74, 0.07, 0.7, P.nv);
    for (const z of [-0.18, 0.18]) {
      cyl(-0.25, 0.77, z, 0.09, 0.11, 0.26, P.wh, 14);
      sph(-0.25, 1.08, z, 0.08, P.ye);
    }
    post(0.42, 0, 1.4, P.nv, 0.035, 0.1);
    box(0.42, 1.3, 0, 0.08, 0.06, 0.7, P.nv);
    for (const z of [-0.28, 0.28]) sph(0.42, 1.42, z, 0.06, P.ye);
    box(-0.25, 0.24, 0.32, 0.24, 0.28, 0.02, P.ye);
    box(-0.25, 0.3, 0.335, 0.05, 0.16, 0.02, P.nv);
  } },
  cart: { n: "수레 정거장", t: 0.9, b: () => {
    box(0, 0, 0, 1.5, 0.08, 1.3, "#d9b98a");
    for (const z of [0.2, 0.5]) box(0, 0.08, z, 1.5, 0.04, 0.05, P.nv);
    for (let i = 0; i < 6; i++) box(-0.62 + i * 0.25, 0.075, 0.35, 0.1, 0.03, 0.46, P.wi);
    box(0.12, 0.26, 0.35, 0.62, 0.28, 0.4, P.co);
    for (const x of [-0.1, 0.34]) for (const z of [0.16, 0.54]) put(new T.CylinderGeometry(0.1, 0.1, 0.05, 16), P.nv, x, 0.2, z, [1.57, 0, 0]);
    for (let i = 0; i < 4; i++) sph(-0.06 + i * 0.12, 0.56, 0.32 + i % 2 * 0.1, 0.09, [P.or, P.ye, P.gr, P.pk][i]);
    for (const e of [-1, 1]) post(e * 0.55, -0.42, 0.86, P.te, 0.04);
    box(0, 0.88, -0.38, 1.4, 0.07, 0.6, P.ye);
    box(0, 0.08, -0.42, 0.8, 0.18, 0.2, P.or);
  } },
  yard: { n: "시장 마당", t: 0.9, b: () => {
    box(0, 0, 0, 1.5, 0.07, 1.4, P.cr);
    for (const [x, z, c] of [[-0.38, -0.3, P.co], [0.4, -0.34, P.bl], [-0.36, 0.4, P.ye]]) {
      for (const a of [-1, 1]) for (const b of [-1, 1]) post(x + a * 0.24, z + b * 0.2, 0.6, P.wh, 0.022, 0.07);
      put(new T.ConeGeometry(0.42, 0.26, 4), c, x, 0.79, z, [0, 0.785, 0]);
      box(x, 0.07, z, 0.46, 0.22, 0.36, P.wi);
      for (let i = 0; i < 3; i++) sph(x - 0.14 + i * 0.14, 0.34, z + 0.04, 0.07, [P.or, P.gr, P.pk][i]);
    }
    cyl(0.42, 0.07, 0.4, 0.14, 0.17, 0.16, P.nv, 18);
    put(new T.CylinderGeometry(0.15, 0.15, 0.05, 22), P.ye, 0.42, 0.4, 0.4, [1.57, 0, 0]);
  } },
  belfry: { n: "종탑", t: 1.8, b: () => {
    box(0, 0, 0, 1.1, 0.12, 1.1, P.ye);
    box(0, 0.12, 0, 0.78, 0.8, 0.78, P.cr);
    door(0, 0.12, 0.4, 0.32, 0.5, P.wi);
    door(0.4, 0.3, 0, 0.24, 0.38, P.wi, 1);
    ball4((a, b) => box(a * 0.31, 0.92, b * 0.31, 0.13, 0.6, 0.13, P.cr));
    put(new T.LatheGeometry([[0, 0], [0.22, 0], [0.22, 0.03], [0.15, 0.22], [0.09, 0.36], [0, 0.38]].map((p) => new T.Vector2(...p)), 20), P.or, 0, 1.05, 0);
    sph(0, 1.04, 0, 0.05, P.nv);
    box(0, 1.5, 0, 0.9, 0.08, 0.9, P.ye);
    put(new T.ConeGeometry(0.66, 0.5, 4), P.co, 0, 1.83, 0, [0, 0.785, 0]);
    sph(0, 2.1, 0, 0.06, P.ye);
  } }
});
IT.vane.n = "풍차";
IT.water.n = "물탱크";
Object.assign(IT, {
  quarry: { n: "돌산", t: 0.8, b: () => {
    box(0, 0, 0, 1.5, 0.08, 1.5, "#b9aa94");
    for (const [x, z, w2, h, d, c] of [[-0.35, -0.35, 0.7, 0.95, 0.7, "#cfc3ae"], [0.3, -0.42, 0.62, 0.6, 0.6, "#e2d8c4"], [-0.45, 0.3, 0.5, 0.42, 0.6, "#e2d8c4"], [0.1, 0.05, 0.4, 0.3, 0.4, "#b8aa92"]]) put(new T.CylinderGeometry(w2 * 0.34, w2 * 0.62, h, 5), c, x, 0.06 + h / 2, z, [0, x * 3 + z, 0], [1, 1, d / w2]);
    for (const [x, z] of [[0.5, 0.45], [0.25, 0.55], [0.55, 0.15]]) box(x, 0.08, z, 0.2, 0.16, 0.2, "#efe6d4");
  } },
  stepf: { n: "계단 공장", t: 1.1, b: () => {
    box(0, 0, 0, 1.5, 0.1, 1.3, P.cr);
    box(-0.3, 0.1, -0.2, 0.8, 0.7, 0.8, P.co);
    for (let i = 0; i < 3; i++) put(new T.BoxGeometry(0.26, 0.3, 0.86), P.ye, -0.56 + i * 0.27, 0.92, -0.2, [0, 0, 0.5]);
    door(-0.3, 0.1, 0.21, 0.34, 0.5, P.wi);
    for (let i = 0; i < 4; i++) box(0.42, 0.1, 0.42 - i * 0.2, 0.4, 0.12 + i * 0.12, 0.2, i % 2 ? P.wh : "#ffd9b0");
    cyl(0.2, 0.8, -0.45, 0.07, 0.09, 0.5, P.wi, 12);
  } },
  sand: { n: "모래밭", t: 0.4, b: () => {
    box(0, 0, 0, 1.5, 0.1, 1.5, "#f3d9a2");
    cone(-0.25, 0.08, -0.2, 0.5, 0.42, "#ffe7b8", 28);
    cone(0.35, 0.08, 0.25, 0.32, 0.26, "#f7dca6", 24);
    box(0.35, 0.08, -0.45, 0.4, 0.1, 0.3, "#c98a52");
  } },
  mine: { n: "철광", t: 1, b: () => {
    box(0, 0, 0, 1.5, 0.08, 1.4, "#7d86a6");
    put(new T.CylinderGeometry(0.35, 0.74, 0.95, 6), "#626b90", -0.1, 0.52, -0.15);
    wall(-0.1, 0.08, 0.42, 0.62, 0.62, 0.2, "#8a5a44", [[0, 0.36, 0.5]]);
    door(-0.1, 0.09, 0.43, 0.36, 0.5, "#232348");
    for (const z of [-0.08, 0.08]) box(0.35, 0.08, 0.45 + z, 0.8, 0.03, 0.03, P.nv);
    box(0.5, 0.12, 0.45, 0.3, 0.18, 0.26, P.or);
    sph(0.5, 0.34, 0.45, 0.11, "#c4683f");
  } },
  glassw: { n: "유리 공방", t: 1.1, b: () => {
    box(0, 0, 0, 1.4, 0.1, 1.3, P.cr);
    cyl(-0.2, 0.1, -0.1, 0.4, 0.46, 0.5, "#35a5b0", 24);
    cone(-0.2, 0.6, -0.1, 0.42, 0.5, P.wh, 24);
    sph(-0.2, 0.3, 0.34, 0.12, P.or, [1, 1, 0.4]);
    for (const [x, z, h, c] of [[0.45, 0.35, 0.36, "#9fe8e0"], [0.52, -0.05, 0.5, "#ffc4a0"], [0.3, 0.5, 0.24, "#c9b8f0"]]) {
      cyl(x, 0.1, z, 0.05, 0.09, h * 0.6, c, 14);
      sph(x, 0.1 + h * 0.75, z, 0.08, c);
    }
  } },
  partf: { n: "부품 공장", t: 1.1, b: () => {
    box(0, 0, 0, 1.5, 0.1, 1.3, "#c9d0e2");
    box(-0.2, 0.1, -0.15, 0.9, 0.62, 0.8, P.bl);
    box(-0.2, 0.72, -0.15, 1, 0.08, 0.9, P.ye);
    for (const [x, r] of [[-0.42, 0.17], [-0.02, 0.22]]) {
      put(new T.CylinderGeometry(r, r, 0.07, 20), P.ye, x, 0.4, 0.29, [1.57, 0, 0]);
      for (let i = 0; i < 8; i++) put(new T.BoxGeometry(0.07, 0.07, 0.07), P.ye, x + Math.cos(i * 0.785) * (r + 0.02), 0.4 + Math.sin(i * 0.785) * (r + 0.02), 0.29, [0, 0, i * 0.785]);
      put(new T.CylinderGeometry(0.05, 0.05, 0.09, 12), P.nv, x, 0.4, 0.29, [1.57, 0, 0]);
    }
    cyl(-0.5, 0.8, -0.35, 0.08, 0.1, 0.4, P.wi, 12);
    box(0.5, 0.1, 0.3, 0.3, 0.14, 0.4, P.wh);
  } },
  bank: { n: "은행", t: 1.3, b: () => {
    box(0, 0, 0, 1.5, 0.12, 1.3, P.wh);
    box(0, 0.12, 0, 1.36, 0.1, 1.16, P.ye);
    box(0, 0.22, -0.12, 1.1, 0.72, 0.8, P.cr);
    for (const x of [-0.48, -0.16, 0.16, 0.48]) cyl(x, 0.22, 0.42, 0.06, 0.07, 0.72, P.wh, 14);
    box(0, 0.94, 0.02, 1.34, 0.1, 1.1, P.ye);
    put(new T.CylinderGeometry(0.76, 0.76, 1.02, 3), P.co, 0, 1.2, 0.02, [1.57, 0, 0], [1, 1, 0.42]);
    door(0, 0.22, 0.29, 0.3, 0.52, P.wi);
    put(new T.CylinderGeometry(0.13, 0.13, 0.05, 24), P.ye, 0, 1.2, 0.56, [1.57, 0, 0]);
  } },
  plant: { n: "발전소", t: 1.5, y: 0.66, z: 0.62, ax: "z", b: () => {
    box(0, 0, 0, 1.5, 0.1, 1.4, P.cr);
    box(-0.05, 0.1, -0.2, 1, 0.85, 0.8, P.te);
    box(-0.05, 0.95, -0.2, 1.12, 0.09, 0.92, P.ye);
    cyl(-0.3, 1.04, -0.35, 0.15, 0.2, 0.62, P.wh, 20);
    cyl(0.2, 1.04, -0.35, 0.12, 0.16, 0.44, P.wh, 20);
    box(0, 0.02, 0.62, 1.2, 0.06, 0.3, P.wa);
    for (const x of [-0.2, 0.2]) post(x, 0.45, 0.7, P.nv, 0.03);
  }, s: () => {
    ring(0, 0, 0, 0.42, 0.03, P.wi);
    for (let i = 0; i < 8; i++) put(new T.BoxGeometry(0.2, 0.05, 0.2), P.or, Math.cos(i * 0.785) * 0.42, Math.sin(i * 0.785) * 0.42, 0, [0, 0, i * 0.785]);
  }, v: 0.9 },
  lake: { n: "저수지", t: 0.3, b: () => {
    box(0, 0, 0, 1.9, 0.16, 1.9, P.wh);
    box(0, 0.1, 0, 1.66, 0.1, 1.66, P.wa);
    for (const [x, z] of [[-0.4, -0.35], [0.35, 0.4], [0.1, -0.5]]) cyl(x, 0.2, z, 0.14, 0.14, 0.02, P.gr, 18);
    sph(-0.4, 0.27, -0.35, 0.07, P.pk);
    cyl(0.55, 0.16, -0.55, 0.12, 0.14, 0.5, P.bl, 16);
    dome(0.55, 0.66, -0.55, 0.17, P.ye);
  } }
});
IT.smith.n = "대장간";
IT.stall.n = "가게";
IT.yard.n = "시장";
IT.stage.n = "극장";
IT.compost.n = "비료 공장";
IT.grove.n = "숲";
IT.house.n = "집";
var FLAT = Object.keys(IT).filter((k) => IT[k].f);
var CROP = ["berry", "sun", "pump", "mush"];
Object.assign(IT.robot, { t: 0.9 });
var CELL = 2;
var LV = 1.6;
var R = 3;
var LINK = 8;
var REG = [
  { n: "꽃담 언덕", s: 0, c: [P.or, P.ye, P.co], roof: "dome", tw: "sq", w: { floor: 3, stair: 4, bridge: 1, tower: 2.4, field: 3, arch: 1, tree: 2, house: 1 }, crop: ["berry", "sun"] },
  { n: "물길 정원", s: 1, c: [P.pk, P.cr, P.co], roof: "dome", tw: "sq", w: { floor: 3, stair: 3, bridge: 2, tower: 1.6, pool: 3, arch: 3, fount: 1, tree: 1 }, crop: ["sun"] },
  { n: "별빛 층계", s: 2, c: [P.te, P.cr, P.bl], roof: "scope", tw: "cy", w: { floor: 2, stair: 6, bridge: 1.5, tower: 3, arch: 1, tree: 1, water: 1 }, crop: ["mush"] },
  { n: "깃발 성곽", s: 3, c: [P.bl, P.ye, P.pk], roof: "cone4", tw: "sq", w: { floor: 3, stair: 3, bridge: 2, tower: 3.6, arch: 3, field: 1 }, crop: ["pump"] },
  { n: "파도 부두", s: 4, c: [P.wh, P.co, P.bl], roof: "light", tw: "cy", w: { floor: 3, stair: 3, bridge: 4, tower: 2, pool: 1.6, house: 1.6, snack: 1 }, crop: ["berry"] },
  { n: "숲 테라스", s: 5, c: [P.gr, P.cr, P.te], roof: "cone4", tw: "sq", w: { floor: 4, stair: 4, bridge: 1, tower: 1.2, tree: 5, field: 3, house: 1 }, crop: ["mush", "pump"] },
  { n: "바람 고개", s: 6, c: [P.co, P.cr, P.te], roof: "mill", tw: "oc", w: { floor: 3, stair: 4, bridge: 2, tower: 2.8, field: 2, arch: 1, water: 1 }, crop: ["pump", "sun"] },
  { n: "종소리 탑", s: 7, c: [P.bl, P.cr, P.or], roof: "bell", tw: "sq", w: { floor: 2, stair: 4, bridge: 2, tower: 3.6, arch: 2, fount: 1, wheel: 0.8 }, crop: ["berry"] }
];
var rng = (s) => {
  s = (s * 7919 + 12345) % 2147483647;
  for (let i = 0; i < 5; i++) s = s * 48271 % 2147483647;
  return () => {
    s = s * 48271 % 2147483647;
    return s / 2147483647;
  };
};
var spot = (n) => {
  const o = n % 2, h = n >> 1;
  return { x: (h + 0) * LINK * CELL, y: o * 2 * LV, z: -(h + o) * LINK * CELL, k: n % 8 };
};
var CEN_ = { n: "중앙 마을", s: 0, c: [P.cr, P.ye, P.co], roof: "dome", tw: "cy", w: {}, crop: ["sun"] };
var regN = (n) => REG[n % 8];
var seeds = [];
var plans = [];
var ky = (x, z) => x + "," + z;
var seed = (n) => {
  if (seeds[n]) return seeds[n];
  const g = REG[n % 8], r = rng(311 * (n + 2)), occ = /* @__PURE__ */ new Map(), L = [], road = [];
  const o = n % 2, out = o ? [1, 0] : [0, -1], inn = o ? [0, 1] : [-1, 0];
  for (let i = 1; i <= 3; i++) {
    occ.set(ky(out[0] * i, out[1] * i), { x: out[0] * i, z: out[1] * i, h: o ? i < 3 ? 0 : -1 : i < 3 ? 0 : 1, t: "r" });
    if (n) occ.set(ky(inn[0] * i, inn[1] * i), { x: inn[0] * i, z: inn[1] * i, h: 0 + (i > 2 ? o ? -1 : 1 : 0), t: "r" });
  }
  const hid = /* @__PURE__ */ new Set(), at = (x, z) => occ.get(ky(x, z)), ok = (x, z) => Math.abs(x) <= R && Math.abs(z) <= R && !occ.has(ky(x, z)) && !hid.has(ky(x, z));
  const clear = (x, z, h, tall = 0) => {
    for (let d = 1; d < 4; d++) {
      const b = at(x - d, z - d), f = at(x + d, z + d);
      if (b && h + tall > b.h + d - 1) return 0;
      if (f && f.h + (f.tall || 0) > h + d - 1) return 0;
    }
    return 1;
  };
  const put_ = (x, z, h, t, e = {}) => {
    const c = { x, z, h, t, ...e };
    occ.set(ky(x, z), c);
    return c;
  }, push = (k, c, from, e = {}) => L.push({ k, c, from, ...e });
  const c0 = put_(0, 0, 0, "f", { nb: [] });
  push("floor", c0, c0);
  const fl = [c0], joinc = (a, b) => {
    a.nb.push(b);
    b.nb.push(a);
  };
  const D4 = [[-1, 0], [0, -1], [1, 0], [0, 1]], ks = Object.keys(g.w), tot = ks.reduce((a, k) => a + g.w[k], 0);
  let bad = 0, tw = 0;
  while (0) {
    bad++;
    let q = r() * tot, k = ks[0];
    for (const e of ks) {
      if ((q -= g.w[e]) < 0) {
        k = e;
        break;
      }
    }
    if (L.length < 4 && k != "stair" && k != "floor") continue;
    const b = fl[Math.floor(Math.pow(r(), 0.7) * fl.length)], i = Math.floor(r() * 4), [dx, dz] = D4[i], up = i < 2;
    const x = b.x + dx, z = b.z + dz;
    if (k == "tree") {
      if (b.deco || b == c0) continue;
      b.deco = 1;
      push("tree", b, b, { v: r() });
      bad = 0;
      continue;
    }
    if (k == "arch") {
      if (b.deco || b == c0 || b.nb.length < 2 || at(b.x - 1, b.z - 1) || hid.has(ky(b.x, b.z))) continue;
      b.deco = 1;
      push("arch", b, b, { v: b.nb[0].x != b.x });
      hid.add(ky(b.x - 1, b.z - 1));
      bad = 0;
      continue;
    }
    if (!ok(x, z)) continue;
    if (k == "floor") {
      if (!clear(x, z, b.h)) continue;
      const c2 = put_(x, z, b.h, "f", { nb: [] });
      joinc(b, c2);
      fl.push(c2);
      push("floor", c2, b);
      bad = 0;
      continue;
    }
    if (k == "stair" || k == "bridge") {
      const x2 = x + dx, z2 = z + dz, h = k == "stair" ? b.h + (up ? 1 : -1) : b.h;
      if (!ok(x2, z2) || h > 3 || h < -2 || !clear(x2, z2, h) || !clear(x, z, Math.max(b.h, h) - (k == "stair" ? 1 : 0))) continue;
      const s = put_(x, z, (b.h + h) / 2, k[0] == "s" ? "s" : "b", { nb: [], a: b.h, b: h, dx, dz }), c2 = put_(x2, z2, h, "f", { nb: [] });
      joinc(b, s);
      joinc(s, c2);
      fl.push(c2);
      push(k, s, b);
      push("floor", c2, s);
      bad = 0;
      continue;
    }
    const tall = k == "tower" || k == "water" || k == "wheel";
    if (tall && [[-1, -1], [-2, -2], [-1, 0], [0, -1]].some((a) => at(x + a[0], z + a[1]) && at(x + a[0], z + a[1]) != b)) continue;
    if (!tall && !clear(x, z, b.h)) continue;
    if (k == "tower" && tw >= 6 || (k == "house" || k == "fount" || k == "water" || k == "snack" || k == "wheel") && L.some((a) => a.k == k)) continue;
    const c = put_(x, z, b.h, "x", { tall: tall ? 2 : 0 });
    if (tall) for (const a of [[-1, -1], [-2, -2]]) hid.add(ky(x + a[0], z + a[1]));
    if (k == "tower") {
      tw++;
      const m = 1 + Math.floor(r() * 3.2);
      push("floor", c, b);
      for (let j = 0; j < m; j++) push("tower", c, b, { j });
      push("roof", c, b, { j: m });
    } else {
      push("floor", c, b);
      push(k, c, b, { v: r(), side: ok(x + 1, z) ? 1 : 0 });
      if (k == "pool" && ok(x + 1, z)) hid.add(ky(x + 1, z));
    }
    bad = 0;
  }
  if (n) {
    const p = (n - 1) % 2, d = p ? [1, 0] : [0, -1], s = p ? -1 : 1, a = spot(n - 1), b = spot(n);
    let h = 0;
    for (let i = 1; i < LINK; i++) {
      const x = d[0] * i, z = d[1] * i;
      if (i == 2 || i == 6) {
        road.push({ k: "stair", c: { x, z, a: h, b: h + s, dx: d[0], dz: d[1] } });
        h += s;
      } else road.push({ k: i == 4 ? "bridge" : "floor", c: { x, z, h, a: h, b: h, dx: d[0], dz: d[1], thin: 1 } });
    }
  }
  return seeds[n] = { L, road, g, n };
};
var D4_ = [[-1, 0], [0, -1], [1, 0], [0, 1]];
var TALL = { house: 0.9, snack: 0.9, fount: 0.5, water: 1.7, wheel: 1.7, ...Object.fromEntries(Object.keys(IT).filter((k) => IT[k].t).map((k) => [k, IT[k].t])) };
var low_ = (k) => FA[k] ? Math.max(0, (TALL[k] || 0) - 1) : TALL[k] || 0;
var deco = (c, k, j) => {
  if (k == "tree" || k == "arch" || IT[k]?.f) c.deco = 1;
  deco_(c, k, j);
};
var deco_ = (c, k, j) => {
  const t = k == "arch" ? 1.6 : k == "tree" ? 0.5 : k == "roof" ? 0.8 + 0.875 * j : low_(k);
  c.tall = Math.max(c.tall || 0, t);
};
var plan = (n) => {
  if (plans[n]) return plans[n];
  const q = seed(n), o = n % 2, k = S.k[n], L = q.L.slice(0, k), occ = /* @__PURE__ */ new Map(), hid = /* @__PURE__ */ new Set(), P_ = plans[n] = { L, road: q.road, g: q.g, n, occ, hid };
  for (const [d, s] of n ? [[o ? [1, 0] : [0, -1], o ? -1 : 1], [o ? [0, 1] : [-1, 0], o ? -1 : 1]] : [[[0, -1], 1]]) for (let i = 1; i <= 3; i++) occ.set(ky(d[0] * i, d[1] * i), { x: d[0] * i, z: d[1] * i, h: i > 2 ? s : 0, t: "r" });
  for (const [x, z] of o ? [] : [[-3, -5], [-3, -6], [-2, -5], [-5, -3], [-6, -3], [-5, -2]]) occ.set(ky(x, z), { x, z, h: 2, t: "n" });
  const has = new Set(L.map((p) => p.c));
  for (const c of has) {
    occ.set(ky(c.x, c.z), c);
    c.deco = 0;
    c.tall = 0;
    if (c.nb) c.nb = c.nb.filter((e) => has.has(e));
  }
  if (n) {
    const d = o ? [0, 1] : [-1, 0], c0 = L[0].c, c = P_.gate = { x: d[0], z: d[1], h: 0, t: "f", nb: [c0], deco: 1 };
    occ.set(ky(c.x, c.z), c);
    c0.nb.push(c);
  }
  for (const c of has) c.on = 1;
  L[0].c.o = S.o?.[n];
  if (P_.gate) P_.gate.on = 1;
  for (const p of L) {
    deco(p.c, p.k, p.j);
    if (p.k == "pool" && p.side) hid.add(ky(p.c.x + 1, p.c.z));
  }
  for (const r of S.x[n] || (S.x[n] = [])) {
    claim(P_, r);
    lay(P_, r);
  }
  for (const j of S.p[n] || (S.p[n] = [])) for (const r of j.r) claim(P_, r);
  for (const c of occ.values()) if (c.t != "r") c.n ??= n;
  if (n) road_(n, P_);
  return P_;
};
var claim = (P_, [k, x, z, h, fx2, fz, j, v, a, b, dx, dz, side, solid]) => {
  const { occ, hid } = P_;
  let c = occ.get(ky(x, z));
  if (!c) {
    c = { x, z, h, e: 1, n: P_.n };
    if (k == "stair" || k == "bridge") Object.assign(c, { t: k[0], a, b, dx, dz, nb: [] });
    else if (solid) c.t = "x";
    else {
      c.t = "f";
      c.nb = [];
    }
    occ.set(ky(x, z), c);
  } else if (FA[k] && c.t == "f") c.pend = 1;
  deco(c, k, j);
  if (k == "pool" && side) hid.add(ky(x + 1, z));
  return c;
};
var piece = (P_, [k, x, z, h, fx2, fz, j, v, a, b, dx, dz, side, solid, u, by]) => {
  const c = P_.occ.get(ky(x, z)), p = { k, c, from: P_.occ.get(ky(fx2, fz)) || c, v };
  if (j >= 0) p.j = j;
  if (side) p.side = 1;
  if (u >= 0) p.u = u;
  if (by >= 0) p.by = by;
  return p;
};
var lay = (P_, r, p = piece(P_, r)) => {
  const c = p.c;
  if (FA[r[0]] && c.t == "f") {
    c.t = "x";
    c.o = r[15];
    for (const q of c.nb) q.nb = q.nb.filter((e) => e != c);
  }
  if (c.o == null && r[15] >= 0) c.o = r[15];
  if (!c.on) {
    c.on = 1;
    if (c.nb) {
      const js = (p2, q) => {
        if (p2 && p2.nb && p2 != q && !p2.nb.includes(q)) {
          p2.nb.push(q);
          q.nb.push(p2);
        }
      };
      js(p.from, c);
      if (c.t == "f") for (const [i, m] of D4_) {
        const q = P_.occ.get(ky(c.x + i, c.z + m));
        if (q && q.on && q.t == "f" && q.h == c.h) js(q, c);
      }
    }
  }
  P_.L.push(p);
  return p;
};
var FA = {
  quarry: { t: [0, 1], need: {}, out: { stone: 3 }, act: [["pick", 7], ["stack", 2]], cool: 3 },
  pit: { t: [0, 1], need: {}, out: { soil: 3 }, act: [["shovel", 6], ["stack", 2]], cool: 3 },
  grove: { t: [5, 0], need: {}, out: { wood: 3, leaf: 2 }, act: [["chop", 6], ["leaf", 3], ["stack", 2]], cool: 18 },
  well: { t: [4, 5], need: { stone: 4 }, sv: "water" },
  compost: { t: [5, 0], need: { stone: 2, wood: 3 }, in: { leaf: 2, soil: 1 }, out: { fert: 3 }, act: [["mix", 7], ["stack", 2]] },
  field: { t: [5, 0], need: { soil: 3 }, line: "water", in: { seed: 1, fert: 1 }, out: { crop: 6 }, grow: 60 },
  glass: { t: [5, 2], need: { glass: 4, iron: 2 }, line: "water", in: { seed: 1, fert: 1 }, out: { crop: 10 }, grow: 55 },
  kiln: { t: [1, 0], need: { stone: 4, soil: 3 }, in: { soil: 2, wood: 1 }, out: { brick: 3 }, act: [["mix", 3], ["fire", 6], ["stack", 2]] },
  saw: { t: [1, 0], need: { stone: 2, wood: 4 }, in: { wood: 2 }, out: { plank: 3 }, act: [["saw", 7], ["stack", 2]] },
  stepf: { t: [1, 0], need: { brick: 4, plank: 3 }, in: { stone: 2, brick: 1 }, out: { step: 2 }, act: [["hammer", 7], ["stack", 2]] },
  sand: { t: [0, 1], need: { plank: 2 }, out: { sand: 3 }, act: [["shovel", 6], ["stack", 2]], cool: 3 },
  mine: { t: [0, 1], need: { plank: 3, stone: 2 }, out: { ore: 3 }, act: [["pick", 8], ["stack", 2]], cool: 3 },
  smith: { t: [1, 0], need: { brick: 5, stone: 2 }, in: { ore: 2, wood: 1 }, out: { iron: 3 }, act: [["fire", 4], ["hammer", 5], ["stack", 2]] },
  glassw: { t: [1, 2], need: { brick: 4, stone: 2 }, in: { sand: 2, wood: 1 }, out: { glass: 2 }, act: [["fire", 7], ["stack", 2]] },
  partf: { t: [2, 1], need: { brick: 4, iron: 2 }, in: { iron: 1, plank: 1 }, out: { part: 2 }, act: [["hammer", 7], ["stack", 2]] },
  bake: { t: [1, 5], need: { brick: 4, plank: 2 }, line: "water", in: { crop: 2, wood: 1 }, out: { bread: 4 }, act: [["mix", 3], ["fire", 5], ["stack", 2]] },
  snack: { t: [1, 2], need: { brick: 5, part: 2 }, line: "wire", in: { crop: 2 }, out: { snack: 3 }, act: [["mix", 5], ["stack", 2]] },
  stall: { t: [3, 2], need: { plank: 4, brick: 2 }, sv: "shop" },
  house: { t: [1, 5], need: { brick: 5, plank: 3 }, sv: "sleep" },
  stage: { t: [3, 4], need: { plank: 6, brick: 3, glass: 1 }, sv: "fun" },
  vane: { t: [4, 2], need: { plank: 4, part: 2 }, sv: "power" },
  volt: { t: [2, 4], need: { brick: 4, iron: 2, part: 2 }, line: "wire", sv: "power" },
  cart: { t: [4, 3], need: { plank: 3, part: 2 }, line: "rail", sv: "carry" }
};
var fx = () => {
};
var onBuilt = () => {
};
var sum = (o) => Object.values(o || {}).reduce((a, b) => a + b, 0);
var RN = /* @__PURE__ */ new Map();
var ck = (c) => c.n + "," + c.x + "," + c.z;
var cellOf = (k) => {
  const [n, x, z] = k.split(",").map(Number);
  plan(n);
  return RN.get(k) || plan(n).occ.get(ky(x, z));
};
var hy = (c) => c.t == "s" ? (c.a + c.b) / 2 : c.h;
var wpos = (c) => {
  const p = spot(c.n);
  return [p.x + c.x * CELL, p.y + hy(c) * LV, p.z + c.z * CELL];
};
var road_ = (n, P_) => {
  const q = plan(n - 1), c0 = q.L[0].c, L = P_.road;
  let last2 = c0;
  for (let i = 0; i < 6; i++) {
    const c = { ...L[i].c, n: n - 1, t: L[i].k == "stair" ? "s" : "f", nb: [], on: 1, road: 1 };
    RN.set(ck(c), c);
    last2.nb.push(c);
    c.nb.push(last2);
    last2 = c;
  }
  last2.nb.push(P_.gate);
  P_.gate.nb.push(last2);
};
var here = (n) => S.c.filter((c) => c.n == n);
var ZC = { shop: "stall", market: "yard", bank: "bank", lake: "lake", plant: "plant", quarry: "quarry", pit: "pit", grove: "grove" };
var zp = (k) => plan(0).L.find((p) => p.k == ZC[k]);
var hs = (x, z) => {
  const t = Math.sin(x * 127.1 + z * 311.7) * 43758.5;
  return t - Math.floor(t);
};
var face = (x, y, z, c, f, h = 0.95) => {
  door(x - 0.42, y, z + 1, 0.5, h, f);
  door(x + 0.42, y, z + 1, 0.5, h, f);
  door(x + 1, y, z - 0.42, 0.5, h, f, 1);
  door(x + 1, y, z + 0.42, 0.5, h, f, 1);
};
var slab = (c, g, n) => {
  const x = c.x * CELL, z = c.z * CELL, y = c.h * LV, q = hs(c.x + n * 7, c.z), [a, t, e] = g.c, body = q > 0.78 ? e : a, dark = body == e ? a : P.wi;
  dly = 0.1;
  box(x, y - 0.18, z, 2.02, 0.18, 2.02, t);
  dly = 0.2;
  box(x, y - 1.42, z, 2, 1.24, 2, body);
  if (!c.thin || q > 0.4) face(x, y - 1.36, z, body, g.c[2] == body ? P.wi : g.c[2]);
  box(x, y - 1.54, z, 2.06, 0.12, 2.06, t);
  dly = 0.45;
  if (q < 0.42) {
    {
      const l = c.e && c.h > 0 ? 9 + y : 9;
      box(x, y - 1.5 - l, z, 1.05, l, 1.05, a);
    }
    ;
    box(x, y - 1.9, z, 1.35, 0.36, 1.35, a);
    box(x, y - 2.02, z, 1.2, 0.12, 1.2, t);
  } else if (q < 0.72) {
    box(x, y - 2, z, 1.5, 0.46, 1.5, a);
    box(x, y - 2.46, z, 1, 0.46, 1, body);
    box(x, y - 3.3, z, 0.5, 0.84, 0.5, a);
  } else for (const [i, j, l] of [[0.6, 0.6, 2.4], [-0.6, 0.6, 1.5], [0.6, -0.6, 3.2]]) box(x + i, y - 1.54 - l, z + j, 0.36, l, 0.36, a);
  dly = 0.3;
  box(x, y, z + 0.93, 1.86, 0.025, 0.05, a);
  box(x + 0.93, y, z, 0.05, 0.025, 1.86, a);
};
var flight = (c, g) => {
  const x = c.x * CELL, z = c.z * CELL, N = 8, ru = CELL / N, up = c.b > c.a, col = hs(c.x, c.z + 9) > 0.5 ? g.c[1] : g.c[2] == P.te ? P.or : g.c[2];
  for (let i = 0; i < N; i++) {
    dly = 0.1 + i * 0.09;
    const t = (i + 0.5) * ru - 1, q = up ? (i + 1) / N : 1 - i / N, lo = Math.min(c.a, c.b) * LV, tp = lo + q * LV, bt = lo + (up ? i / N : 1 - (i + 1) / N) * LV - 0.62;
    box(x + c.dx * t, bt, z + c.dz * t, c.dx ? ru : 1.3, tp - bt, c.dz ? ru : 1.3, col);
  }
};
var spanb = (c, g) => {
  const x = c.x * CELL, z = c.z * CELL, y = c.h * LV, t = !!c.dz;
  dly = 0.15;
  wall(x, y - 1.5, z, 2, 1.5, 1.4, g.c[0], [[0, 1.5, 1.25]], t);
  dly = 0.4;
  for (const e of [-0.66, 0.66]) box(x + (t ? e : 0), y, z + (t ? 0 : e), t ? 0.1 : 2, 0.22, t ? 2 : 0.1, g.c[1]);
};
var lvl = (c, g, j) => {
  const x = c.x * CELL, z = c.z * CELL, w2 = 1.5 - j * 0.1, y = c.h * LV + j * 1.4, [a, t, e] = g.c, col = j % 2 ? a == P.wh ? P.co : e : a == P.wh ? P.wh : e == P.bl && a == P.te ? P.te : a, wn = P.wi;
  dly = 0.1;
  if (g.tw == "sq") {
    box(x, y, z, w2, 1.3, w2, col);
    dly = 0.3;
    j ? slit2(x, y + 0.45, z, w2, wn) : (door(x, y, z + w2 / 2, 0.5, 0.95, wn), door(x + w2 / 2, y + 0.35, z, 0.32, 0.6, wn, 1));
    box(x, y + 1.3, z, w2 + 0.16, 0.1, w2 + 0.16, t);
  } else {
    const n = g.tw == "oc" ? 8 : 36;
    cyl(x, y, z, w2 / 2 - 0.04, w2 / 2, 1.3, col, n);
    dly = 0.3;
    if (!j) box(x, y, z + w2 / 2 - 0.12, 0.6, 1, 0.3, t), door(x, y, z + w2 / 2 + 0.03, 0.42, 0.82, wn);
    cyl(x, y + 1.3, z, w2 / 2 + 0.08, w2 / 2 + 0.08, 0.1, t, n);
  }
};
var slit2 = (x, y, z, w2, c) => {
  for (const e of [-0.28, 0.28]) {
    door(x + e, y, z + w2 / 2, 0.2, 0.52, c);
    door(x + w2 / 2, y, z + e, 0.2, 0.52, c, 1);
  }
};
var top_ = (c, g, j) => {
  const x = c.x * CELL, z = c.z * CELL, y = c.h * LV + j * 1.4, [a, t, e] = g.c, w2 = 1.5 - j * 0.1, k = g.roof;
  dly = 0.1;
  if (k == "dome") {
    dome(x, y, z, w2 * 0.46, hs(c.x, c.z) > 0.5 ? P.te : P.bl);
    cyl(x, y + w2 * 0.44, z, 0.025, 0.025, 0.5, P.ye, 8);
    sph(x, y + w2 * 0.44 + 0.55, z, 0.08, P.ye);
  }
  if (k == "cone4") {
    cone(x, y, z, w2 * 0.74, 1.25, a == P.gr ? P.or : P.co, 4);
    cyl(x, y + 1.2, z, 0.02, 0.02, 0.5, P.nv, 8);
    box(x + 0.17, y + 1.45, z, 0.32, 0.2, 0.03, P.ye);
  }
  if (k == "scope") {
    dome(x, y, z, w2 * 0.5, P.bl);
    const q = new T.CylinderGeometry(0.13, 0.18, 1.3, 20);
    q.applyQuaternion(new T.Quaternion().setFromUnitVectors(new T.Vector3(0, 1, 0), new T.Vector3(-0.62, 0.6, 0.62).normalize()));
    put(q, P.ye, x - 0.3, y + 0.75, z + 0.3);
  }
  if (k == "light") {
    cyl(x, y, z, 0.3, 0.3, 0.5, P.ye, 20);
    cyl(x, y, z, 0.52, 0.52, 0.08, P.nv, 30);
    cone(x, y + 0.5, z, 0.46, 0.5, P.co);
  }
  if (k == "wood") {
    box(x, y, z, w2, 0.12, w2, P.gr);
    for (const [i, m, q] of [[-0.3, -0.25, 0.8], [0.3, 0.1, 0.6], [-0.15, 0.35, 0.5]]) {
      const b = bin.length;
      pine(x + i, z + m, q, [P.gr, P.te, P.or][Math.round(q * 3) % 3]);
      for (let i2 = b; i2 < bin.length; i2++) bin[i2].translate(0, y + 0.1, 0);
    }
  }
  if (k == "clock") {
    box(x, y, z, w2 * 0.8, 0.95, w2 * 0.8, P.cr);
    for (const r of [0, 1]) {
      const q = new T.CylinderGeometry(0.33, 0.33, 0.04, 28);
      put(q, P.wh, x + (r ? w2 * 0.4 : 0), y + 0.5, z + (r ? 0 : w2 * 0.4), r ? [0, 0, 1.57] : [1.57, 0, 0]);
      const d = (a2, b, l, o) => box(x + (r ? w2 * 0.4 + 0.03 : a2), y + 0.5 + b, z + (r ? a2 : w2 * 0.4 + 0.03), r ? 0.02 : o, l, r ? o : 0.02, P.nv);
      d(0, 0, 0.24, 0.045);
      d(0.08, -0.02, 0.045, 0.18);
    }
    box(x, y + 0.95, z, w2 * 0.92, 0.08, w2 * 0.92, P.ye);
    cone(x, y + 1.03, z, w2 * 0.62, 0.6, P.bl, 4);
  }
  if (k == "crown") {
    box(x, y, z, w2 + 0.1, 0.14, w2 + 0.1, t);
    for (const i of [-1, 0, 1]) for (const m of [-1, 0, 1]) if (i || m) box(x + i * w2 * 0.44, y + 0.14, z + m * w2 * 0.44, 0.26, 0.3, 0.26, a);
    cyl(x, y + 0.14, z, 0.025, 0.025, 0.9, P.nv, 8);
    box(x + 0.2, y + 0.76, z, 0.38, 0.24, 0.03, P.co);
  }
  if (k == "mill") {
    cone(x, y, z, w2 * 0.52, 0.85, P.te, 8);
  }
  if (k == "bell") {
    for (const i of [-1, 1]) for (const m of [-1, 1]) box(x + i * 0.5, y, z + m * 0.5, 0.16, 1, 0.16, P.cr);
    cone(x, y + 1, z, 0.95, 0.8, P.ye, 4);
    put(new T.LatheGeometry([[0, 0], [0.28, 0], [0.28, 0.04], [0.19, 0.28], [0.12, 0.48], [0, 0.5]].map((p) => new T.Vector2(...p)), 22), P.or, x, y + 0.3, z);
    sph(x, y + 0.28, z, 0.06, P.nv);
  }
};
var ROOF = ["dome", "cone4", "scope", "light", "mill", "bell", "wood", "clock", "crown"];
var TW = ["sq", "cy", "oc"];
var own = (p, g) => p.u == null ? g : { ...g, roof: ROOF[p.u % 10], tw: TW[Math.floor(p.u / 10)] };
var tile = (p, g) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, y = c.h * LV, u = p.u, [a, t, e] = g.c;
  dly = 0.4;
  if (u == 1) for (let i = 0; i < 9; i++) i % 2 || box(x - 0.6 + i % 3 * 0.6, y, z - 0.6 + Math.floor(i / 3) * 0.6, 0.56, 0.02, 0.56, a);
  if (u == 2) {
    box(x, y, z, 1.8, 0.05, 1.8, "#7dbb6c");
    for (let i = 0; i < 5; i++) {
      const m = hs(c.x + i, c.z) * 1.5 - 0.75, o = hs(c.x, c.z + i) * 1.5 - 0.75;
      sph(x + m, y + 0.09, z + o, 0.05, [P.wh, P.ye, P.pk][i % 3]);
    }
  }
  if (u == 3) {
    cyl(x, y, z, 0.74, 0.74, 0.018, a, 36);
    cyl(x, y, z, 0.56, 0.56, 0.026, t, 36);
    cyl(x, y, z, 0.3, 0.3, 0.034, e, 36);
  }
  if (u == 4) for (const q of [-1, 1]) {
    box(x + q * 0.8, y, z, 0.12, 0.02, 1.72, e);
    box(x, y, z + q * 0.8, 1.72, 0.02, 0.12, e);
  }
};
var rail = (p, g) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, A = c.a * LV, B = c.b * LV, up = c.b > c.a;
  for (let i = 0; i < 8; i++) {
    dly = 0.2 + i * 0.09;
    const t = (i + 0.5) * 0.25 - 1, y = Math.min(A, B) + (up ? (i + 1) / 8 : 1 - i / 8) * LV;
    if (p.u == 1) for (const e of [-0.72, 0.72]) box(x + c.dx * t + (c.dx ? 0 : e), y - 0.5, z + c.dz * t + (c.dz ? 0 : e), c.dx ? 0.25 : 0.12, 0.74, c.dz ? 0.25 : 0.12, g.c[0]);
    else box(x + c.dx * t, y, z + c.dz * t, c.dx ? 0.25 : 0.55, 0.02, c.dz ? 0.25 : 0.55, g.c[0] == P.co ? P.bl : P.co);
  }
};
var span2 = (p, g) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, y = c.h * LV, t = !!c.dz, bx = (a, b, h, w2, k, d, q) => box(x + (t ? b : a), y + h, z + (t ? a : b), t ? d : w2, k, t ? w2 : d, q);
  dly = 0.15;
  if (p.u == 1) {
    for (let i = 0; i < 8; i++) {
      dly = 0.1 + i * 0.06;
      bx(-0.875 + i * 0.25, 0, -0.12 - Math.sin((i + 0.5) / 8 * 3.14) * 0.14, 0.21, 0.09, 1.2, i % 2 ? "#c98a52" : "#b87642");
    }
    for (const e of [-0.62, 0.62]) {
      for (const q of [-0.95, 0, 0.95]) bx(q, e, -0.25, 0.08, 0.8, 0.08, P.wi);
      bx(0, e, 0.36, 2, 0.05, 0.05, P.cr);
    }
  } else {
    wall(x, y - 1.5, z, 2, 1.5, 1.4, g.c[0], [[0, 1.5, 1.25]], t);
    if (p.u == 2) {
      bx(0, 0, 0, 2, 0.03, 0.9, P.wa);
      for (const e of [-0.6, 0.6]) bx(0, e, 0, 2, 0.24, 0.2, P.wh);
    } else for (const e of [-0.66, 0.66]) {
      for (let i = 0; i < 5; i++) bx(-0.8 + i * 0.4, e, 0, 0.12, 0.4, 0.12, P.wh);
      bx(0, e, 0.4, 2, 0.08, 0.2, g.c[1]);
    }
  }
};
var cropOf = (p, g) => p.u != null ? CROP[p.u] : g.crop[Math.floor(p.v * g.crop.length)];
OUR(IT);
var IK = { robot: 1 };
for (const k in IT) if (IT[k].s) IK[k] = 1;
var cast = (p, g, n) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, y = (c.h || 0) * LV;
  switch (p.k) {
    case "floor":
      slab(c, g, n);
      return p.u && tile(p, g);
    case "stair":
      flight(c, g);
      return p.u && rail(p, g);
    case "bridge":
      return p.u ? span2(p, g) : spanb(c, g);
    case "tower":
      return lvl(c, own(p, g), p.j);
    case "roof":
      return top_(c, own(p, g), p.j);
    case "arch":
      dly = 0.1;
      wall(x, y, z, 2, 2.3, 0.42, g.c[2], [[0, 1.15, 1.85]], p.v);
      dly = 0.4;
      box(x, y + 2.3, z, p.v ? 0.6 : 2.1, 0.14, p.v ? 2.1 : 0.6, g.c[1]);
      for (const e of [-0.8, 0.8]) cone(x + (p.v ? 0 : e), y + 2.44, z + (p.v ? e : 0), 0.16, 0.4, P.ye, 4);
      return;
    case "tree":
      dly = 0.1;
      pine(x - 0.62, z - 0.62, 1, [P.gr, P.te, P.or, P.pk][Math.floor(p.v * 4)]);
      bin.at(-1).translate(0, y, 0);
      bin.at(-2).translate(0, y, 0);
      if (p.v > 0.4) {
        pine(x - 0.2, z - 0.72, 0.62, P.gr);
        bin.at(-1).translate(0, y, 0);
        bin.at(-2).translate(0, y, 0);
      }
      return;
    case "pool":
      dly = 0.1;
      for (const [a, b, w2, d] of [[0, -0.9, 2, 0.18], [0, 0.9, 2, 0.18], [-0.9, 0, 0.18, 2]]) box(x + a, y, z + b, w2, 0.22, d, P.wh);
      box(x + 0.05, y + 0.02, z, 1.85, 0.08, 1.66, P.wa);
      for (const [a, b] of [[-0.4, -0.35], [0.2, 0.4]]) cyl(x + a, y + 0.1, z + b, 0.16, 0.16, 0.03, P.gr, 18);
      sph(x - 0.4, y + 0.2, z - 0.35, 0.08, P.co);
      if (p.side) {
        dly = 0.5;
        box(x + 1.02, y - 6, z, 0.06, 6.1, 1.5, "#eafffb");
      } else box(x + 0.9, y, z, 0.18, 0.22, 2, P.wh);
      return;
  }
  off.makeTranslation(x, y, z);
  if (p.k == "field") {
    bare = 1;
    IT[cropOf(p, g)].b(0);
    bare = 0;
  } else IT[p.k].b(3);
  off.identity();
};
var spins = (p, g) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, y = (c.h || 0) * LV;
  if (IK[p.k] && IT[p.k].s) {
    const d = IT[p.k];
    return { f: d.s, p: [x + (d.x || 0), y + (d.y || 0), z + (d.z || 0)], ax: d.ax || "y", v: d.v };
  }
  if (p.k == "roof" && own(p, g).roof == "mill") return { f: () => {
    for (let i = 0; i < 4; i++) {
      off.makeRotationZ(i * Math.PI / 2);
      box(0, 0.1, 0, 0.08, 1.15, 0.05, P.nv);
      box(0.14, 0.35, 0, 0.28, 0.85, 0.03, P.cr);
    }
    off.identity();
    sph(0, 0, 0.05, 0.11, P.ye);
  }, p: [x, y + p.j * 1.4 - 0.15, z + 0.82], ax: "z", v: 0.7 };
};
var wires = (p, o) => {
  const c = p.c, x = c.x * CELL, z = c.z * CELL, b = (y0, y1, w2) => {
    const a = w2 / 2, v = [[-a, -a], [a, -a], [a, a], [-a, a]];
    for (let i = 0; i < 4; i++) {
      const [m, n] = v[i], [q, r] = v[(i + 1) % 4];
      o.push(x + m, y0, z + n, x + q, y0, z + r, x + m, y1, z + n, x + q, y1, z + r, x + m, y0, z + n, x + m, y1, z + n);
    }
  };
  if (p.k == "stair") {
    const f = (t, s, y2) => [x + c.dx * t + (c.dx ? 0 : s), y2, z + c.dz * t + (c.dz ? 0 : s)], A = c.a * LV, B = c.b * LV;
    for (const d of [0, -0.6]) {
      const k = [f(-1, -0.65, A + d), f(1, -0.65, B + d), f(1, 0.65, B + d), f(-1, 0.65, A + d)];
      for (let i = 0; i < 4; i++) o.push(...k[i], ...k[(i + 1) % 4]);
    }
    for (let i = 1; i < 8; i++) {
      const t = i / 4 - 1, y2 = A + (B - A) * i / 8;
      o.push(...f(t, -0.65, y2), ...f(t, 0.65, y2));
    }
    return;
  }
  const y = (c.h || 0) * LV;
  if (p.k == "floor") b(y - 1.5, y, 2);
  else if (p.k == "bridge") b(y - 0.4, y, 2);
  else if (p.k == "tower") b(y + p.j * 1.4, y + (p.j + 1) * 1.4, 1.5 - p.j * 0.1);
  else if (p.k == "roof") {
    const t = y + p.j * 1.4, a = 0.7;
    for (const [m, n] of [[-a, -a], [a, -a], [a, a], [-a, a]]) o.push(x + m, t, z + n, x, t + 1.1, z);
  } else if (p.k == "arch") b(y, y + 2.4, 1.6);
  else if (p.k != "tree") b(y, y + (p.k == "field" || p.k == "pool" ? 0.3 : 1.4), 1.4);
};
var S = { h: 0, b: [], k: [], x: [], p: [], e: [], v: [], f: [], o: [], l: {}, j: [], c: [], z: { till: 0, stock: {} }, T: 0, wx: "clear", hr: 9 };
var HT = '<svg width="18" height="18" viewBox="0 0 24 24"><path fill="#ff6f6a" d="M12 21L2.500 10.500 7 4l5 4 5-4 4.500 6.500z"/></svg>';
var CO = '<svg width="13" height="16" viewBox="0 0 20 24"><path fill="#ffd45e" d="M10 1l9 11-9 11-9-11z"/></svg>';
var hud = () => HUD();
var HUD = () => {
};
var cur = -1;
var one = { value: 1 };
var none = { value: 0 };
var mesh = (fn, pr = one, base = none, gh = none) => {
  bin = [];
  off.identity();
  dly = 0;
  fn();
  const m = new T.Mesh(mergeGeometries(bin), paint(pr, base, gh));
  bin.forEach((q) => q.dispose());
  bin = [];
  m.castShadow = m.receiveShadow = true;
  m.customDepthMaterial = depth(pr);
  m.frustumCulled = false;
  return m;
};
var fold = (l) => {
  const g = mergeGeometries(l.new_.map((m2) => m2.geometry)), m = new T.Mesh(g, paint(one, l.base, l.gh));
  m.castShadow = m.receiveShadow = true;
  m.customDepthMaterial = depth(one);
  m.frustumCulled = false;
  l.g.add(m);
  for (const q of l.new_) {
    wipe(q);
    l.g.remove(q);
  }
  l.new_ = [];
};
var wipe = (g) => g.traverse((o) => {
  if (o.geometry) {
    o.geometry.dispose();
    o.material.dispose();
    o.customDepthMaterial?.dispose();
  }
});
var right = new T.Vector3(1, 0, -1).normalize();
var upv = new T.Vector3(-1, 2, -1).normalize();
var STEP = LINK * CELL / Math.SQRT2;
var flat = (n) => {
  const p = spot(n);
  return (2 * p.y - p.x - p.z) / Math.sqrt(6);
};
var live = /* @__PURE__ */ new Map();
var addSpin = (l, p) => {
  const s = spins(p, l.g_);
  if (!s) return;
  const gh = { value: l.gh.value }, m = mesh(s.f, one, l.base, gh);
  m.position.set(...s.p);
  m.userData = { ...s, gh, by: p.by };
  m.scale.setScalar(p.fresh ? 0.01 : 1);
  l.g.add(m);
  l.spin.push(m);
};
var addCrop = (l, p, i) => {
  return;
  const c = p.c, q = { i, p, id: cropOf(p, l.g_), st: -1, g: new T.Group(), pop: 0, gh: { value: l.gh.value } };
  q.g.position.set(c.x * CELL, c.h * LV, c.z * CELL);
  l.g.add(q.g);
  l.crop.push(q);
};
var U1 = { stone: (x, y, z) => put(new T.IcosahedronGeometry(0.1), "#e4dccb", x, y + 0.08, z, [x * 9, z * 7, 0]), soil: (x, y, z) => put(new T.SphereGeometry(0.1, 10, 8), "#a0694a", x, y + 0.06, z, null, [1.1, 0.75, 1.1]), wood: (x, y, z) => put(new T.CylinderGeometry(0.055, 0.055, 0.34, 10), "#a2664a", x, y + 0.06, z, [1.57, 0, 0]), leaf: (x, y, z) => put(new T.SphereGeometry(0.09, 10, 8), "#5cb27a", x, y + 0.03, z, null, [1.3, 0.35, 0.8]), seed: (x, y, z) => {
  put(new T.SphereGeometry(0.085, 10, 8), "#f0dcae", x, y + 0.08, z, null, [1, 1.15, 0.9]);
}, sand: (x, y, z) => put(new T.ConeGeometry(0.12, 0.15, 12), "#ffe3ad", x, y + 0.075, z), ore: (x, y, z) => put(new T.IcosahedronGeometry(0.1), "#8c5f74", x, y + 0.08, z, [z * 9, x * 7, 0]), fert: (x, y, z) => {
  put(new T.CylinderGeometry(0.085, 0.1, 0.16, 10), "#7c9a5a", x, y + 0.08, z);
  sph(x, y + 0.18, z, 0.04, "#e9d9a0");
}, crop: (x, y, z) => {
  sph(x, y + 0.09, z, 0.09, "#f0604d");
  sph(x, y + 0.18, z, 0.035, "#3f9d6a");
}, brick: (x, y, z) => box(x, y, z, 0.2, 0.11, 0.13, "#d8664a"), plank: (x, y, z) => box(x, y, z, 0.13, 0.05, 0.44, "#e3b070"), step: (x, y, z) => {
  for (let i = 0; i < 3; i++) box(x, y, z - 0.07 + i * 0.07, 0.2, 0.06 + i * 0.05, 0.07, "#ffe9c4");
}, iron: (x, y, z) => box(x, y, z, 0.1, 0.08, 0.3, "#aebccd"), glass: (x, y, z) => box(x, y, z, 0.03, 0.22, 0.2, "#a9efe6"), part: (x, y, z) => {
  put(new T.CylinderGeometry(0.09, 0.09, 0.05, 8), "#f7c83c", x, y + 0.09, z, [1.57, 0, 0]);
  put(new T.CylinderGeometry(0.035, 0.035, 0.06, 8), P.nv, x, y + 0.09, z, [1.57, 0, 0]);
}, bread: (x, y, z) => sph(x, y + 0.07, z, 0.09, "#d98b45", [1.4, 0.75, 0.8]), snack: (x, y, z) => sph(x, y + 0.08, z, 0.075, "#f39ab0") };
var TOOL_ = { pick: () => {
  cyl(0, -0.16, 0, 0.018, 0.02, 0.62, "#6b3f36", 8);
  put(new T.TorusGeometry(0.2, 0.024, 6, 16, 1.7), "#d5dde2", 0, 0.3, 0, [0, 1.57, 0.72]);
}, shovel: () => {
  cyl(0, -0.16, 0, 0.016, 0.016, 0.6, "#6b3f36", 8);
  box(0, 0.4, 0, 0.13, 0.17, 0.025, "#d5dde2");
}, axe: () => {
  cyl(0, -0.16, 0, 0.017, 0.019, 0.56, "#6b3f36", 8);
  box(0, 0.28, 0.07, 0.03, 0.14, 0.14, "#d5dde2");
}, hammer: () => {
  cyl(0, -0.12, 0, 0.017, 0.019, 0.44, "#6b3f36", 8);
  box(0, 0.28, 0, 0.1, 0.1, 0.2, "#8c93ad");
}, stick: () => {
  cyl(0, -0.2, 0, 0.016, 0.016, 0.76, "#c98a52", 8);
}, saw: () => {
  box(0, -0.02, 0.12, 0.02, 0.12, 0.5, "#d5dde2");
  box(0, -0.02, -0.14, 0.05, 0.14, 0.08, "#6b3f36");
}, sack: () => {
  sph(0, 0.02, 0.06, 0.11, "#f0dcae", [1, 1.2, 1]);
  cyl(0, 0.12, 0.06, 0.05, 0.03, 0.06, "#c9a468", 10);
} };
var ANI = { pick: ["pick", 5, 1, "#e9e0cf", 1], shovel: ["shovel", 3.6, 0.7, "#a0694a", 1], dig: ["shovel", 3.6, 0.7, "#c9b79a", 1], chop: ["axe", 5, 1, "#e0a868", 1], saw: ["saw", 7, 0.18, "#ffe3b0"], hammer: ["hammer", 6.4, 0.9, "#ffe08a", 1], lay: ["hammer", 5, 0.7, "#e9e0cf", 1], post: ["hammer", 4.5, 0.8, "#ffe9c4", 1], hang: ["stick", 2.4, 0.25], mix: ["stick", 3.4, 0.35, "#8fae6a"], fire: ["stick", 2.4, 0.25, "#ffa24a"], sow: ["sack", 3, 0.5, "#f0dcae"], sprinkle: ["sack", 4, 0.6, "#7c9a5a"], reap: ["axe", 4.6, 0.7, "#7cc46a", 1] };
var bits = [];
var puff = (p, c, k = 3) => {
  if (bits.length > 70 || calm.matches) return;
  for (let i = 0; i < k; i++) {
    const m = new T.Mesh(puffG, new T.MeshBasicMaterial({ color: c }));
    m.position.set(...p);
    m.scale.setScalar(0.6 + Math.random() * 0.7);
    m.userData = { v: [(Math.random() - 0.5) * 1.4, 1.1 + Math.random() * 1.2, (Math.random() - 0.5) * 1.4], t: 0 };
    sc.add(m);
    bits.push(m);
  }
};
var puffG = new T.BoxGeometry(0.07, 0.07, 0.07);
var AC = /* @__PURE__ */ new Map();
var actor = (c) => {
  let a = AC.get(c.s);
  if (!a) {
    const gh = { value: 0 }, base = { value: 0 };
    a = { ch: c, s: c.s, gh, base, m: mesh(FR[c.s % 24][3], one, base, gh), g: new T.Group(), r: 0.78, ox: (c.s * 7 % 5 - 2) * 0.13, ld: "", tool: "", hit: 0, joy: 0 };
    a.g.add(a.m);
    sc.add(a.g);
    AC.set(c.s, a);
  }
  return a;
};
var gone_ = (a) => {
  wipe(a.g);
  sc.remove(a.g);
  AC.delete(a.s);
};
var yOf = (a, b, t) => {
  const A = wpos(a)[1], B = b ? wpos(b)[1] : A;
  if (!b) return A;
  if (b.t == "s") return t < 0.5 ? A : A + (B - A) * (t - 0.5) * 2;
  if (a.t == "s") return t > 0.5 ? B : A + (B - A) * t * 2;
  return A + (B - A) * t;
};
var people = (s, dt) => {
  const now = S.T;
  for (const a of [...AC.values()]) if (a.ch.n < 0 || a.s != a.ch.s) gone_(a);
  for (const c of S.c) {
    if (c.n < 0) continue;
    const st = c.st, at = cellOf(c.at);
    if (!at) continue;
    let A = at, B = null, f = 0, go_2 = 0;
    if (st?.o == "go" && st.p?.length > 1) {
      const L = st.p, W_2 = st.w, e = Math.max(0, Math.min(1, (now - st.t0) / (c.te - st.t0))) * W_2.at(-1);
      let i = 0;
      while (i < L.length - 2 && W_2[i + 1] <= e) i++;
      A = cellOf(L[i]);
      B = cellOf(L[i + 1]);
      f = Math.max(0, Math.min(1, (e - W_2[i]) / (W_2[i + 1] - W_2[i] || 1)));
      go_2 = st.rl[i] ? 2 : 1;
      if (!A || !B) continue;
    }
    const near = live.has(A.n);
    if (!near) {
      if (AC.has(c.s)) gone_(AC.get(c.s));
      continue;
    }
    const a = actor(c), l = live.get(A.n), pa = wpos(A), pb = B ? wpos(B) : pa, lane = A.t != "f" || B && B.t != "f" ? 0.3 : 1;
    let x = pa[0] + (pb[0] - pa[0]) * f, z = pa[2] + (pb[2] - pa[2]) * f, y = yOf(A, B, f), to = 0.78, rx = 0, rz = 0, sy = 1, dy = 0;
    const k = st?.k, an = ANI[k], F_ = st?.f && cellOf(st.f), ph = c.s * 1.7;
    a.go = go_2;
    if (go_2) {
      to = Math.atan2(pb[0] - pa[0], pb[2] - pa[2]);
      dy = Math.abs(Math.sin(s * 8 + ph)) * 0.035;
      rz = Math.sin(s * 8 + ph) * 0.03;
      if (sum(c.ld) > 2) rx = 0.1;
      const L_2 = go_2 == 2 ? 0 : a.ox * lane;
      x += Math.cos(to) * L_2;
      z -= Math.sin(to) * L_2;
      if (go_2 == 2) {
        dy = 0.22 + Math.abs(Math.sin(s * 13 + ph)) * 0.018;
        rz = 0;
        rx = 0;
      }
    } else {
      if (F_ && F_ != A) {
        const q = wpos(F_), e = Math.hypot(q[0] - x, q[2] - z) || 1;
        to = Math.atan2(q[0] - x, q[2] - z);
        const m = 0.42;
        x += (q[0] - x) / e * m + Math.cos(to) * a.ox;
        z += (q[2] - z) / e * m - Math.sin(to) * a.ox;
      } else {
        x += a.ox * 1.6;
        z += (c.s * 3 % 5 - 2) * 0.14;
      }
      if (an) {
        const w2 = Math.sin(s * an[1] + ph);
        rx = 0.1 + 0.13 * Math.max(0, w2) * (an[2] > 0.5 ? 1 : 0.4);
      } else if (k == "sleep") {
        sy = 0.94 + Math.sin(s * 1.5 + ph) * 0.01;
        rx = 0.2;
      } else if (k == "gather" || k == "leaf" || k == "stack" || k == "unload") {
        rx = 0.22 + 0.2 * Math.sin(s * 3 + ph);
      } else if (k == "pay") {
        rx = 0.14 * Math.abs(Math.sin(s * 3));
      } else if (k == "ask") {
        to = 0.78;
        dy = Math.abs(Math.sin(s * 4.4)) * 0.09;
        rz = Math.sin(s * 4.4) * 0.09;
      } else if (k == "look" || k == "think") {
        to = 0.78 + Math.sin(s * 0.9 + ph) * 1.1;
      } else if (k == "queue") {
        rz = Math.sin(s * 2 + ph) * 0.03;
      }
    }
    if (c.joy) {
      a.joy = s + 1.4;
      c.joy = 0;
    }
    if (a.joy > s) dy += Math.abs(Math.sin(s * 6)) * 0.13;
    if (calm.matches) {
      dy = rz = 0;
    }
    turn(a, to, dt * 8);
    a.p = [x, y, z];
    a.g.visible = !a.held && !lag;
    a.g.position.set(x, y + dy, z);
    a.g.rotation.order = "YXZ";
    a.g.rotation.set(rx, a.r, rz);
    a.g.scale.set(0.98 * (c.y ? 0.62 : 1), 0.98 * sy * (c.y ? 0.62 : 1), 0.98 * (c.y ? 0.62 : 1));
    a.base.value += (spot(A.n).y - a.base.value) * Math.min(1, a.seen ? dt * 2 : 1);
    a.seen = 1;
    a.gh.value = !sel || wire ? l.gh.value : c == sel ? 0 : l.gh.value;
    const cart = go_2 == 2 ? 2 : go_2 && (st.cart || sum(c.ld) > 6) || sum(c.ld) > 6 ? 1 : 0, sig = JSON.stringify(c.ld) + cart;
    if (sig != a.ld) {
      a.ld = sig;
      if (a.lm) {
        wipe(a.lm);
        a.g.remove(a.lm);
        a.lm = null;
      }
      if (cart) {
        a.lm = mesh(() => {
          const z2 = cart == 2 ? 0 : 0.62, y2 = cart == 2 ? -0.2 : 0.02;
          box(0, y2 + 0.14, z2, 0.5, 0.05, 0.72, "#7a4a3a");
          for (const e of [-1, 1]) {
            box(e * 0.25, y2 + 0.17, z2, 0.04, 0.2, 0.76, P.co);
            box(0, y2 + 0.17, z2 + e * 0.37, 0.5, 0.2, 0.04, P.co);
            for (const w2 of [-0.22, 0.22]) put(new T.CylinderGeometry(0.1, 0.1, 0.05, 14), P.nv, e * 0.27, y2 + 0.1, z2 + w2, [0, 0, 1.57]);
          }
          if (cart == 1) for (const e of [-1, 1]) bar([e * 0.2, y2 + 0.32, z2 - 0.38], [e * 0.13, 0.62, 0.16], 0.03, 0.03, "#6b3f36");
          let i = 0;
          for (const g in c.ld) for (let q = 0; q < c.ld[g]; q++, i++) {
            if (cart == 2 && i > 7) break;
            U1[g]?.((i % 3 - 1) * 0.15, y2 + 0.2 + Math.floor(i / 6) * 0.15, z2 + (cart == 2 ? 0.24 - Math.floor(i / 3) % 2 * 0.5 : (Math.floor(i / 3) % 2 - 0.5) * 0.3));
          }
        }, one, a.base, a.gh);
        a.g.add(a.lm);
      } else if (sum(c.ld)) {
        a.lm = mesh(() => {
          box(0, 0.44, -0.2, 0.34, 0.03, 0.24, "#6b3f36");
          for (const e of [-1, 1]) cyl(e * 0.15, 0.44, -0.1, 0.012, 0.012, 0.42, "#6b3f36", 6);
          let i = 0;
          for (const g in c.ld) for (let q = 0; q < c.ld[g]; q++, i++) U1[g]?.((i % 2 - 0.5) * 0.17, 0.47 + Math.floor(i / 2) * 0.15, -0.21);
        }, one, a.base, a.gh);
        a.g.add(a.lm);
      }
    }
    const tn = an && !go_2 ? an[0] : "";
    if (tn != a.tool) {
      a.tool = tn;
      if (a.tm) {
        wipe(a.tm);
        a.g.remove(a.tm);
        a.tm = null;
      }
      if (tn) {
        a.tm = mesh(TOOL_[tn], one, a.base, a.gh);
        a.tm.position.set(0.2, 0.62, 0.13);
        a.g.add(a.tm);
      }
    }
    if (a.tm) {
      const w2 = Math.sin(s * an[1] + ph);
      a.tm.rotation.x = tn == "saw" ? 0 : tn == "sack" ? 0.5 + w2 * an[2] : -0.35 + an[2] * (w2 + 0.6);
      if (tn == "saw") a.tm.position.z = 0.13 + w2 * 0.12;
      const h = w2 > 0.9;
      if (h && !a.hit && an[3] && !lag && a.g.visible) puff([x + Math.sin(a.r) * 0.5, y + (k == "fire" ? 0.5 : 0.12), z + Math.cos(a.r) * 0.5], an[3], an[4] ? 3 : 2);
      a.hit = h;
    }
  }
  for (let i = bits.length; i--; ) {
    const m = bits[i], u = m.userData;
    u.t += dt;
    u.v[1] -= dt * 5;
    m.position.x += u.v[0] * dt;
    m.position.y += u.v[1] * dt;
    m.position.z += u.v[2] * dt;
    if (u.t > 0.7) {
      sc.remove(m);
      m.material.dispose();
      bits.splice(i, 1);
    }
  }
  WIPS(dt);
};
var lag = 0;
onBuilt = (n, p) => {
  const l = live.get(n);
  if (!l || !p) return;
  const m = mesh(() => cast(p, l.g_, n), one, l.base, l.gh);
  l.g.add(m);
  p.fresh = 1;
  addSpin(l, p);
  l.new_.push(m);
  if (l.new_.length > 11) fold(l);
};
var WIPS = () => {
};
var bar = (a, b, w2, h, c) => {
  const A = new T.Vector3(...a), B = new T.Vector3(...b), d = B.clone().sub(A), L = d.length();
  if (L < 0.01) return;
  const g = new T.BoxGeometry(w2, h, L);
  d.normalize();
  const Z = new T.Vector3(0, 0, 1);
  if (d.z < -0.999) d.set(0, 0, 1);
  g.applyQuaternion(new T.Quaternion().setFromUnitVectors(Z, d));
  put(g, c, (A.x + B.x) / 2, (A.y + B.y) / 2 + h / 2, (A.z + B.z) / 2);
};
var farmTick = () => {
};
var glowT = (() => {
  const c = document.createElement("canvas");
  c.width = c.height = 64;
  const x = c.getContext("2d"), g = x.createRadialGradient(32, 32, 1, 32, 32, 32);
  g.addColorStop(0, "rgba(255,246,214,1)");
  g.addColorStop(0.16, "rgba(255,226,150,.85)");
  g.addColorStop(0.45, "rgba(255,196,110,.25)");
  g.addColorStop(1, "rgba(255,190,100,0)");
  x.fillStyle = g;
  x.fillRect(0, 0, 64, 64);
  return new T.CanvasTexture(c);
})();
var glowM = new T.SpriteMaterial({ map: glowT, transparent: true, depthWrite: false, blending: T.AdditiveBlending, opacity: 0 });
var lamps = (l, keys) => {
  if (l.lg) l.g.remove(l.lg);
  l.lg = new T.Group();
  const o = spot(l.n);
  for (const k of keys) {
    const c = cellOf(k);
    if (!c) continue;
    const p = wpos(c), q = new T.Sprite(glowM);
    if (c.t == "x") {
      q.position.set(p[0] - o.x + 0.55, p[1] - o.y + 0.75, p[2] - o.z + 0.55);
      q.scale.setScalar(2.6);
    } else {
      q.position.set(p[0] - o.x - 0.8, p[1] - o.y + 1.6, p[2] - o.z - 0.8);
      q.scale.setScalar(1.15);
    }
    l.lg.add(q);
  }
  l.g.add(l.lg);
};
var grow = (n, anim) => {
  const P_ = plan(n), p = spot(n), l = { n, g: new T.Group(), g_: P_.g, base: { value: p.y }, gh: { value: sel || look ? 0.5 : 0 }, spin: [], rise: [], new_: [], crop: [], good: [] };
  l.g.position.set(p.x, p.y, p.z);
  sc.add(l.g);
  live.set(n, l);
  const L = P_.L.slice(0, S.b[n]);
  l.g.add(mesh(() => L.forEach((q) => cast(q, P_.g, n)), one, l.base, l.gh));
  L.forEach((q, i) => {
    addSpin(l, q);
    addCrop(l, q, i);
  });
  if (n) {
    const q = spot(n - 1), h = new T.Group();
    h.position.set(q.x - p.x, q.y - p.y, q.z - p.z);
    l.g.add(h);
    P_.road.forEach((e, i) => {
      if (anim) {
        const pr = { value: 0 };
        h.add(mesh(() => cast(e, P_.g, n), pr, l.base, l.gh));
        l.rise.push({ pr, w: i * 0.28 });
      }
    });
    if (!anim) h.add(mesh(() => P_.road.forEach((e) => cast(e, P_.g, n)), one, l.base, l.gh));
  }
};
var drop = (n) => {
  const l = live.get(n);
  wipe(l.g);
  sc.remove(l.g);
  live.delete(n);
};
var reach = (n) => {
  const q = plan(n);
  if (q.rn != q.L.length) {
    q.rn = q.L.length;
    q.rs = new Set(q.L.map((p) => p.c).filter((c) => c.t != "x"));
    if (q.gate) q.rs.add(q.gate);
  }
  return q.rs;
};
var turn = (a, to, k) => {
  let q = to - a.r;
  q = Math.atan2(Math.sin(q), Math.cos(q));
  a.r += q * Math.min(1, k);
};
var onView = (v) => v[0] > 10 && v[0] < W2 - 10 && v[1] > 60 && v[1] < H - 60 ? v : null;
var scr = (x, y, z) => onView(pj(new T.Vector3(x, y, z)));
var spotOf = (p) => {
  if (p == "till" || p == "out") {
    const c = zp(p == "till" ? "shop" : "market").c;
    if (!live.has(0)) return null;
    const q = wpos(c);
    return scr(q[0], q[1] + 1, q[2]);
  }
  if (p[0] == "b") return cur == p[1] ? purse() : null;
  const a = AC.get(p[2]);
  return a?.p && a.g.visible ? scr(a.p[0], a.p[1] + 1.4, a.p[2]) : null;
};
var purse = () => {
  const r = $("bk").getBoundingClientRect();
  return [r.x + 6, r.y + 12];
};
var heart = (a, b, ms, end2, delay = 0, H_ = HT) => {
  const d = document.createElement("div");
  d.className = "fly";
  d.innerHTML = H_;
  d.style.opacity = 0;
  document.body.append(d);
  const t = (p, k) => `translate(${p[0] - 8}px,${p[1] - 8}px) scale(${k})`, m = [(a[0] + b[0]) / 2, Math.min(a[1], b[1]) - 34];
  d.animate([{ transform: t(a, 0.6), opacity: 1 }, { transform: t(m, 1.2), opacity: 1, offset: 0.45 }, { transform: t(b, 0.8), opacity: 1 }], { duration: ms, delay, easing: "ease-in-out" }).onfinish = () => {
    d.remove();
    end2 && end2();
  };
};
var tag = (x, p) => {
  if (calm.matches || !p) return;
  const d = document.createElement("div");
  d.className = "fly tag";
  d.innerHTML = CO + x;
  document.body.append(d);
  d.animate([{ transform: `translate(${p[0] - 18}px,${p[1] - 20}px)`, opacity: 1 }, { transform: `translate(${p[0] - 18}px,${p[1] - 56}px)`, opacity: 0 }], { duration: 1400, easing: "ease-out" }).onfinish = () => d.remove();
};
var flying = 0;
fx = (a, b, x) => {
  if (lag || calm.matches || wire || document.hidden || flying > 5 || wf > 0.1 || cur < 0) return;
  const p = spotOf(a), q = spotOf(b);
  if (p && q && x > 1) {
    flying++;
    heart(p, q, 700, () => {
      flying--;
      if (b[0] == "m") tag("+" + x, spotOf(b));
    }, 0, CO);
  } else if (q && x > 1 && b[0] == "m") tag("+" + x, q);
};
var wire = 0;
var wf = 0;
var hov = -1;
var wl = /* @__PURE__ */ new Map();
var W_ = () => new T.LineBasicMaterial({ color: "#22284e", transparent: true, opacity: 0, depthTest: false });
var lineUp = () => {
  for (const m of wl.values()) {
    m.geometry.dispose();
    m.material.dispose();
    sc.remove(m);
  }
  wl.clear();
  for (let n = 0; n < S.b.length; n++) {
    const o = [], p = spot(n);
    if (n < S.b.length) plan(n).L.forEach((q) => wires(q, o));
    else {
      const v = (w2, a, b, x = 0, z = 0) => {
        const e = new T.EdgesGeometry(new T.BoxGeometry(w2, b - a, w2)).attributes.position.array;
        for (let i = 0; i < e.length; i += 3) o.push(e[i] + x, e[i + 1] + (a + b) / 2, e[i + 2] + z);
      };
      v(8, -1.6, 0);
      v(3, 0, 4, -2, -2);
    }
    const r = [];
    if (n && n < S.b.length) {
      plan(n).road.forEach((q2) => wires(q2, r));
      const q = spot(n - 1);
      for (let i = 0; i < r.length; i += 3) o.push(r[i] + q.x - p.x, r[i + 1] + q.y - p.y, r[i + 2] + q.z - p.z);
    }
    const g = new T.BufferGeometry();
    g.setAttribute("position", new T.Float32BufferAttribute(o, 3));
    const m = new T.LineSegments(g, W_());
    m.position.set(p.x, p.y, p.z);
    m.renderOrder = 9;
    m.frustumCulled = false;
    sc.add(m);
    wl.set(n, m);
  }
};
var NIGHT = [{ a: "#23b096", b: "#12777f", c: "#0c3d58", s: "#14285a" }, { a: "#6f74d2", b: "#3a3f9c", c: "#1f1f5e", s: "#1c1650" }, { a: "#c2688f", b: "#6b3b86", c: "#2b2160", s: "#231a55" }];
var nightOf = () => {
  const h = S.hr, k = T.MathUtils.smoothstep;
  return h < 12 ? 1 - k(h, 4.6, 6.6) : k(h, 18.4, 20.6);
};
var duskOf = () => Math.max(0, 1 - Math.abs(S.hr - 18.9) / 1.3) + Math.max(0, 1 - Math.abs(S.hr - 6));
var WX = { rain: 0, snow: 0, fog: 0, cloud: 0, set: 0 };
var inkT = 0;
var lum = (c) => 0.3 * c.r + 0.59 * c.g + 0.11 * c.b;
var hex = (c) => "#" + c.getHexString();
var sky_ = (n, dt, s) => {
  const w2 = S.wx, k = WX.set ? 1 - Math.exp(-dt * 0.6) : 1;
  WX.set = 1;
  for (const q2 of ["rain", "snow", "fog", "cloud"]) WX[q2] += ((w2 == q2 ? 1 : 0) - WX[q2]) * k;
  const N = nightOf(Date.now()), D = duskOf(Date.now()), q = NIGHT[n % 3], g = Math.max(WX.rain, WX.cloud * 0.55, WX.snow * 0.7);
  for (const [u, m, wet, du] of [["sa", "a", "#b4cedd", "#ffd3a8"], ["sb", "b", "#7199b8", "#f0836a"], ["sc", "c", "#46708f", "#8a4a84"], ["sh", "s", "#35527a", "#4a2f70"]]) {
    const c = U[u].value;
    c.lerp(K.set(wet), g * 0.82);
    c.lerp(K.set(du), Math.min(1, D) * 0.55 * (1 - g * 0.6));
    c.lerp(K.set(q[m]), N * 0.92);
  }
  U.nt.value = N;
  U.fg.value = WX.fog;
  U.rain.value = WX.rain;
  U.snow.value = WX.snow;
  U.ti.value = s % 600;
  if (s > inkT) {
    inkT = s + 0.25;
    const st = document.documentElement.style, dark = "#2b2350", lite = "#fffaf0";
    st.setProperty("--sa", hex(U.sa.value));
    st.setProperty("--sc", hex(U.sc.value));
    st.setProperty("--ink", lum(U.sa.value) > 0.6 ? dark : lite);
    st.setProperty("--ink2", lum(U.sc.value) > 0.56 ? dark : lite);
    inkC = lum(U.sb.value) > 0.58 ? dark : lite;
    st.setProperty("--inkm", inkC);
  }
};
var inkC = "#fffaf0";
{
  const m = new T.Mesh(new T.PlaneGeometry(2, 2), new T.ShaderMaterial({ uniforms: U, transparent: true, depthTest: false, depthWrite: false, vertexShader: "void main(){gl_Position=vec4(position.xy,0.,1.);}", fragmentShader: `uniform vec2 res;uniform float ti,rain,snow;float h2(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5);}
void main(){vec2 p=gl_FragCoord.xy/res.y;float a=0.;if(rain>.01)for(int i=0;i<3;i++){float f=float(i);vec2 q=p*vec2(34.+f*16.,3.6+f);q.x+=q.y*1.1+f*7.;q.y+=ti*(5.+f*1.6);vec2 d=floor(q),e=fract(q);a+=rain*(.42-f*.09)*step(.8,h2(d+f*31.))*smoothstep(.07,.02,abs(e.x-.5))*smoothstep(0.,.3,e.y)*smoothstep(1.,.75,e.y);}
 if(snow>.01)for(int i=0;i<3;i++){float f=float(i);vec2 q=p*(9.+f*6.);q.y+=ti*(.7+f*.35);q.x+=sin(ti*.4+f*2.+q.y*.6)*.35;vec2 d=floor(q),e=fract(q)-.5;float r=h2(d+f*17.);a+=snow*(.9-f*.18)*step(.62,r)*smoothstep(.09-.01*f,.03,length(e-vec2(r-.8,fract(r*37.)-.5)*.7));}
 gl_FragColor=vec4(1.,.99,.96,min(a,.9));}` }));
  m.frustumCulled = false;
  m.renderOrder = 30;
  sc.add(m);
}
var rings = new T.Group();
for (const [r, o] of [[0.62, 0.95], [0.98, 0.6], [1.36, 0.3]]) {
  const g = new T.BufferGeometry();
  g.setAttribute("position", new T.Float32BufferAttribute([-r, 0, -r, r, 0, -r, r, 0, r, -r, 0, r], 3));
  const m = new T.LineLoop(g, new T.LineBasicMaterial({ color: "#fffaf0", transparent: true, opacity: o, depthTest: false }));
  m.renderOrder = 8;
  m.userData.r = o;
  rings.add(m);
}
rings.visible = false;
sc.add(rings);
var ringAt = (s) => {
  const a = sel && !wire && AC.get(sel.s);
  rings.visible = !!(a && a.p && a.g.visible);
  if (!rings.visible) return;
  rings.position.set(a.p[0], a.p[1] + 0.05, a.p[2]);
  rings.children.forEach((m, i) => m.scale.setScalar(calm.matches ? 1 : 1 + Math.sin(s * 1.6 - i * 0.7) * 0.04));
};
var X = 0;
var V = 0;
var Y = 0;
var VY = 0;
var hand = -9;
var goal = null;
var W2 = 1;
var H = 1;
var zoom = 1;
var lastT = 0;
var mk = [];
var PX = () => W2 > H ? 27 : 28;
var WPX = () => {
  const c = Math.min(S.b.length + 1, W2 > H ? 6 : 3.5);
  return Math.max(PX() * 1.25, (c * STEP + 7) * H / W2, top_y + 42);
};
var size = () => {
  W2 = innerWidth;
  H = innerHeight;
  rn.setPixelRatio(Math.min(devicePixelRatio, 2));
  rn.setSize(W2, H, false);
  rn.getDrawingBufferSize(U.res.value);
};
var up_ = (c) => ((c.h || 0) * LV * 2 - (c.x + c.z) * CELL) / Math.sqrt(6);
var peak = (n) => {
  if (n < 0 || n >= S.b.length) return 0;
  let m = 0;
  const L = plan(n).L;
  for (let i = 0; i < S.b[n]; i++) m = Math.max(m, up_(L[i].c) + (L[i].k == "roof" ? L[i].j + 1 : 0));
  return m;
};
var mixSky0 = () => {
  const a = SKY[0];
  for (const [u, k] of [["sa", "a"], ["sb", "b"], ["sc", "c"], ["sh", "s"]]) U[u].value.set(a[k]);
};
var last = () => S.b.length - 1;
var mixSky = (x) => {
  const n = Math.max(0, Math.floor(x)), f = T.MathUtils.smoothstep(x - n, 0.15, 0.85), a = SKY[spot(n).k], b = SKY[spot(n + 1).k];
  for (const [u, k] of [["sa", "a"], ["sb", "b"], ["sc", "c"], ["sh", "s"]]) U[u].value.set(a[k]).lerp(K.set(b[k]), f);
  return f > 0.5 ? b.ink : a.ink;
};
var sel = null;
var look = 0;
var bag = 0;
var hiM = null;
var hiK = "";
var say = () => HUD();
var view = (c) => {
  sel = c;
  if (c) {
    look = 0;
    bag = 0;
    hand = lastT - 9;
    tray();
  }
  tell();
  lab();
  for (const i of ["pu", "hb", "name"]) $(i).style.visibility = c ? "hidden" : "";
  $("vb").className = "veil" + (c || look ? " up" : "");
  if (!c) say();
  $("lk").lastChild.textContent = c || look ? "돌아가기" : "소식";
};
var tell = () => TELL();
var TELL = () => {
};
var setLook = (v) => {
  look = v;
  $("look").className = v ? "on" : "";
  view(null);
  if (v) NEWS();
};
var NEWS = () => {
};
var glow = () => {
  const l = sel && live.get(sel.n), L = l && plan(l.n).L, k = l ? sel.s + ":" + l.n + ":" + L.length : "";
  if (k == hiK && (!k || hiM?.parent)) return;
  hiK = k;
  if (hiM) {
    wipe(hiM);
    hiM.parent?.remove(hiM);
    hiM = null;
  }
  if (!l) return;
  const own2 = L.filter((p) => p.by == sel.s);
  if (!own2.length) return;
  hiM = mesh(() => own2.forEach((p) => cast(p, l.g_, l.n)), one, l.base, none);
  hiM.castShadow = false;
  hiM.material.polygonOffset = true;
  hiM.material.polygonOffsetFactor = -1;
  hiM.material.polygonOffsetUnits = -2;
  l.g.add(hiM);
};
var labs = [];
var lab = () => TICKER();
var TICKER = () => {
};
var zs = 1;
var labT = 0;
var place = () => {
  if (lastT > labT) {
    labT = lastT + (sel || look ? 1.5 : 2.5);
    lab();
    if (sel) tell();
    hud();
  }
  const used = [];
  for (const q of labs) {
    const p = q.at();
    if (!p || wf > 0.1) {
      q.b.style.visibility = "hidden";
      continue;
    }
    let [x, y] = pj(new T.Vector3(...p));
    const w2 = q.b.offsetWidth, h = q.b.offsetHeight, hit = used.some((u) => Math.abs(u[0] - x) < (u[2] + w2) / 2 && Math.abs(u[1] - y) < (u[3] + h) / 2 + 2), top = 100, low = H - (sel ? $("mon2").offsetHeight + 120 : look ? 270 : 110), off2 = x < 20 || x > W2 - 20 || y < top || y > low;
    q.b.style.visibility = hit || off2 ? "hidden" : "";
    if (!hit && !off2) used.push([x, y, w2, h]);
    x = Math.max(w2 / 2 + 6, Math.min(W2 - w2 / 2 - 6, x));
    q.b.style.transform = `translate(${x - w2 / 2}px,${y - h / 2}px)`;
  }
};
var marks = () => {
  const o = $("ov");
  o.innerHTML = "";
  mk = [];
  const add = (n, h, fn) => {
    const b = document.createElement("button");
    b.innerHTML = h;
    b.onclick = fn;
    b.onpointerenter = () => hov = n;
    b.onpointerleave = () => hov = -1;
    o.append(b);
    mk.push([b, n]);
  };
  if (wire) for (let n = 0; n < S.b.length; n++) add(n, `<b>${regN(n).n}</b>${here(n).length}명`, () => enter(n));
};
var enter = (n) => {
  goal = n;
  setWire(0);
};
var setWire = (v) => {
  wire = v;
  hov = -1;
  if (v) {
    look = 0;
    $("look").className = "";
    view(null);
    bag = 0;
    lineUp();
  }
  $("mp").setAttribute("aria-pressed", !!v);
  marks();
  tray();
  say();
  lab();
};
var top_y = 0;
var pj = (v) => {
  const p = v.clone().project(cam);
  return [(p.x + 1) * W2 / 2, (1 - p.y) * H / 2];
};
var wp = (n, x, y, z) => {
  const p = spot(n);
  return new T.Vector3(p.x + x, p.y + y, p.z + z);
};
var BEAT = () => {
};
var LIT = () => {
};
var frame = (now) => {
  if (!S.b.length) {
    mixSky0();
    rn.render(sc, cam);
    return;
  }
  const s = now / 1e3, dt = Math.min(0.05, s - lastT || 0.016);
  lastT = s;
  BEAT(s);
  wf = calm.matches ? wire : wf + (wire - wf) * (1 - Math.exp(-dt * 5));
  if (Math.abs(wire - wf) < 2e-3) wf = wire;
  zs += ((sel && !wire ? 0.7 : 1) - zs) * (calm.matches ? 1 : 1 - Math.exp(-dt * 2.5));
  const px = T.MathUtils.lerp(PX() / zoom * zs, WPX(), wf), vw = px * W2 / H, end_ = last() + 0.3;
  if (goal != null) {
    const d = goal - X;
    X += calm.matches ? d : d * (1 - Math.exp(-dt * 4));
    if (Math.abs(d) < 2e-3) {
      X = goal;
      goal = null;
    }
  } else if (!drag) {
    X += V * dt;
    V *= Math.exp(-dt * 3);
    if (Math.abs(V) < 0.02) V = 0;
    if (X < 0) X -= X * Math.min(1, dt * 10);
    if (X > end_) X += (end_ - X) * Math.min(1, dt * 10);
  }
  const half = vw / 2 / STEP, mid = S.b.length / 2, mx = S.b.length * STEP + 14 < vw ? mid : Math.min(Math.max(X, half - 0.65), S.b.length + 0.65 - half), x = T.MathUtils.lerp(X, mx, wf);
  const n0 = Math.max(0, Math.floor(x - half - 0.9)), n1 = Math.min(last(), Math.ceil(x + half + 0.9));
  let made = 0;
  for (let n2 = n0; n2 <= n1 && !made; n2++) if (!live.has(n2)) {
    grow(n2);
    LIT(n2);
    made = 1;
    if (n2 == cur) say();
  }
  for (const n2 of [...live.keys()]) if (n2 < n0 - 1 || n2 > n1 + 1) drop(n2);
  for (const l of live.values()) {
    for (const m2 of l.spin) {
      if (!calm.matches) m2.rotation[m2.userData.ax] = s * m2.userData.v;
      if (m2.scale.x < 1) m2.scale.setScalar(Math.min(1, m2.scale.x + dt * 2));
    }
    const g2 = wf * (l.n == hov ? 0 : l.n == Math.round(X) && hov < 0 ? 0.12 : 0.8);
    const G = sel || look ? Math.max(g2, sel ? cellOf(sel.at)?.n == sel.n && !sel.st?.p?.some((k) => +k.split(",")[0] != sel.n) ? 0.42 : 0 : 0.5) : g2;
    for (const m2 of l.spin) m2.userData.gh.value = sel && m2.userData.by == sel.s ? wf * 0.8 : l.gh.value;
    for (const q of l.crop) q.gh.value = sel && q.p.by == sel.s ? wf * 0.8 : l.gh.value;
    l.gh.value += (G - l.gh.value) * Math.min(1, dt * 9);
  }
  people(s, dt);
  for (const l of live.values()) for (const r of l.rise) {
    r.w -= dt;
    if (r.w < 0 && r.pr.value < 1) r.pr.value = Math.min(1, r.pr.value + dt / 1.2);
  }
  farmTick(s, dt);
  carryMove(dt);
  glow();
  for (const [n2, m2] of wl) {
    m2.material.opacity = wf * (n2 == hov ? 1 : 0.8);
    m2.material.color.set(inkC);
  }
  ;
  if (!wire && wf < 0.01 && wl.size) {
    for (const m2 of wl.values()) {
      m2.geometry.dispose();
      m2.material.dispose();
      sc.remove(m2);
    }
    wl.clear();
  }
  const pk = T.MathUtils.lerp(peak(Math.floor(X)), peak(Math.floor(X) + 1), X - Math.floor(X)), yM = Math.max(0, pk - px * 0.24);
  if (wire) top_y = Math.max(...S.b.map((_, n2) => peak(n2)));
  else if (wf < 0.01) top_y = 0;
  if (!drag) {
    Y += VY * dt;
    VY *= Math.exp(-dt * 3);
    const sa = sel && AC.get(sel.s);
    if (sel && s - hand > 1.5 && !wire && !carry) {
      const p = sa?.p || wpos(cellOf(sel.at)), v = new T.Vector3(...p);
      goal = null;
      const k = calm.matches ? 1 : 1 - Math.exp(-dt * 2.2);
      X += (Math.max(0, Math.min(last() + 0.4, v.dot(right) / STEP)) - X) * k;
      const n2 = Math.max(0, Math.floor(X)), f2 = X - n2, e2 = f2 * f2 * (3 - 2 * f2);
      Y += (v.dot(upv) - px * 0.1 - T.MathUtils.lerp(flat(n2), flat(n2 + 1), e2) * (W2 > H ? 0.62 : 0.92) - (W2 > H ? 2 : 1) - Y) * k;
    } else if (s - hand > 5 && !wire && !carry && !sel) {
      const b = here(cur).find((c2) => c2.st?.b) || null, q0 = b && cellOf(b.at);
      if (q0 && q0.n == cur) {
        const q = Math.max(0, Math.min(yM, up_({ ...q0, h: hy(q0) }) - px * 0.02));
        Y += (q - Y) * (calm.matches ? 1 : 1 - Math.exp(-dt * 0.7));
      }
    }
  }
  Y = Math.max(sel ? -5 : 0, Math.min(sel ? yM + px * 0.2 : yM, Y));
  const n = Math.max(0, Math.floor(x)), f = x - n, e = f * f * (3 - 2 * f), u = T.MathUtils.lerp(T.MathUtils.lerp(flat(n), flat(n + 1), e) * (W2 > H ? 0.62 : 0.92) + (W2 > H ? 2 : 1) + Y, (flat(0) + flat(1)) / 2 + 1 + top_y * 0.5 - 8, wf), c = new T.Vector3().addScaledVector(right, x * STEP).addScaledVector(upv, u);
  cam.left = -vw / 2;
  cam.right = vw / 2;
  cam.top = px / 2;
  cam.bottom = -px / 2;
  cam.position.copy(c).add(new T.Vector3(90, 90, 90));
  cam.lookAt(c);
  cam.updateProjectionMatrix();
  cam.updateMatrixWorld();
  const g = spot(Math.max(0, Math.round(x))), z = Math.max(1, px / 26);
  Object.assign(sun.shadow.camera, { left: -22 * z, right: 22 * z, top: 22 * z, bottom: -22 * z });
  sun.shadow.camera.updateProjectionMatrix();
  const yb = Math.min(Y, 60) / 2.94 * CELL, yh = yb * LV / CELL;
  sun.target.position.set(g.x - yb, yh, g.z - yb);
  sun.position.set(g.x - 22 - yb, 61 + yh, g.z + 26 - yb);
  U.sx.value = x * STEP / PX();
  mixSky(x);
  sky_(Math.max(0, Math.min(last(), Math.round(x))), dt, s);
  const m = Math.max(0, Math.round(X));
  if (m != cur) {
    cur = m;
    if (sel && 0) view(null);
    say();
  }
  for (const [b, n2] of mk) {
    const v = wp(n2, 0, wire ? -3.4 : 0, 0);
    if (wire) {
      v.addScaledVector(right, 0).addScaledVector(upv, -3.2);
    }
    const [a, d] = pj(v);
    const w2 = b.offsetWidth, h = b.offsetHeight;
    b.style.transform = `translate(${a - w2 / 2}px,${d - h / 2}px)`;
    b.style.visibility = !wire && wf > 0.1 || wire && wf < 0.6 ? "hidden" : "";
  }
  place();
  ringAt(s);
  glowM.opacity = U.nt.value * (sel ? 0.45 : 0.95);
  rn.render(sc, cam);
};
var shut = () => {
  $("page").className = "";
  $("page").innerHTML = "";
};
$("mp").onclick = () => setWire(wire ? 0 : 1);
$("bg").onclick = () => {
  if (wire) setWire(0);
  if (sel || look) setLook(0);
  bag = bag ? 0 : 1;
  tray();
};
$("lk").onclick = () => {
  if (wire) setWire(0);
  if (bag) {
    bag = 0;
    tray();
  }
  setLook(sel || look ? 0 : 1);
};
var pics = [];
var portraits = () => {
  const N = 144, rt = new T.WebGLRenderTarget(N, N, { samples: 4 }), q = new T.Scene(), l = new T.DirectionalLight("#fff", Math.PI), cm = new T.OrthographicCamera(-0.82, 0.82, 0.82, -0.82, 0.1, 20);
  l.position.set(-2, 5, 3);
  cm.position.set(2.2, 2.2, 5);
  cm.lookAt(0, 0.74, 0);
  q.add(l);
  const cv = document.createElement("canvas"), x = cv.getContext("2d"), px = new Uint8Array(N * N * 4);
  cv.width = cv.height = N;
  mixSky0();
  const res = U.res.value.clone();
  U.res.value.set(N, N);
  rn.setClearColor(0, 0);
  FR.forEach((f, s) => {
    const m = mesh(f[3], one, { value: -3.2 });
    q.add(m);
    rn.setRenderTarget(rt);
    rn.clear();
    rn.render(q, cm);
    rn.readRenderTargetPixels(rt, 0, 0, N, N, px);
    const im = x.createImageData(N, N);
    for (let y = 0; y < N; y++) im.data.set(px.subarray(y * N * 4, (y + 1) * N * 4), (N - 1 - y) * N * 4);
    x.putImageData(im, 0, 0);
    pics[s] = cv.toDataURL();
    q.remove(m);
    wipe(m);
  });
  rn.setRenderTarget(null);
  rt.dispose();
  U.res.value.copy(res);
};
var tray = () => TRAY();
var TRAY = () => {
};
var carry = null;
var under = (e) => {
  let d = 80, o = null;
  for (const l of live.values()) for (const c of reach(l.n)) {
    if (c.t != "f" || l.n && c == plan(l.n).gate) continue;
    const [x, y] = pj(wp(l.n, c.x * CELL, c.h * LV, c.z * CELL)), q = Math.hypot(x - e.clientX, (y - e.clientY) * 1.2);
    if (q < d) {
      d = q;
      o = { n: l.n, c };
    }
  }
  return o;
};
var hold_ = (e) => {
  carry.x = e.clientX;
  carry.y = e.clientY;
  carry.e = e;
  const g = $("gh");
  g.style.transform = `translate(${e.clientX - 44}px,${e.clientY - 100}px)`;
  carry.o = under(e);
  const low = e.clientY > H - 140 && carry.a;
  g.lastChild.textContent = low ? "가방으로" : carry.o ? regN(carry.o.n).n : FR[carry.c.s][0];
};
var carryMove = (dt) => {
  if (!carry) return;
  const m = 40;
  if (!carry.free) {
    if (carry.x > 70 && carry.x < W2 - 70 && carry.y < H - 170 && carry.y > 110) carry.free = 1;
    return;
  }
  const v = carry.x < m ? -1 : carry.x > W2 - m ? 1 : 0, u = carry.y < 90 ? 1 : 0;
  if (v) {
    goal = null;
    X = Math.max(0, Math.min(last() + 0.3, X + v * dt * 1.5));
  }
  if (u) Y += dt * 9;
  hand = lastT;
  if ((v || u) && carry.e) hold_(carry.e);
};
var putBack = () => {
};
var letDown = () => {
};
var grab = 0;
var drag = null;
var el = $("c");
var pt = /* @__PURE__ */ new Map();
var u2 = () => T.MathUtils.lerp(PX() / zoom * zs, WPX(), wf) / H / STEP;
var pin = 0;
var pick = (e) => {
  let b = -1, d = 1e9;
  for (let n = 0; n < S.b.length; n++) {
    const [x, y] = pj(wp(n, 0, 0.5, 0)), q = Math.hypot(x - e.clientX, (y - e.clientY) * 0.8);
    if (q < d) {
      d = q;
      b = n;
    }
  }
  return d * u2() * STEP / 1 < 9 ? b : -1;
};
var tap = (e) => {
  if (wire) {
    const n2 = pick(e);
    if (n2 >= 0) enter(n2);
    return;
  }
  const l = live.get(cur);
  let b = null, d = 46;
  for (const a of AC.values()) if (a.p && a.g.visible) {
    const [x, y] = pj(new T.Vector3(a.p[0], a.p[1] + 0.6, a.p[2])), q = Math.hypot(x - e.clientX, y - e.clientY);
    if (q < d) {
      d = q;
      b = a;
    }
  }
  if (b) {
    b.joy = lastT + 1.4;
    view(b.ch);
    return;
  }
  if (l && sel) {
    view(null);
    return;
  }
  if (0) {
    let f = null, D = 40;
    for (const q of facs(cur)) {
      const [x, y] = pj(wp(cur, q.p.c.x * CELL, q.p.c.h * LV + 0.5, q.p.c.z * CELL)), r = Math.hypot(x - e.clientX, y - e.clientY);
      if (r < D) {
        D = r;
        f = q;
      }
    }
    if (f && S.c[f.own].n == cur) {
      view(S.c[f.own]);
      return;
    }
    if (sel) {
      view(null);
      return;
    }
  }
  if (bag) {
    bag = 0;
    tray();
    return;
  }
  if (look) {
    setLook(0);
    return;
  }
  const n = pick(e);
  if (n >= 0 && n != cur && n < S.b.length) goal = n;
};
el.addEventListener("pointerdown", (e) => {
  el.setPointerCapture(e.pointerId);
  pt.set(e.pointerId, e);
  if (pt.size == 2) {
    const [a, b] = [...pt.values()];
    pin = Math.hypot(a.clientX - b.clientX, a.clientY - b.clientY) / zoom;
  }
  drag = { x: e.clientX, y: e.clientY, t: e.timeStamp, s: 0 };
  goal = null;
  V = 0;
  VY = 0;
  hand = lastT;
});
el.addEventListener("pointermove", (e) => {
  if (wire && e.pointerType == "mouse" && !drag) hov = pick(e);
  if (!drag || !pt.has(e.pointerId)) return;
  pt.set(e.pointerId, e);
  if (carry) return hold_(e);
  if (pt.size == 2) {
    const [a, b] = [...pt.values()];
    zoom = Math.min(2.6, Math.hypot(a.clientX - b.clientX, a.clientY - b.clientY) / pin);
    drag.s = 1;
    if (zoom < 0.6) {
      pt.clear();
      drag = null;
      zoom = 1;
      setWire(1);
    }
    return;
  }
  const dx = -(e.clientX - drag.x) * u2(), dt = Math.max(1, e.timeStamp - drag.t);
  const dy = wire ? 0 : (e.clientY - drag.y) * PX() / zoom * zs / H;
  Y += dy;
  VY = VY * 0.6 + dy / dt * 400;
  drag.y = e.clientY;
  drag.s += Math.abs(dy) / STEP;
  hand = lastT;
  X += X < 0 || X > last() + 0.75 ? dx * 0.3 : dx;
  V = V * 0.6 + dx / dt * 400;
  drag.x = e.clientX;
  drag.t = e.timeStamp;
  drag.s += Math.abs(dx);
});
var end = (e) => {
  clearTimeout(grab);
  if (!drag) return;
  pt.delete(e.pointerId);
  if (carry) {
    drag = null;
    pt.clear();
    return e.type == "pointerup" ? letDown(e) : putBack();
  }
  if (pt.size) {
    const q = [...pt.values()][0];
    drag.x = q.clientX;
    drag.y = q.clientY;
    return;
  }
  if (e.timeStamp - drag.t > 90) V = VY = 0;
  const s = drag.s;
  drag = null;
  if (s < 0.02 && e.type == "pointerup") tap(e);
};
el.addEventListener("pointerup", end);
el.addEventListener("pointercancel", end);
el.addEventListener("wheel", (e) => {
  e.preventDefault();
  if (e.ctrlKey) {
    zoom = Math.min(2.6, zoom * Math.exp(-e.deltaY * 0.01));
    if (zoom < 0.6) {
      zoom = 1;
      setWire(1);
    }
    return;
  }
  goal = null;
  V = 0;
  X = Math.max(0, Math.min(last() + 0.75, X + (Math.abs(e.deltaX) > Math.abs(e.deltaY) ? e.deltaX : e.deltaY) * u2()));
}, { passive: false });
var go = (d) => {
  goal = Math.max(0, Math.min(last(), Math.round(goal ?? X) + d));
  V = 0;
};
addEventListener("keydown", (e) => {
  if (e.key == "ArrowRight") go(1);
  if (e.key == "ArrowLeft") go(-1);
  if (e.key == "Escape") {
    shut();
    if (sel || look) {
      look = 0;
      view(null);
    }
    if (wire) setWire(0);
  }
});
addEventListener("resize", size);
size();
X = 0;
function OUR(IT2) {
  const tw = (n, w2, c, tr) => {
    for (let j = 0; j < n; j++) {
      const q = w2 - j * 0.1, y = j * 1.15;
      box(0, y, 0, q, 1.07, q, c[j % c.length]);
      j ? slit(0, y + 0.4, q / 2, P.wi) : door(0, y, q / 2, 0.42, 0.75, P.wi);
      slit(q / 2, y + 0.4, 0, P.wi, 1, 2);
      box(0, y + 1.07, 0, q + 0.14, 0.08, q + 0.14, tr);
    }
    return n * 1.15;
  };
  const add = (k, t, b) => IT2[k] = { n: w(k) || k, t, b }, same = (k, o) => {
    if (IT2[o]) IT2[k] = IT2[o];
  };
  for (const [k, o] of Object.entries({ mhouse: "mhouse", workshop: "stepf", library: "books", shrine: "gazebo", bronze_bell: "belfry", courthouse: "bank", guild_hall: "bank", theatre: "stage", printing_press: "partf", glasshouse: "glass", windmill: "vane", watermill: "plant", lumber_mill: "saw", smithy: "smith", tavern: "bake", market: "yard", oven: "kiln", stone_circle: "dial", sun_: "sun" })) if (k != o) same(k, o);
  add("storehouse", 1, () => {
    box(0, 0, 0, 1.3, 0.1, 1.1, P.cr);
    box(0, 0.1, 0, 1.1, 0.7, 0.9, P.ye);
    put(new T.CylinderGeometry(0.55, 0.55, 1.2, 3), P.co, 0, 1, 0, [1.57, 0, 1.57], [1, 1, 0.8]);
    door(0, 0.1, 0.46, 0.5, 0.55, P.wi);
    for (let i = 0; i < 3; i++) box(-0.45 + i * 0.3, 0.1, 0.66, 0.22, 0.2, 0.2, i % 2 ? P.or : "#c98a52");
  });
  add("granary", 1.1, () => {
    for (const a of [-1, 1]) for (const b of [-1, 1]) cyl(a * 0.3, 0, b * 0.3, 0.05, 0.06, 0.35, P.wi, 8);
    cyl(0, 0.35, 0, 0.5, 0.42, 0.75, "#e8b06a", 20);
    cone(0, 1.1, 0, 0.62, 0.5, P.gr, 20);
    door(0, 0.45, 0.47, 0.26, 0.4, P.wi);
  });
  add("watchtower", 2, () => {
    const y = tw(2, 1.05, [P.ye, P.or], P.cr);
    cone(0, y, 0, 0.85, 0.9, P.co, 4);
  });
  add("bigtower", 2.6, () => {
    const y = tw(3, 1.15, [P.te, P.cr, P.te], P.ye);
    dome(0, y, 0, 0.52, P.co);
  });
  add("temple", 1.1, () => {
    box(0, 0, 0, 1.6, 0.14, 1.4, P.wh);
    box(0, 0.14, 0, 1.4, 0.1, 1.2, P.ye);
    for (const x of [-0.55, -0.18, 0.18, 0.55]) for (const z of [-0.42, 0.42]) cyl(x, 0.24, z, 0.06, 0.07, 0.8, P.wh, 12);
    box(0, 1.04, 0, 1.45, 0.1, 1.2, P.te);
    dome(0, 1.14, 0, 0.5, P.bl);
    sph(0, 1.7, 0, 0.07, P.ye);
  });
  add("academy", 1.9, () => {
    const y = tw(2, 1.3, [P.cr, P.wh], P.ye);
    dome(0, y, 0, 0.6, P.te);
    sph(0, y + 0.7, 0, 0.08, P.ye);
  });
  add("observatory", 1.9, () => {
    const y = tw(2, 1.1, [P.bl, P.te], P.cr);
    dome(0, y, 0, 0.55, P.bl);
    put(new T.CylinderGeometry(0.1, 0.15, 1, 16), P.ye, -0.2, y + 0.5, 0.2, [0.7, 0, 0.6]);
  });
  add("clock_tower", 2.6, () => {
    const y = tw(3, 1, [P.cr, P.ye, P.cr], P.co);
    put(new T.CylinderGeometry(0.3, 0.3, 0.05, 24), P.wh, 0, y - 0.55, 0.45, [1.57, 0, 0]);
    cone(0, y, 0, 0.75, 0.8, P.bl, 4);
  });
  for (const k of ["school", "university"]) add(k, 1, () => {
    box(0, 0, 0, 1.4, 0.1, 1.2, P.cr);
    box(0, 0.1, 0, 1.2, 0.75, 0.9, P.or);
    put(new T.ConeGeometry(0.95, 0.55, 4), P.bl, 0, 1.13, 0, [0, 0.785, 0]);
    door(0, 0.1, 0.46, 0.34, 0.52, P.wi);
    for (const e of [-0.38, 0.38]) door(e, 0.3, 0.46, 0.2, 0.34, P.ye);
  });
  add("great_hall", 1.4, () => {
    box(0, 0, 0, 1.8, 0.16, 1.6, P.cr);
    box(0, 0.16, 0, 1.6, 1, 1.25, P.co);
    put(new T.CylinderGeometry(0.9, 0.9, 1.7, 3), P.te, 0, 1.5, 0, [1.57, 0, 1.57], [1, 1, 0.75]);
    door(0, 0.16, 0.64, 0.5, 0.78, P.wi);
    for (const e of [-0.55, 0.55]) door(e, 0.42, 0.64, 0.24, 0.42, P.ye);
  });
  for (const k of ["castle", "citadel"]) add(k, 2.2, () => {
    box(0, 0, 0, 1.4, 1.2, 1.4, P.pk);
    teeth(0, 1.2, 0, 1.4, P.cr);
    for (const a of [-1, 1]) for (const b of [-1, 1]) {
      cyl(a * 0.7, 0, b * 0.7, 0.24, 0.28, 1.8, P.cr, 18);
      cone(a * 0.7, 1.8, b * 0.7, 0.34, 0.6, P.co);
    }
    cyl(0, 1.2, 0, 0.34, 0.36, 1.2, P.ye, 20);
    cone(0, 2.4, 0, 0.48, 0.8, P.bl);
    door(0, 0, 0.71, 0.42, 0.75, P.wi);
  });
  add("lighthouse", 2.4, () => {
    cyl(0, 0, 0, 0.36, 0.55, 2.3, P.wh, 26);
    for (const y of [0.4, 1.2]) cyl(0, y, 0, 0.5 - y * 0.08, 0.53 - y * 0.08, 0.4, P.co, 26);
    cyl(0, 2.3, 0, 0.5, 0.5, 0.08, P.nv, 26);
    cyl(0, 2.38, 0, 0.25, 0.25, 0.4, P.ye, 18);
    cone(0, 2.78, 0, 0.4, 0.45, P.co);
  });
  add("mage_tower", 2.6, () => {
    cyl(0, 0, 0, 0.42, 0.55, 2, P.bl, 8);
    cyl(0, 2, 0, 0.6, 0.5, 0.4, "#a493dc", 8);
    cone(0, 2.4, 0, 0.66, 1.2, "#7a4aa0", 8);
    sph(0, 3.7, 0, 0.1, P.ye);
  });
  add("town_wall", 1, () => {
    box(0, 0, 0, 1.96, 1.1, 0.55, P.bl);
    for (let i = 0; i < 5; i++) box(-0.8 + i * 0.4, 1.1, 0, 0.22, 0.24, 0.55, P.cr);
    door(0, 0.02, 0.28, 0.4, 0.7, P.wi);
  });
  add("pen", 0.2, () => {
    for (const e of [-1, 1]) {
      for (const y of [0.18, 0.36]) {
        box(0, y, e * 0.7, 1.5, 0.05, 0.05, "#c98a52");
        box(e * 0.7, y, 0, 0.05, 0.05, 1.5, "#c98a52");
      }
      for (const f of [-1, 0, 1]) {
        cyl(f * 0.7, 0, e * 0.7, 0.045, 0.05, 0.5, P.wi, 8);
        cyl(e * 0.7, 0, f * 0.7, 0.045, 0.05, 0.5, P.wi, 8);
      }
    }
  });
  same("stables", "pen");
  add("quern", 0.2, () => {
    cyl(0, 0, 0, 0.42, 0.46, 0.24, "#e4dccb", 18);
    cyl(0, 0.24, 0, 0.34, 0.34, 0.14, "#cfc3ae", 18);
    cyl(0.2, 0.38, 0, 0.03, 0.03, 0.3, P.wi, 8);
  });
  add("bed", 0.2, () => {
    box(0, 0.08, 0, 0.6, 0.16, 1, "#c98a52");
    box(0, 0.24, 0.12, 0.56, 0.08, 0.72, P.pk);
    box(0, 0.24, -0.36, 0.44, 0.1, 0.2, P.wh);
  });
  for (const k of ["docks", "shipyard"]) add(k, 0.3, () => {
    for (let i = 0; i < 7; i++) box(-0.75 + i * 0.25, 0.1, 0.1, 0.2, 0.06, 1.1, i % 2 ? "#c98a52" : "#b87642");
    box(-0.5, 0.16, -0.2, 0.3, 0.26, 0.3, P.or);
    cyl(0.5, 0.16, -0.1, 0.13, 0.13, 0.24, P.te, 12);
  });
  add("aqueduct", 1.2, () => {
    wall(0, 0, 0, 1.96, 1.5, 0.5, P.cr, [[-0.48, 0.6, 1.1], [0.48, 0.6, 1.1]]);
    box(0, 1.5, 0, 1.96, 0.12, 0.6, P.wh);
    box(0, 1.56, 0, 1.96, 0.08, 0.34, P.wa);
  });
  add("dungeon", 1, () => {
    wall(0, 0, 0, 1.5, 1.3, 0.6, "#7d86a6", [[0, 0.8, 1]]);
  });
  for (const c of CROP) add("g_" + c, 0, () => {
    bare = 0;
    IT2[c].b(3);
  });
  for (let s = 0; s < 6; s++) add("site" + s, 1.2, () => {
    box(0, 0, 0, 1.7, 0.06, 1.7, P.cr);
    for (const a of [-1, 1]) for (const b of [-1, 1]) cyl(a * 0.8, 0, b * 0.8, 0.035, 0.035, 1.5, "#c98a52", 8);
    for (const y of [0.75, 1.45]) for (const e of [-1, 1]) {
      box(0, y, e * 0.8, 1.6, 0.05, 0.05, "#c98a52");
      box(e * 0.8, y, 0, 0.05, 0.05, 1.6, "#c98a52");
    }
    for (let i = 0; i <= s; i++) box(0, 0.06 + i * 0.3, 0, 1.1 - i * 0.1, 0.28, 1.1 - i * 0.1, i % 2 ? P.cr : "#ffd9b0");
  });
  add("other", 1, () => {
    const y = tw(1, 1.2, [P.or], P.cr);
    cone(0, y, 0, 0.9, 0.6, P.te, 4);
  });
}
var kindOf = (id, t, m) => {
  const n = parseInt(id.slice(1)) || 0;
  return t == "hut" ? m == "stone" ? "mhouse" : ["house", "thouse", "mhouse", "tent"][n % 4] : t == "field" ? "sun" : t == "farm" ? "berry" : t == "tower" ? "bigtower" : IT[t] ? t : "other";
};
var E = null;
var dur = 1e3;
var t0 = 0;
var star = null;
var starT = 0;
var flash = ["", 0];
var openN = 0;
var road_n = 0;
var road_d = 0;
var roadM = null;
var stuff = /* @__PURE__ */ new Map();
var dirty = /* @__PURE__ */ new Set();
var row_ = (r) => {
  r = r.slice();
  if (r[0] == "garden") {
    r[0] = "g_" + CROP[Math.max(0, r[14])];
    r[14] = -1;
  }
  return r;
};
var newRegion = (n) => {
  S.k[n] = 1;
  S.x[n] = [];
  S.p[n] = [];
  S.b[n] = 1;
  S.e[n] = {};
  S.v[n] = { bank: 0, a: {}, pr: {} };
  plan(n);
};
var laid = (n, r) => {
  const P_ = plan(n);
  S.x[n].push(r);
  claim(P_, r);
  const p = lay(P_, r);
  S.b[n] = P_.L.length;
  onBuilt(n, p);
};
var PLOT = /* @__PURE__ */ new Map();
var takeLand = (s) => {
  for (let n = openN; n < s.open; n++) {
    newRegion(n);
    if (E) marks();
  }
  openN = s.open;
  for (const n in s.rows) for (const r0 of s.rows[n]) {
    const r = row_(r0);
    laid(+n, r);
    if (r[13] && r[0] == "floor") PLOT.set(n + "," + r[1] + "," + r[2], r);
  }
  const rn_ = s.open, d = s.road[rn_] || 0;
  if (road_n != rn_ || road_d != d) {
    road_n = rn_;
    road_d = d;
    if (roadM) {
      wipe(roadM);
      sc.remove(roadM);
      roadM = null;
    }
    if (d && rn_ < 13) {
      const L = seed(rn_).road, p = spot(rn_ - 1);
      for (let i = 0; i < d; i++) {
        const c = { ...L[i].c, n: rn_ - 1, t: L[i].k == "stair" ? "s" : "f", nb: [], on: 1, road: 1 };
        RN.set(ck(c), c);
      }
      roadM = mesh(() => L.slice(0, d).forEach((e) => cast(e, REG[rn_ % 8], rn_)), one, { value: p.y }, none);
      roadM.position.set(p.x, p.y, p.z);
      sc.add(roadM);
    }
  }
  const now = /* @__PURE__ */ new Set();
  for (const [id, k, at, by] of [...s.b.map((b) => [b[0], kindOf(b[0], b[1], b[3]), b[2], b[4]]), ...s.si.map((q) => [q[0], "site" + Math.min(5, q[3]), q[2], ""])]) {
    now.add(id);
    const o = stuff.get(id);
    if (o && o.k == k || !at) continue;
    const n = +at.split(",")[0], f = PLOT.get(at);
    if (o) drop_(id);
    if (!f) continue;
    const r = [k, f[1], f[2], f[3], f[4], f[5], -1, f[7], 0, 0, 0, 0, 0, 1, -1, parseInt(String(by).slice(1)) || -1];
    laid(n, r);
    stuff.set(id, { k, n, r });
    LIT(n);
  }
  for (const id of [...stuff.keys()]) if (!now.has(id)) drop_(id);
  for (const n of dirty) {
    plans[n] = null;
    seeds[n] = null;
    plan(n);
    S.b[n] = plan(n).L.length;
    if (live.has(n)) drop(n);
  }
  dirty.clear();
};
var drop_ = (id) => {
  const o = stuff.get(id);
  stuff.delete(id);
  const i = S.x[o.n].indexOf(o.r);
  if (i >= 0) S.x[o.n].splice(i, 1);
  dirty.add(o.n);
};
LIT = (n) => {
  const l = live.get(n);
  if (l) lamps(l, [...stuff.values()].filter((o) => o.n == n && /house|tent|fire|bake|school|stage/.test(o.k)).map((o) => n + "," + o.r[1] + "," + o.r[2]));
};
var wip = /* @__PURE__ */ new Map();
WIPS = (dt) => {
  const on = /* @__PURE__ */ new Set();
  for (const [id, n, R_, f] of E?.wk || []) {
    const isR = typeof R_ == "number", key = id + ":" + n + ":" + (isR ? R_ : R_.map((r) => r.slice(0, 4)).join());
    on.add(key);
    let q = wip.get(key);
    if (!q) {
      const pr = { value: 0 }, G = new T.Group(), pn = isR ? n - 1 : n, p = spot(pn), bs = { value: p.y };
      G.position.set(p.x, p.y, p.z);
      const L = isR ? [seed(n).road[R_]] : R_.map((r) => {
        r = row_(r);
        return { k: r[0], c: { x: r[1], z: r[2], h: r[3], a: r[8], b: r[9], dx: r[10], dz: r[11], e: 1 }, v: r[7], ...r[6] >= 0 ? { j: r[6] } : {}, ...r[12] ? { side: 1 } : {}, ...r[14] >= 0 ? { u: r[14] } : {} };
      });
      if (L[0]) G.add(mesh(() => L.forEach((e) => cast(e, REG[n % 8], n)), pr, bs, none));
      sc.add(G);
      wip.set(key, q = { G, pr, f: 0 });
    }
    q.f = f;
    q.pr.value += (Math.min(0.97, f + 0.06) - q.pr.value) * Math.min(1, dt * 3);
  }
  for (const [k, q] of wip) if (!on.has(k)) {
    wipe(q.G);
    sc.remove(q.G);
    wip.delete(k);
  }
};
var RES = { wood: "chop", planks: "saw", stone: "pick", flint: "pick", copper_ore: "pick", tin: "pick", iron: "pick", obsidian: "pick", clay: "dig", ochre: "dig" };
var CARRY = { wood: "wood", planks: "plank", stone: "stone", flint: "stone", obsidian: "ore", copper_ore: "ore", tin: "ore", iron: "ore", crystal: "glass", clay: "soil", ochre: "soil", reeds: "leaf", fiber: "leaf", herbs: "leaf", berries: "crop", roots: "seed", mushrooms: "seed", grain: "seed", bread: "bread", flour: "fert", bricks: "brick", meat: "bread", fish: "bread" };
var LAY = { floor: "shovel", plot: "shovel", climb: "post", down: "post", bridge: "hammer", road: "post", tree: "dig", grove: "dig", garden: "sow", pit: "dig", pool: "shovel", quarry: "pick", mine: "pick" };
var aniOf = (k, x) => k == "lay_land" ? LAY[x] || "hammer" : k == "gather" || k == "forage" ? RES[x] || "gather" : k == "build" || k == "craft" || k == "contribute" || k == "project" ? "hammer" : k == "shape" ? "saw" : k == "tend" ? "sprinkle" : k == "sleep" || k == "rest" ? "sleep" : k == "wait" || !k ? "idle" : /talk|give/.test(k) ? "talk" : /tinker|design|invent|art|make/.test(k) ? "mix" : "look";
var byS = /* @__PURE__ */ new Map();
var numOf = (id) => parseInt(id.slice(1));
var takeFolk = (s, first) => {
  const on = /* @__PURE__ */ new Set();
  for (const f of s.f) {
    const u = numOf(f[0]);
    on.add(u);
    let c = byS.get(u);
    if (!c) {
      c = { s: u, id: f[0], m: {}, ld: {}, n: 0 };
      byS.set(u, c);
      S.c.push(c);
    }
    if (!f[1]) {
      c.at = c.at || "0,0,0";
      continue;
    }
    const cell = cellOf(f[1]);
    if (!cell) continue;
    let at = f[1], face2 = null;
    if (cell.t == "x") {
      const p = plan(cell.n).L.find((p2) => p2.c == cell), fr = p?.from;
      if (fr) {
        face2 = at;
        at = ck(fr);
      }
    }
    const was = c.at;
    c.n = +at.split(",")[0];
    c.at = at;
    c.y = f[8];
    c.f = f;
    const k = aniOf(f[3], f[4]);
    const ld = {};
    let z = 0;
    if (k != "sleep") for (const [n, g] of f[7]) {
      const q = CARRY[g];
      if (q && z < 6) {
        const m = Math.min(3, Math.ceil(n / 2), 6 - z);
        ld[q] = (ld[q] || 0) + m;
        z += m;
      }
    }
    c.ld = ld;
    if (!first && was && was != at && cellOf(was)) {
      c.st = { o: "go", p: [was, at], w: [0, 1], rl: [0], t0 };
      c.te = t0 + dur;
      c.at = was;
      c.next = at;
    } else c.st = { o: "do", k, f: face2, b: f[3] == "lay_land" || f[3] == "build", t0 }, c.te = t0 + dur;
  }
  for (let i = S.c.length; i--; ) {
    const c = S.c[i];
    if (!on.has(c.s)) {
      if (sel == c) view(null);
      const a = AC.get(c.s);
      if (a) gone_(a);
      byS.delete(c.s);
      S.c.splice(i, 1);
    }
  }
};
var taken = (s, first) => {
  for (const c of S.c) if (c.next) {
    c.at = c.next;
    c.next = null;
  }
  takeLand(s);
  takeFolk(s, first);
  E = s;
  S.hr = s.hr;
  S.wx = s.rain ? s.se == "winter" ? "snow" : "rain" : "clear";
  for (const e of s.nw) flash = [e.t, lastT];
};
var api = async (p, b) => {
  const r = await fetch("/api/" + p, b === void 0 ? {} : { method: "POST", headers: { "Content-Type": "application/json", "X-Space": "1" }, body: JSON.stringify(b) }), d = await r.json();
  if (!r.ok) throw Error(d.error || "서버 오류");
  return d;
};
var wait = (ms) => new Promise((r) => setTimeout(r, ms));
var Q = [];
var L_ = null;
var epoch = 0;
var opened = 0;
var lost = 0;
var pull = async () => {
  let t = E.t;
  for (; ; ) {
    if (document.hidden) {
      await wait(700);
      continue;
    }
    try {
      const d = await api("turn?t=" + t);
      lost = 0;
      if (!d.turns || d.epoch != epoch) return location.reload();
      for (const s of d.turns) {
        Q.push(s);
        t = s.t;
      }
      if (Q.length > 400) return location.reload();
    } catch {
      lost = 1;
      await wait(1500);
    }
  }
};
BEAT = () => {
  const n = performance.now();
  S.T = n;
  if (Q.length && n - t0 >= dur) {
    dur = Math.max(40, [0, 560, 210, 60][L_?.speed || 1] * (Q.length > 25 ? 0.25 : Q.length > 6 ? 0.6 : 1));
    t0 = n;
    taken(Q.shift());
  }
  DOTS();
};
var poll = async () => {
  for (; ; ) {
    if (!document.hidden) try {
      L_ = await api("live");
      lost = 0;
      for (const m of L_.bag) PPL.set(m.name, m);
      SHOW();
    } catch {
      lost = 1;
      HUD();
    }
    await wait(1200);
  }
};
var PPL = /* @__PURE__ */ new Map();
var thinking = () => new Set((L_?.live || []).filter((x) => !x.wait).map((x) => x.who));
var open0 = async () => {
  try {
    const d = await api("begin");
    L_ = d;
    epoch = d.epoch;
    for (const m of d.bag) PPL.set(m.name, m);
    t0 = performance.now();
    S.T = t0;
    portraits();
    taken(d.now, 1);
    marks();
    tray();
    X = 0;
    cur = 0;
    goal = null;
    HUD();
    $("load").classList.add("off");
    opened = 1;
    pull();
    poll();
    if (d.gemma.ok === false) SETUP();
  } catch (e) {
    $("lt").textContent = "서버를 기다리는 중\n" + e.message;
    setTimeout(open0, 1500);
  }
};
var el_ = (t, c, x) => {
  const e = document.createElement(t);
  if (c) e.className = c;
  if (x != null) e.textContent = x;
  return e;
};
var btn = (x, f, c) => {
  const b = el_("button", c, x);
  b.onclick = f;
  return b;
};
var say_ = (f) => f[5] || "";
var waiting = () => (L_?.bag || []).filter((m) => m.state != "village");
HUD = () => {
  if (!E) return;
  const n = Math.max(0, Math.min(cur, last())), m = /^Y(\d+)-W(\d+)/.exec(L_?.sim || "");
  $("dy").textContent = m ? `${m[1]}년 ${+m[2]}주` : "시작 전";
  $("hr").textContent = E.d > 0 && m ? E.d + "일째" : "";
  if (sel) return;
  $("cnt").style.visibility = wire ? "hidden" : "";
  $("nm").textContent = wire ? "지도" : regN(n).n + (n > 7 ? " 2" : "");
  $("cn").textContent = S.c.filter((c) => c.n == n).length;
  const g = L_?.gemma, who = (L_?.live || []).find((x) => !x.wait);
  $("ps").textContent = lost ? window.App ? "마을을 다시 여는 중이에요" : "서버와 끊겼어요. 검은 창을 확인해 주세요" : wire ? "가고 싶은 곳을 찍으세요" : L_?.error ? "멈췄어요. 소식, 설정에서 확인하세요" : g?.ok === false ? g.text : L_ && !L_.run ? "잠시 멈춰 둠" : lastT - flash[1] < 7 && flash[0] ? flash[0] : who ? `${who.who}: ${who.what} (${who.sec}초째)` : !S.c.length && !waiting().some((m2) => m2.state == "waking") ? "몬 가방에서 몬을 골라 보내 주세요" : L_?.stage || "";
};
var SHOW = () => {
  HUD();
  $("sp").textContent = L_.run ? L_.speed + "배" : "멈춤";
  if (sel && !info_.busy) INFO();
  if (bag) TRAY();
  if (PG.live) PG.live();
};
var info_ = {};
var INFO = async () => {
  const c = sel;
  if (!c) return;
  info_.busy = 1;
  try {
    const d = await api("mon?id=" + c.id);
    if (sel == c) {
      info_.d = d;
      TELL();
    }
  } catch {
  }
  info_.busy = 0;
};
var JAR = [["mood", "기분"], ["material", "살림"], ["social", "관계"], ["esteem", "자존감"]];
TELL = () => {
  HUD();
  const c = sel;
  $("mon").className = c ? "on" : "";
  if (!c || !c.f) return;
  const f = c.f, d = info_.d?.id == c.id ? info_.d : null, s = d?.state, p = d?.profile, th = (L_?.live || []).find((x) => x.who == f[11] && !x.wait);
  $("mn").textContent = f[11];
  $("mk").textContent = p ? `${p.position.role}, ${d.age}살` : "";
  $("mq").textContent = th ? `${th.what} 생각 중…` : say_(f) ? `“${say_(f)}”` : "";
  const R_ = [["하는 일", th && !f[3].match(/move|gather|lay|build|craft/) ? "생각 중" : f[3] == "talk" ? "이야기 중" : f[3] == "think" ? "혼자 시간을 보내는 중" : act(f[3], f[4])], ["저축", s ? s.assets.deposit + "원" : "…"], ["마음", s ? JAR.map(([k, n]) => n + " " + s.fulfillment[k]).join(", ") + `, 체력 ${s.vitality}` : "…"], ["들고 있는 것", d ? d.inv.map((q) => q.join(" ")).join(", ") || "없음" : "…"], ["내 땅과 집", d ? [...d.homes, ...d.land].join(", ") || "없음" : "…"], ["바라는 것", p ? p.core_motivation : "…"]];
  $("mr").replaceChildren(...R_.map(([a, b]) => {
    const x = el_("div");
    x.append(el_("span", "", a), el_("b", "", b));
    return x;
  }));
  if (f[12]) $("mr").append(btn("이 행동을 정한 AI 원문 보기", () => CALL(f[12]), "lnk"));
  $("mr").append(btn("머릿속 전부 보기", () => MIND(c.id), "lnk"));
};
var DOT = /* @__PURE__ */ new Map();
var dots = $("dots");
var DOTS = () => {
  const on = thinking();
  for (const c of S.c) {
    const nmx = c.f?.[11], a = AC.get(c.s);
    let e = DOT.get(c.s);
    const ok = nmx && on.has(nmx) && a?.g?.visible && a.p && !wire && (!sel || sel == c);
    if (!ok) {
      if (e) e.style.display = "none";
      continue;
    }
    if (!e) {
      e = el_("i");
      e.append(el_("u"), el_("u"), el_("u"));
      dots.append(e);
      DOT.set(c.s, e);
    }
    const [x, y] = pj(new T.Vector3(a.p[0], a.p[1] + 1.75, a.p[2]));
    e.style.display = "";
    e.style.transform = `translate(${x}px,${y}px)`;
  }
};
var DAY = (t) => {
  const m = /^Y(\d+)-W(\d+)(?:-(\w+?)(?:-([DS])(\d+))?)?$/.exec(t || "");
  return m ? `${+m[2]}주` + (m[4] == "D" ? ` ${m[5]}일` : "") : "";
};
var jo = (w2) => {
  const c = (w2 || "").charCodeAt((w2 || "").length - 1) - 44032;
  return w2 + (c >= 0 && c < 11172 && c % 28 ? "이" : "가");
};
var LINE = (e) => {
  const w2 = e.who, o = e.with?.filter?.((x) => x != w2).join(", ") || "";
  switch (e.kind) {
    case "mail":
      return e.type == "contact" ? `${w2} → ${[].concat(e.to).join(", ")}: ${e.text}` : e.type == "propose_joint_activity" ? `${jo(w2)} ${[].concat(e.to).join(", ")}에게 “${e.activity_name}”을(를) 하자고 했어요. ${e.text}` : e.type == "respond_invitation" ? `${jo(w2)} “${e.activity_name}”에 ${e.decision == "yes" ? "가겠다고" : "못 간다고"} 했어요. ${e.text}` : `${w2}: ${e.activity_name || ""} ${e.text}`;
    case "date":
      return `${w2}의 약속: ${e.text}, ${DAY(e.time)}${e.place ? ", " + e.place : ""}${o ? ", " + o + "와(과)" : ""}`;
    case "scene":
      return `${e.with.join(", ")}: ${e.text}${e.place ? " (" + e.place + ")" : ""}`;
    case "say":
      return `${w2}: ${e.text}`;
    case "env":
      return `장면: ${e.text}`;
    case "done":
      return `${w2}: ${e.text}`;
    case "living":
      return `${w2}: ${e.text}, ${e.cost}원 냄`;
    case "job":
      return `${w2}: ${e.text}${e.position ? " (" + e.position + ")" : ""}`;
    case "score":
      return `${w2}: ${Math.round(e.total * 10) / 10}점 (남들이 준 점수 ${Math.round(e.social * 10) / 10}, 스스로 만족 ${Math.round(e.subjective * 10) / 10}, 살림 ${Math.round(e.economy * 10) / 10})`;
    case "memo":
      return `${w2}의 메모 “${e.about}”: ${e.text}`;
    case "body":
    case "plan":
    case "diary":
      return `${w2}: ${e.text}`;
    case "trade":
      return e.text.replace(/^장터: o\d+: /, "장터에서 ").replace(/\([a-z_]+\)/g, "");
    default:
      return e.text;
  }
};
var rowOf = (e) => {
  const b = btn(null, () => e.call ? CALL(e.call) : toast_("이 줄은 엔진이 남긴 사실이에요. AI가 쓴 글이 아니에요"), "row");
  b.append(el_("span", "", DAY(e.sim) || "처음"), el_("b", "", LINE(e)));
  if (!e.call) b.append(el_("em", "", "엔진 기록"));
  return b;
};
var toastT = 0;
var toast_ = (t) => {
  const o = $("toast");
  o.textContent = t;
  o.className = "on";
  clearTimeout(toastT);
  toastT = setTimeout(() => o.className = "", 3200);
};
NEWS = async () => {
  const o = $("nw");
  o.replaceChildren(el_("p", "", "불러오는 중"));
  let L = [];
  try {
    L = await api("feed?kind=news,trade,scene,job,score&n=30");
  } catch {
  }
  if (!look) return;
  o.replaceChildren(...L.map(rowOf));
  if (!L.length) o.append(el_("p", "", "아직 소식이 없어요"));
  const g = el_("div", "links");
  for (const [t, f] of [["모든 기록", () => LOGS()], ["AI 원문", () => CALLS()], ["원본 비교", PROOF], ["설정", SETUP]]) g.append(btn(t, f));
  $("nwl").replaceChildren(g);
};
var PG = { live: null, back: [] };
var open_page = (title, sub, again) => {
  PG.live = null;
  const p = $("page"), was = p.className == "on";
  if (!was) PG.back = [];
  const o = el_("div", "doc");
  const top = el_("div", "top");
  top.append(btn(PG.back.length ? "뒤로" : "닫기", () => {
    const b = PG.back.pop();
    if (b) b();
    else shut_();
  }));
  o.append(top, el_("h2", "", title));
  if (sub) o.append(el_("p", "sub", sub));
  p.style.setProperty("--p1", "#2b6f86");
  p.style.setProperty("--p2", "#12294a");
  p.replaceChildren(o);
  p.className = "on";
  p.scrollTop = 0;
  PG.now = again;
  return o;
};
var go_ = (f) => {
  if ($("page").className == "on" && PG.now) PG.back.push(PG.now);
  f();
};
var shut_ = () => {
  PG.live = null;
  PG.now = null;
  $("page").className = "";
  $("page").replaceChildren();
};
var sec = (o, t, x) => {
  if (x == null || x === "") return;
  o.append(el_("h3", "", t));
  if (typeof x == "string") o.append(el_("p", "txt", x));
  else o.append(x);
};
var more = (o, get, row) => {
  const list = el_("div", "rows"), b = btn("더 보기", () => load(), "lnk");
  let at = null;
  const load = async () => {
    b.disabled = true;
    try {
      const L = await get(at);
      for (const e of L) list.append(row(e));
      if (L.length) at = L.at(-1).i ?? L.at(-1).n;
      b.style.display = L.length < 40 ? "none" : "";
      if (!list.children.length) list.append(el_("p", "sub", "아직 없어요"));
    } catch (e) {
      toast_(e.message);
    }
    b.disabled = false;
  };
  o.append(list, b);
  load();
};
var PAD = (n) => n == "general" ? "큰 목표와 생각" : n == "working_memory" ? "지금 붙들고 있는 것" : null;
function MIND(id) {
  go_(async function me() {
    const o = open_page("머릿속", "원본 엔진이 이 몬을 위해 따로 저장한 기억을 그대로 보여 줍니다.", me);
    let d;
    try {
      d = await api("mon?id=" + id);
    } catch (e) {
      return toast_(e.message);
    }
    o.querySelector("h2").textContent = d.name;
    const p = d.profile;
    if (!p) return o.append(el_("p", "txt", "아직 두뇌가 붙지 않았어요. 마을에 보내면 그때 Gemma가 이 몬의 성격을 짓습니다."));
    sec(o, "누구인가", [p.brief_introduction, d.traits].filter(Boolean).join("\n"));
    sec(o, "바라는 것", p.core_motivation);
    sec(o, "걸리는 것", p.conflicts);
    sec(o, "믿는 것", p.values);
    sec(o, "좋아하는 것", p.preferences);
    sec(o, "지난 이야기", p.details);
    sec(o, "하는 일", `${p.position.role} (${p.position.organization}), 한 주 ${p.position.weekly_income}원
${p.position.description}`);
    const s = d.state;
    sec(o, "형편", `저축 ${s.assets.deposit}원, 체력 ${s.vitality}
${JAR.map(([k, n]) => n + " " + s.fulfillment[k]).join(", ")}
배운 것: ${Object.entries(s.skills).map((q) => q.join(" ")).join(", ") || "없음"}
가진 것: ${s.assets.possessions.map((q) => q.name).join(", ") || "없음"}`);
    for (const q of d.pads) if (PAD(q.name)) sec(o, PAD(q.name), q.text);
    const P2 = d.pads.filter((q) => q.in == "characters");
    if (P2.length) {
      o.append(el_("h3", "", "남들에 대한 생각"));
      for (const q of P2) o.append(el_("p", "txt", `${q.name}: ${q.text}`));
    }
    for (const q of d.pads) if (!PAD(q.name) && q.in != "characters" && q.name != "weekly_diary") sec(o, q.name, q.text);
    o.append(el_("h3", "", "한 일과 한 말"));
    const g = el_("div", "links");
    o.append(g);
    const box_ = el_("div");
    o.append(box_);
    const T_B = [["한 일", "body,done,living"], ["계획", "plan"], ["편지와 약속", "mail,date"], ["대화", "say,scene"], ["일기", "diary"], ["메모", "memo"], ["AI 원문", null]];
    const pickT = (i) => {
      [...g.children].forEach((b, j) => b.className = j == i ? "on" : "");
      box_.replaceChildren();
      const k = T_B[i][1], w2 = encodeURIComponent(d.name);
      k ? more(box_, (at) => api(`feed?kind=${k}&who=${w2}&n=40` + (at ? "&before=" + at : "")), rowOf) : more(box_, (at) => api(`calls?who=${w2}&n=40` + (at != null ? "&before=" + at : "")), callRow);
    };
    T_B.forEach((t, i) => g.append(btn(t[0], () => pickT(i))));
    pickT(0);
  });
}
function LOGS() {
  go_(function me() {
    const o = open_page("모든 기록", "줄을 누르면 그 일을 정한 AI의 원문이 열립니다.", me), g = el_("div", "links"), b = el_("div");
    o.append(g, b);
    const K2 = [["거래와 소식", "news,trade,living"], ["몸으로 한 일", "body"], ["대화", "scene,say,env"], ["편지", "mail"], ["약속", "date"], ["계획", "plan"], ["일기", "diary"], ["일자리와 점수", "job,score"], ["경고", "warn"]], f = (i) => {
      [...g.children].forEach((x, j) => x.className = j == i ? "on" : "");
      b.replaceChildren();
      more(b, (at) => api(`feed?kind=${K2[i][1]}&n=40` + (at ? "&before=" + at : "")), rowOf);
    };
    K2.forEach((k, i) => g.append(btn(k[0], () => f(i))));
    f(0);
  });
}
var callRow = (m) => {
  const b = btn(null, () => CALL(m.id), "row");
  b.append(el_("span", "", DAY(m.sim) || "처음"), el_("b", "", `${m.who}, ${m.what}
${m.head || "(도구 사용)"}`), el_("em", "", m.sec + "초"));
  return b;
};
function CALLS() {
  go_(function me() {
    const o = open_page("AI 원문", "Gemma에게 보낸 글과 Gemma가 쓴 글을 한 글자도 고치지 않고 모았습니다.", me), l = el_("p", "txt live");
    o.append(l);
    PG.live = () => {
      const x = L_.live.filter((q) => !q.wait)[0];
      l.textContent = `모델 ${L_.gemma.model}, 지금까지 ${L_.total.calls}번 생각함
` + (x ? `지금: ${x.who}, ${x.what} (${x.sec}초째)
${x.text}` : "지금은 부르고 있지 않아요");
    };
    PG.live();
    more(o, (at) => api("calls?n=40" + (at != null ? "&before=" + at : "")), callRow);
  });
}
function CALL(id) {
  go_(async function me() {
    const o = open_page("AI 원문", "", me);
    let d;
    try {
      d = await api("call?id=" + encodeURIComponent(id));
    } catch (e) {
      return toast_(e.message);
    }
    if (!d) return o.append(el_("p", "txt", "원문을 찾지 못했어요"));
    o.querySelector("h2").textContent = d.who;
    o.append(el_("p", "sub", `${d.what}, ${d.at}, ${d.sec}초
모델 ${d.model}, 읽은 글 ${d.in} 토큰, 쓴 글 ${d.out} 토큰`));
    sec(o, "Gemma가 쓴 글", d.output || (d.calls?.length ? null : "(빈 답)"));
    if (d.calls?.length) sec(o, "Gemma가 쓴 도구", d.calls.map((c) => c.name + " " + JSON.stringify(c.arguments, null, 1)).join("\n"));
    if (d.thinking) sec(o, "속으로 한 생각", d.thinking);
    o.append(el_("h3", "", "Gemma에게 보낸 글"));
    for (const m of d.messages.slice().reverse()) {
      const x = el_("details"), s = el_("summary", "", { system: "바탕 설명", user: "물음", assistant: "앞서 Gemma가 한 답", tool: "도구 결과" }[m.role] + `, ${(m.content || "").length}자`);
      x.append(s, el_("p", "txt", m.content || ""));
      o.append(x);
    }
  });
}
function PROOF() {
  go_(async function me() {
    const o = open_page("원본 비교", "두뇌 엔진 Agentopia의 파일이 GitHub 원본과 같은지 지금 이 컴퓨터에서 하나씩 재 봅니다.", me), w2 = el_("p", "txt", "재는 중");
    o.append(w2);
    let d;
    try {
      d = await api("verify");
    } catch (e) {
      return w2.textContent = e.message;
    }
    w2.textContent = `원본 파일 ${d.all}개 가운데 ${d.same}개가 똑같습니다.` + (d.diff.length ? `
다른 파일: ${d.diff.join(", ")}` : "") + (d.lost.length ? `
없는 파일: ${d.lost.join(", ")}` : "") + `
견준 원본: github.com/${d.repo}
시점 ${d.commit.slice(0, 12)}`;
    const w22 = el_("p", "txt", "");
    o.append(btn("인터넷의 GitHub 목록과 직접 견주기", async () => {
      w22.textContent = "GitHub에 묻는 중";
      try {
        const r = await fetch(`https://api.github.com/repos/${d.repo}/git/trees/${d.commit}?recursive=1`);
        if (!r.ok) throw Error("GitHub 답 " + r.status);
        const t = (await r.json()).tree.filter((q) => q.type == "blob");
        let ok = 0, no = [];
        for (const q of t) d.here[q.path] == q.sha ? ok++ : no.push(q.path);
        w22.textContent = `GitHub에 있는 파일 ${t.length}개 가운데 ${ok}개가 이 컴퓨터의 파일과 똑같습니다.` + (no.length ? `
다르거나 없는 파일: ${no.slice(0, 20).join(", ")}` : "");
      } catch (e) {
        w22.textContent = "견주지 못했어요. " + e.message;
      }
    }, "lnk"), w22);
    const N = { body: "몸으로 한 일", plan: "계획", say: "말", mail: "편지와 초대", diary: "일기", memo: "메모", living: "생활 수준", trade: "거래" };
    sec(o, "AI 글이 붙어 있는 비율", Object.entries(d.acts).map(([k, v]) => `${N[k]} ${v[0]}건 가운데 ${v[1]}건`).join("\n") || "아직 한 일이 없어요");
    o.append(el_("p", "txt", "메모 가운데 AI 글이 없는 것은, 처음 만난 사이의 첫인상을 원본이 상대의 소개 글에서 그대로 옮겨 적은 것입니다."));
    sec(o, "원본에 우리가 이은 곳", d.links.map((q) => q.join(": ")).join("\n\n"));
    sec(o, "바꾼 설정", d.settings.map((q) => q.join(": ")).join("\n\n"));
    sec(o, "원본에 원래 있는 한계", '직업의 "매주 느는 기술"은 저장만 되고 원본에서 쓰이지 않습니다. 원본 그대로 두었습니다.\n\n생활비를 못 내면 저축이 0원 아래로 내려갈 수 있습니다. 이것도 원본 그대로입니다.\n\nAI의 답을 여러 번 읽지 못하면 원본은 기본값으로 넘어갑니다. 그런 일은 모든 기록의 경고에 적힙니다. 지금까지 ' + (L_?.total.gave_up || 0) + "번입니다.");
    sec(o, "AI가 정하지 않는 것", "걷는 길 찾기, 거리와 시간, 재료와 돈의 덧셈 뺄셈, 나무와 돌이 다시 자라는 일, 날씨는 계산으로 돌아갑니다. 무엇을 할지, 누구에게 갈지, 얼마에 팔지, 어디에 지을지는 모두 Gemma가 정합니다.");
  });
}
function SETUP() {
  go_(async function me() {
    const o = open_page("설정", "", me), d = await api("settings").catch((e) => (toast_(e.message), null));
    if (!d) return;
    if (d.phone) return PHONE(o, d, me);
    sec(o, "두뇌 연결", d.state.text + (L_?.error ? "\n\n멈춘 까닭:\n" + L_.error : ""));
    if (!d.state.ok) o.append(el_("p", "txt", `1. ollama.com 에서 Ollama를 설치합니다
2. 검은 창에 ollama pull ${d.model} 를 입력합니다
3. 아래 다시 확인을 누릅니다`), btn("다시 확인", () => me(), "lnk"));
    const up = async (b) => {
      try {
        await api("settings", b);
        me();
      } catch (e) {
        toast_(e.message);
      }
    };
    o.append(el_("h3", "", "Gemma 4 고르기"));
    const g = el_("div", "links");
    for (const m of d.models) g.append(btn(m, () => up({ model: m }), m == d.model ? "on" : ""));
    if (!d.models.length) g.append(el_("p", "sub", "설치된 Gemma 4가 없어요"));
    o.append(g);
    o.append(el_("h3", "", "Gemma가 있는 주소"));
    const i = el_("input");
    i.value = d.url;
    i.setAttribute("aria-label", "주소");
    o.append(i, btn("주소 바꾸기", () => up({ url: i.value }), "lnk"));
    o.append(el_("h3", "", "깊이 생각하기"), el_("p", "txt", "켜면 더 오래 생각하고, 그만큼 느려집니다."), btn(d.think ? "켜져 있음. 끄기" : "꺼져 있음. 켜기", () => up({ think: !d.think }), "lnk"));
    sec(o, "새 마을로 시작하기", `검은 창에서 끄고(Ctrl+C) python server.py --new 로 켭니다. 지금 마을은 runs 폴더의 ${d.folder}에 남습니다.`);
    sec(o, "쓰인 것", "두뇌: Agentopia (MIT). 몸: Cameron Parker의 civsim을 땅까지 지을 수 있게 고친 것 (MIT). 생각: Google Gemma 4.");
  });
}
var GB = (n) => (n / 1e9).toFixed(1) + "GB";
var WHY = { MEMORY: "메모리가 모자라 깨우지 못했어요. 다른 앱을 닫고 다시 해 보세요", STORAGE: "저장 공간이 모자라요. 3GB쯤 비우고 다시 해 보세요", NETWORK: "내려받기가 끊겼어요. 와이파이를 확인하고 다시 눌러 주세요", FILE: "Gemma 4 파일이 아니에요", LOAD: "깨우지 못했어요" };
function PHONE(o, d, me) {
  const A = window.App, w2 = el_("div"), bar2 = el_("div", "pg"), u = el_("u");
  bar2.append(u);
  sec(o, "폰 안의 Gemma 4", w2);
  let was = "";
  const f = () => {
    const s = JSON.parse(A.state()), k = [s.model, s.ai, s.err, s.dl, s.gpu].join();
    if (s.dl) {
      u.style.width = 100 * s.got / Math.max(1, s.total) + "%";
    }
    if (k != was) {
      was = k;
      w2.replaceChildren();
      const say2 = (t) => w2.append(el_("p", "txt", t));
      if (s.dl) {
        w2.append(el_("p", "txt n9"), bar2, btn("그만 받기", () => A.stop(), "lnk"));
      } else if (!s.model) {
        say2(`몬의 두뇌가 될 Gemma 4를 폰에 받습니다. 크기는 ${GB(s.need)}이고 한 번만 받으면 됩니다. 와이파이에서 받으세요. 받고 나면 인터넷 없이 돌아갑니다.`);
        w2.append(btn("Gemma 4 받기", () => A.download(), "go"), btn("폰에 이미 있는 Gemma 4 파일 쓰기", () => A.pick(), "lnk"));
      } else {
        say2(s.ai == "ready" ? `준비됐어요. ${s.gpu ? "그래픽칩" : "프로세서"}으로 생각합니다`.replace("프로세서으로", "프로세서로") : s.ai == "loading" ? "깨우는 중이에요. 처음에는 1분 넘게 걸릴 수 있어요" : "자고 있어요");
        if (s.ai != "ready" && s.ai != "loading") w2.append(btn("깨우기", () => A.wake(), "lnk"));
        if (s.ai != "loading") w2.append(btn(s.gpu ? "프로세서로 바꾸기 (느리지만 안전함)" : "그래픽칩으로 바꾸기 (빠름)", () => A.gpu(!s.gpu), "lnk"));
      }
      if (s.err) say2(WHY[s.err] || s.err);
    }
    const n = w2.querySelector(".n9");
    if (n) n.textContent = s.dl == "wait" ? "연결을 기다리는 중" : `${s.dl == "copy" ? "옮기는 중" : "받는 중"} ${GB(s.got)} / ${GB(s.total)}. 앱을 내려도 계속됩니다`;
  };
  PG.live = f;
  f();
  const up = async (b) => {
    try {
      await api("settings", b);
      me();
    } catch (e) {
      toast_(e.message);
    }
  };
  if (L_?.error) sec(o, "멈춘 까닭", L_.error);
  o.append(el_("h3", "", "깊이 생각하기"), el_("p", "txt", "켜면 더 오래 생각하고, 그만큼 느려집니다."), btn(d.think ? "켜져 있음. 끄기" : "꺼져 있음. 켜기", () => up({ think: !d.think }), "lnk"));
  sec(o, "앱을 내려도", '마을은 계속 돌아갑니다. 배터리를 많이 쓰니 충전하면서 쓰는 것이 좋습니다. 알림의 "마을 끄기"를 누르면 완전히 꺼지고, 다시 열면 이어집니다.');
  o.append(el_("h3", "", "기록 꺼내기"), el_("p", "txt", "AI와 주고받은 글과 오류 기록을 파일 하나로 내보냅니다."), btn("기록 내보내기", () => A.share(), "lnk"));
  let sure = 0;
  const nb = btn("새 마을로 시작하기", () => {
    if (!sure) {
      sure = 1;
      nb.textContent = "한 번 더 누르면 새 마을이 됩니다";
      return;
    }
    A.fresh();
  }, "lnk");
  o.append(el_("h3", "", "새 마을"), nb);
  sec(o, "쓰인 것", "두뇌: Agentopia (MIT). 몸: Cameron Parker의 civsim을 땅까지 지을 수 있게 고친 것 (MIT). 생각: Google Gemma 4. 파이썬: Chaquopy (MIT).");
}
window.goBack = () => {
  if ($("page").className == "on") {
    $("page").querySelector(".top button").click();
    return 1;
  }
  if (bag) {
    bag = 0;
    tray();
    return 1;
  }
  if (look) {
    setLook(0);
    return 1;
  }
  if (sel) {
    view(null);
    return 1;
  }
  if (wire) {
    setWire(0);
    return 1;
  }
  return 0;
};
var cardOf = (m) => go_(function me() {
  const o = open_page(m.name, m.about, me);
  o.className = "doc mid";
  const i = el_("img", "big_");
  i.src = pics[numOf(m.id) % 24] || "";
  i.alt = "";
  o.insertBefore(i, o.children[1]);
  const w2 = el_("p", "txt", "");
  o.append(w2);
  const f = () => {
    const q = L_.bag.find((x) => x.id == m.id);
    if (!q) return;
    const s = (L_.live || []).find((x) => x.what == "새 두뇌의 성격을 만듦");
    w2.textContent = q.state == "waking" ? "Gemma가 두뇌를 만드는 중이에요\n" + (s?.text || "차례를 기다리는 중") : q.state == "village" ? "마을에 있어요. 두뇌가 붙었어요" : q.fail || "아직 두뇌가 없어요. 마을에 보내면 그때 Gemma 두뇌가 하나 붙습니다";
    b.style.display = q.state == "bag" ? "" : "none";
  };
  const b = btn("마을에 보내기", async () => {
    b.disabled = true;
    try {
      L_ = await api("deploy", { id: m.id, region: Math.max(0, Math.min(cur, last())) });
      f();
    } catch (e) {
      w2.textContent = e.message;
    }
    b.disabled = false;
  }, "go");
  o.append(b);
  f();
  PG.live = f;
});
var FORM = () => go_(function me() {
  const o = open_page("새 몬", "이름과 한 줄 소개를 적으면 가방에 들어갑니다. 성격은 마을에 보낼 때 Gemma가 짓습니다.", me);
  const a = el_("input"), b = el_("input");
  a.placeholder = "이름";
  b.placeholder = "어떤 몬인가요? 예: 밤마다 노래를 짓는 사람";
  a.maxLength = 12;
  b.maxLength = 120;
  o.append(a, b, el_("h3", "", "모습"));
  const g = el_("div", "faces");
  let k = 0;
  for (let i = 0; i < 24; i++) {
    const q = btn(null, () => {
      k = i;
      [...g.children].forEach((x, j) => x.className = j == i ? "on" : "");
    }, i ? "" : "on"), m = el_("img");
    m.src = pics[i] || "";
    m.alt = `모습 ${i + 1}`;
    q.append(m);
    g.append(q);
  }
  o.append(g, btn("가방에 넣기", async () => {
    try {
      const m = await api("new", { name: a.value, about: b.value, look: k });
      shut_();
      L_ = await api("live");
      bag = 1;
      tray();
      cardOf(m);
    } catch (e) {
      toast_(e.message);
    }
  }, "go"));
});
var trayK = "";
TRAY = () => {
  const o = $("tray");
  o.className = bag ? "on" : "";
  $("vb").className = "veil" + (bag || sel || look ? " up" : "");
  if (bag && look) setLook(0);
  if (!bag) {
    trayK = "";
    o.replaceChildren();
    return;
  }
  const L = [...waiting(), ...(L_?.bag || []).filter((m) => m.state == "village")], k = JSON.stringify(L.map((m) => [m.id, m.state]));
  if (k == trayK) return;
  const x = o.scrollLeft;
  trayK = k;
  o.replaceChildren();
  const add = (im, t, s, f) => {
    const b = btn(null, f);
    if (im) {
      const i = el_("img");
      i.src = im;
      i.alt = "";
      b.append(i);
    } else b.append(el_("em", "plus", "+"));
    b.append(el_("b", "", t), el_("small", "", s));
    o.append(b);
  };
  add(null, "새 몬", "만들기", FORM);
  for (const m of L) add(pics[numOf(m.id) % 24], m.name, m.state == "waking" ? "두뇌 만드는 중" : m.state == "village" ? "마을에 있음" : "가방 속", () => {
    const c = m.state == "village" && byS.get(numOf(m.id));
    if (c?.at) {
      bag = 0;
      tray();
      goal = c.n;
      view(c);
      INFO();
    } else cardOf(m);
  });
  o.scrollLeft = x;
};
TICKER = () => {
  const al = $("al");
  if (sel || look || bag || wire || !E) {
    al.style.display = "none";
    return;
  }
  if (lastT > starT || !star || !byS.has(star.s)) {
    starT = lastT + 6;
    const c = S.c.filter((c2) => {
      const a = AC.get(c2.s);
      if (!a?.p || !a.g.visible || !c2.f || c2 == star || !say_(c2.f)) return 0;
      const [x, y2] = pj(new T.Vector3(...a.p));
      return x > 20 && x < W2 - 20 && y2 > 110 && y2 < H - 180;
    });
    star = c[Math.floor(Math.random() * c.length)] || (star && byS.has(star.s) ? star : null);
  }
  const y = star?.f && say_(star.f);
  al.style.display = y ? "" : "none";
  if (y) {
    al.textContent = `${star.f[11]} “${y.length > 70 ? y.slice(0, 70) + "…" : y}”`;
    al.onclick = () => {
      view(star);
      INFO();
    };
  }
};
$("hb").onclick = async () => {
  const run = L_.run, s = L_.speed;
  try {
    L_ = run && s < 3 ? await api("speed", { speed: s + 1 }) : run ? await api("run", { run: false }) : (await api("speed", { speed: 1 }), await api("run", { run: true }));
    SHOW();
  } catch (e) {
    toast_(e.message);
  }
};
document.addEventListener("keydown", (e) => {
  if (e.key == "Escape" && $("page").className == "on") $("page").querySelector(".top button").click();
});
{
  const v = $("page");
  for (const t of ["pointerdown", "wheel", "keydown"]) v.addEventListener(t, (e) => e.stopPropagation());
}
document.addEventListener("visibilitychange", () => {
  if (!document.hidden) {
    t0 = performance.now();
    if (Q.length > 60) location.reload();
  }
});
window.space = { get E() {
  return E;
}, get L() {
  return L_;
}, S, live, AC, view: (c) => {
  view(c);
  if (c) INFO();
}, byS, setLook, setWire, MIND, CALLS, PROOF, SETUP, LOGS, go: (n) => {
  goal = n;
}, bag: () => {
  bag = 1;
  tray();
} };
rn.setAnimationLoop(frame);
open0();
