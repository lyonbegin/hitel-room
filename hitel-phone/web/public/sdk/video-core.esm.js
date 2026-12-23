const dt = [
  10,
  33,
  133,
  362,
  263,
  1,
  4,
  234,
  454,
  127,
  356
], Vt = [
  70,
  105,
  300,
  334,
  61,
  291,
  13,
  14,
  152
], xe = [
  ...dt,
  ...Vt
], Nt = 1, ct = 5, ee = 0.6, Ot = 3.5, se = 1, ie = 60, ne = 90, oe = 60, Re = 40, ae = 12, Mt = 15, Ne = 0.18, Oe = 0.12;
function D(s, t, e) {
  return Math.min(e, Math.max(t, s));
}
function Pt(s) {
  return s.map((t) => [
    t[0],
    t[1],
    t[2]
  ]);
}
function re(s) {
  return [
    s[0] ?? 0,
    s[1] ?? 0,
    s[2] ?? 0
  ];
}
function Dt(s) {
  if (s.length === 0) return 0;
  const t = [...s].sort(
    (i, o) => i - o
  ), e = Math.floor(t.length / 2);
  return t.length % 2 === 1 ? t[e] : (t[e - 1] + t[e]) / 2;
}
function K(s, t) {
  if (s.length === 0) return 0;
  const e = [...s].sort(
    (n, a) => n - a
  ), i = D(t, 0, 1) * (e.length - 1), o = Math.floor(i), r = Math.ceil(i);
  if (o === r)
    return e[o];
  const c = i - o;
  return e[o] * (1 - c) + e[r] * c;
}
function lt(s, t, e) {
  s.push(t), s.length > e && s.splice(
    0,
    s.length - e
  );
}
function Et(s) {
  if (s.length === 0) return 0;
  let t = 0;
  for (const e of s)
    e && t++;
  return t / s.length;
}
function ce(s, t, e, i, o) {
  const r = [], c = [], n = [];
  for (const a of e) {
    const l = s[a], d = t[a];
    if (!l || !d)
      continue;
    const h = (l[0] - d[0]) * i, f = (l[1] - d[1]) * o;
    r.push(h), c.push(f), n.push(
      Math.hypot(h, f)
    );
  }
  return {
    medianDxPx: Dt(r),
    medianDyPx: Dt(c),
    medianDistancePx: Dt(n)
  };
}
function le(s, t, e, i, o, r) {
  const c = [];
  for (const n of Vt) {
    const a = s[n], l = t[n];
    if (!a || !l)
      continue;
    const d = (a[0] - l[0]) * e - o, h = (a[1] - l[1]) * i - r;
    c.push(
      Math.hypot(d, h)
    );
  }
  return K(
    c,
    0.75
  );
}
class De {
  acceptedPoints = [];
  previousInput = [];
  thresholdPx;
  expressionThresholdPx;
  verificationHz;
  autoTuningEnabled = !0;
  calibrationConverged = !1;
  convergenceStableCount = 0;
  nextEvaluationMs = -1;
  lastAcceptMs = -1;
  rigidNoiseHistory = [];
  expressionNoiseHistory = [];
  staticAcceptanceHistory = [];
  decisionHistory = [];
  status;
  constructor(t, e, i = 1.5) {
    this.thresholdPx = D(
      Number.isFinite(t) ? t : 3,
      Nt,
      ct
    ), this.expressionThresholdPx = D(
      Number.isFinite(
        i
      ) ? i : 1.5,
      ee,
      Ot
    ), this.verificationHz = D(
      Number.isFinite(e) ? e : 15,
      se,
      ie
    ), this.status = this.makeStatus();
  }
  makeStatus(t = {}) {
    return {
      thresholdPx: this.thresholdPx,
      expressionThresholdPx: this.expressionThresholdPx,
      decisionThresholdPx: this.thresholdPx,
      decisionExpressionThresholdPx: this.expressionThresholdPx,
      targetThresholdPx: this.thresholdPx,
      targetExpressionThresholdPx: this.expressionThresholdPx,
      verificationHz: this.verificationHz,
      accepted: !1,
      evaluated: !1,
      decisionReason: "not_due",
      rigidSignalPx: 0,
      expressionSignalPx: 0,
      frameRigidMotionPx: 0,
      frameExpressionMotionPx: 0,
      noiseFloorPx: K(
        this.rigidNoiseHistory,
        0.25
      ),
      expressionNoiseFloorPx: K(
        this.expressionNoiseHistory,
        0.25
      ),
      autoTuningEnabled: this.autoTuningEnabled,
      autoTuneConfidence: this.getTuneConfidence(),
      calibrationConverged: this.calibrationConverged,
      convergenceProgress: this.calibrationConverged ? 1 : Math.min(
        1,
        this.convergenceStableCount / Mt
      ),
      noiseSampleCount: this.rigidNoiseHistory.length,
      expressionNoiseSampleCount: this.expressionNoiseHistory.length,
      staticLikely: !1,
      staticAcceptRate: Et(
        this.staticAcceptanceHistory
      ),
      outputUpdateRate: Et(
        this.decisionHistory
      ),
      timeSinceLastAcceptMs: 0,
      ...t
    };
  }
  getTuneConfidence() {
    return Math.min(
      1,
      Math.min(
        this.rigidNoiseHistory.length,
        this.expressionNoiseHistory.length
      ) / 40
    );
  }
  scheduleNext(t) {
    const e = 1e3 / this.verificationHz;
    if (this.nextEvaluationMs < 0) {
      this.nextEvaluationMs = t + e;
      return;
    }
    do
      this.nextEvaluationMs += e;
    while (this.nextEvaluationMs <= t);
  }
  reset() {
    this.acceptedPoints = [], this.previousInput = [], this.nextEvaluationMs = -1, this.lastAcceptMs = -1, this.status = this.makeStatus({
      decisionReason: "not_due"
    });
  }
  setThresholdPx(t) {
    this.thresholdPx = D(
      Number.isFinite(t) ? t : this.thresholdPx,
      Nt,
      ct
    ), this.status = this.makeStatus({
      ...this.status,
      thresholdPx: this.thresholdPx
    });
  }
  setVerificationHz(t) {
    this.verificationHz = D(
      Number.isFinite(t) ? t : this.verificationHz,
      se,
      ie
    ), this.nextEvaluationMs = -1, this.status = this.makeStatus({
      ...this.status,
      verificationHz: this.verificationHz
    });
  }
  setAutoTuningEnabled(t) {
    t && this.calibrationConverged && (this.calibrationConverged = !1, this.convergenceStableCount = 0, this.rigidNoiseHistory = [], this.expressionNoiseHistory = [], this.staticAcceptanceHistory = [], this.decisionHistory = []), this.autoTuningEnabled = t, this.status = this.makeStatus({
      ...this.status,
      autoTuningEnabled: t,
      calibrationConverged: this.calibrationConverged
    });
  }
  collectNoiseSamples(t, e) {
    lt(
      this.rigidNoiseHistory,
      t,
      ne
    ), lt(
      this.expressionNoiseHistory,
      e,
      ne
    );
  }
  tune(t, e) {
    const i = K(
      this.rigidNoiseHistory,
      0.25
    ), o = K(
      this.expressionNoiseHistory,
      0.25
    ), r = Et(
      this.staticAcceptanceHistory
    ), c = Et(
      this.decisionHistory
    );
    let n = D(
      i * 2.2 + 0.5,
      1.8,
      ct
    );
    this.staticAcceptanceHistory.length >= 8 && r > 0.08 && (n = D(
      n + Math.min(
        0.8,
        (r - 0.08) * 2
      ),
      1.8,
      ct
    ));
    const a = D(
      o * 1.6 + 0.35,
      0.9,
      Ot
    );
    if (this.autoTuningEnabled && this.rigidNoiseHistory.length >= ae && this.expressionNoiseHistory.length >= ae) {
      const h = n > this.thresholdPx ? 0.2 : 0.1, f = a > this.expressionThresholdPx ? 0.18 : 0.1;
      this.thresholdPx = D(
        this.thresholdPx + h * (n - this.thresholdPx),
        Nt,
        ct
      ), this.expressionThresholdPx = D(
        this.expressionThresholdPx + f * (a - this.expressionThresholdPx),
        ee,
        Ot
      );
    }
    const l = this.getTuneConfidence(), d = l >= 1 && Math.abs(
      n - this.thresholdPx
    ) <= Ne && Math.abs(
      a - this.expressionThresholdPx
    ) <= Oe;
    return this.autoTuningEnabled && d ? this.convergenceStableCount++ : this.autoTuningEnabled && (this.convergenceStableCount = 0), this.autoTuningEnabled && this.convergenceStableCount >= Mt && (this.calibrationConverged = !0, this.autoTuningEnabled = !1), {
      changed: Math.abs(
        this.thresholdPx - t
      ) >= 0.01 || Math.abs(
        this.expressionThresholdPx - e
      ) >= 0.01,
      thresholdBeforePx: t,
      thresholdAfterPx: this.thresholdPx,
      targetThresholdPx: n,
      expressionThresholdBeforePx: e,
      expressionThresholdAfterPx: this.expressionThresholdPx,
      targetExpressionThresholdPx: a,
      noiseFloorPx: i,
      expressionNoiseFloorPx: o,
      staticAcceptRate: r,
      outputUpdateRate: c,
      confidence: l,
      converged: this.calibrationConverged,
      convergenceProgress: this.calibrationConverged ? 1 : Math.min(
        1,
        this.convergenceStableCount / Mt
      )
    };
  }
  evaluate(t, e, i, o) {
    const r = (F = this.thresholdPx, B = this.expressionThresholdPx) => ({
      changed: !1,
      thresholdBeforePx: F,
      thresholdAfterPx: this.thresholdPx,
      targetThresholdPx: this.status.targetThresholdPx,
      expressionThresholdBeforePx: B,
      expressionThresholdAfterPx: this.expressionThresholdPx,
      targetExpressionThresholdPx: this.status.targetExpressionThresholdPx,
      noiseFloorPx: this.status.noiseFloorPx,
      expressionNoiseFloorPx: this.status.expressionNoiseFloorPx,
      staticAcceptRate: this.status.staticAcceptRate,
      outputUpdateRate: this.status.outputUpdateRate,
      confidence: this.getTuneConfidence(),
      converged: this.calibrationConverged,
      convergenceProgress: this.calibrationConverged ? 1 : Math.min(
        1,
        this.convergenceStableCount / Mt
      )
    });
    if (this.acceptedPoints.length !== t.length || this.previousInput.length !== t.length) {
      this.acceptedPoints = Pt(t), this.previousInput = Pt(t), this.lastAcceptMs = o, this.scheduleNext(
        o
      );
      const F = this.buildCoreMeasurements(
        t,
        this.acceptedPoints,
        Math.max(1, e),
        Math.max(1, i),
        0,
        0
      );
      return lt(
        this.decisionHistory,
        !0,
        oe
      ), this.status = this.makeStatus({
        accepted: !0,
        evaluated: !0,
        decisionReason: "first_frame",
        timeSinceLastAcceptMs: 0
      }), {
        accepted: !0,
        evaluated: !0,
        firstFrame: !0,
        points: this.acceptedPoints,
        coreMeasurements: F,
        tuning: r()
      };
    }
    if (this.nextEvaluationMs < 0 && (this.nextEvaluationMs = o), o < this.nextEvaluationMs)
      return this.status = this.makeStatus({
        ...this.status,
        accepted: !1,
        evaluated: !1,
        decisionReason: "not_due",
        timeSinceLastAcceptMs: this.lastAcceptMs >= 0 ? o - this.lastAcceptMs : 0
      }), {
        accepted: !1,
        evaluated: !1,
        firstFrame: !1,
        points: this.acceptedPoints,
        coreMeasurements: [],
        tuning: r()
      };
    this.scheduleNext(
      o
    );
    const c = Math.max(1, e), n = Math.max(1, i), a = this.thresholdPx, l = this.expressionThresholdPx, d = ce(
      t,
      this.acceptedPoints,
      dt,
      c,
      n
    ), h = d.medianDistancePx, f = le(
      t,
      this.acceptedPoints,
      c,
      n,
      d.medianDxPx,
      d.medianDyPx
    ), v = ce(
      t,
      this.previousInput,
      dt,
      c,
      n
    ), m = v.medianDistancePx, P = le(
      t,
      this.previousInput,
      c,
      n,
      v.medianDxPx,
      v.medianDyPx
    ), E = this.calibrationConverged ? this.status.noiseFloorPx : K(
      this.rigidNoiseHistory,
      0.25
    ), M = this.calibrationConverged ? this.status.expressionNoiseFloorPx : K(
      this.expressionNoiseHistory,
      0.25
    ), N = m <= Math.max(
      2.2,
      E * 2
    ) && P <= Math.max(
      1.5,
      M * 2
    );
    let g = !1, u = "hold";
    const H = this.lastAcceptMs >= 0 ? o - this.lastAcceptMs : 0, C = Math.max(
      3.5,
      E * 3
    ), q = Math.max(
      2.5,
      E * 2
    ), w = Math.max(
      1.8,
      M * 1.8
    );
    m >= C ? (g = !0, u = "rigid_fast") : h >= a ? (g = !0, u = "rigid_motion") : f >= l ? (g = !0, u = "expression") : H >= 150 && h >= q ? (g = !0, u = "catch_up") : H >= 150 && f >= w && (g = !0, u = "expression_catch_up"), N && lt(
      this.staticAcceptanceHistory,
      g,
      Re
    ), lt(
      this.decisionHistory,
      g,
      oe
    );
    let I = r(
      a,
      l
    );
    this.autoTuningEnabled && !this.calibrationConverged && (this.collectNoiseSamples(
      m,
      P
    ), I = this.tune(
      a,
      l
    ));
    const Y = this.buildCoreMeasurements(
      t,
      this.acceptedPoints,
      c,
      n,
      d.medianDxPx,
      d.medianDyPx
    );
    g && (this.acceptedPoints = Pt(t), this.lastAcceptMs = o), this.previousInput = Pt(t);
    const $ = this.lastAcceptMs >= 0 ? o - this.lastAcceptMs : 0;
    return this.status = this.makeStatus({
      thresholdPx: this.thresholdPx,
      expressionThresholdPx: this.expressionThresholdPx,
      decisionThresholdPx: a,
      decisionExpressionThresholdPx: l,
      targetThresholdPx: I.targetThresholdPx,
      targetExpressionThresholdPx: I.targetExpressionThresholdPx,
      accepted: g,
      evaluated: !0,
      decisionReason: u,
      rigidSignalPx: h,
      expressionSignalPx: f,
      frameRigidMotionPx: m,
      frameExpressionMotionPx: P,
      noiseFloorPx: I.noiseFloorPx,
      expressionNoiseFloorPx: I.expressionNoiseFloorPx,
      autoTuningEnabled: this.autoTuningEnabled,
      autoTuneConfidence: I.confidence,
      calibrationConverged: this.calibrationConverged,
      convergenceProgress: I.convergenceProgress,
      noiseSampleCount: this.rigidNoiseHistory.length,
      expressionNoiseSampleCount: this.expressionNoiseHistory.length,
      staticLikely: N,
      staticAcceptRate: I.staticAcceptRate,
      outputUpdateRate: I.outputUpdateRate,
      timeSinceLastAcceptMs: $
    }), {
      accepted: g,
      evaluated: !0,
      firstFrame: !1,
      points: this.acceptedPoints,
      coreMeasurements: Y,
      tuning: I
    };
  }
  buildCoreMeasurements(t, e, i, o, r, c) {
    const n = [];
    for (const a of xe) {
      const l = t[a], d = e[a];
      if (!l || !d)
        continue;
      const h = (l[0] - d[0]) * i, f = (l[1] - d[1]) * o, v = dt.includes(a) ? "rigid" : "expression";
      n.push({
        index: a,
        group: v,
        current: re(l),
        acceptedBaseline: re(d),
        dxPx: h,
        dyPx: f,
        distancePx: Math.hypot(
          h,
          f
        ),
        residualAfterRigidTranslationPx: Math.hypot(
          h - r,
          f - c
        )
      });
    }
    return n;
  }
  getStatus() {
    return {
      ...this.status
    };
  }
}
function ke(s) {
  return (s ?? "").replace(/\/$/, "");
}
const He = 1500, Ue = 12, vt = 240;
function Le() {
  return typeof crypto < "u" && crypto.randomUUID ? crypto.randomUUID().replace(/-/g, "") : [
    Date.now().toString(36),
    Math.random().toString(36).slice(2),
    Math.random().toString(36).slice(2)
  ].join("");
}
class Be {
  sessionId = Le();
  startedAt = (/* @__PURE__ */ new Date()).toISOString();
  downloadUrl;
  summaryUrl;
  uploadUrl;
  queue = [];
  sequence = 0;
  stopped = !1;
  flushing = !1;
  timer;
  constructor(t, e = {}) {
    const i = ke(e.baseUrl);
    this.downloadUrl = `${i}/__mask-debug/session/${this.sessionId}.ndjson`, this.summaryUrl = `${i}/__mask-debug/session/${this.sessionId}/summary.json`, this.uploadUrl = `${i}/__mask-debug/log`, this.log("session_start", t), this.timer = window.setInterval(
      () => {
        this.flush();
      },
      He
    );
  }
  getSessionInfo() {
    return {
      sessionId: this.sessionId,
      downloadUrl: this.downloadUrl,
      summaryUrl: this.summaryUrl,
      startedAt: this.startedAt
    };
  }
  log(t, e, i = performance.now()) {
    this.stopped || (this.queue.push({
      seq: this.sequence++,
      type: t,
      wallTime: (/* @__PURE__ */ new Date()).toISOString(),
      perfMs: i,
      data: e
    }), this.queue.length > vt && this.queue.splice(
      0,
      this.queue.length - vt
    ), this.queue.length >= Ue && this.flush());
  }
  async flush() {
    if (this.flushing || this.queue.length === 0)
      return;
    this.flushing = !0;
    const t = this.queue.splice(
      0,
      this.queue.length
    );
    try {
      const e = await fetch(
        this.uploadUrl,
        {
          method: "POST",
          headers: {
            "content-type": "application/json"
          },
          body: JSON.stringify({
            sessionId: this.sessionId,
            records: t
          })
        }
      );
      if (!e.ok)
        throw new Error(
          `debug log upload failed: ${e.status}`
        );
    } catch {
      this.stopped || (this.queue.unshift(...t), this.queue.length > vt && this.queue.splice(
        0,
        this.queue.length - vt
      ));
    } finally {
      this.flushing = !1;
    }
  }
  stop(t) {
    if (this.stopped) return;
    this.log(
      "session_stop",
      t ?? {}
    ), this.stopped = !0, window.clearInterval(this.timer);
    const e = this.queue.splice(
      0,
      this.queue.length
    );
    if (e.length === 0)
      return;
    const i = JSON.stringify({
      sessionId: this.sessionId,
      records: e
    });
    try {
      const o = new Blob(
        [i],
        {
          type: "application/json"
        }
      );
      if (navigator.sendBeacon(
        this.uploadUrl,
        o
      ))
        return;
    } catch {
    }
    fetch(
      this.uploadUrl,
      {
        method: "POST",
        headers: {
          "content-type": "application/json"
        },
        body: i
      }
    );
  }
}
function Ve(s, t) {
  return s ? new URL(
    t,
    s
  ).toString() : t;
}
const ze = 3, qe = 1.5, Xe = 15, bt = "mask-runtime-20261020-v9", je = 4e-4, Ge = 4, he = 5e-5, ue = 0.02, de = 0, fe = 30, Se = 2, Me = 10, ht = 7e3, We = "mindar-face-three", Ke = "three", Ye = "https://cdn.jsdelivr.net/gh/hiukim/mind-ar-js@1.2.5/examples/face-tracking/assets/sparkar/face-mask.png", $e = 120, Bt = "video-town-mask-calibration-v1";
function Je(s, t, e) {
  return [
    s || "default-camera",
    `${t}x${e}`
  ].join(":");
}
function Ze(s) {
  try {
    const t = localStorage.getItem(
      Bt
    );
    if (!t) return null;
    const i = JSON.parse(t)[s];
    return !i || !Number.isFinite(
      i.thresholdPx
    ) || !Number.isFinite(
      i.expressionThresholdPx
    ) ? null : i;
  } catch {
    return null;
  }
}
function Qe(s, t) {
  try {
    const e = localStorage.getItem(
      Bt
    ), i = e ? JSON.parse(e) : {};
    i[s] = t, localStorage.setItem(
      Bt,
      JSON.stringify(i)
    );
  } catch {
  }
}
const ts = [
  15e-5,
  2e-4,
  3e-4,
  4e-4,
  5e-4,
  7e-4,
  1e-3
], es = [
  2,
  3,
  4,
  5,
  6,
  8
], ss = 36, pe = 24, is = 8, ge = 3, ns = 1e-3;
function _t(s, t) {
  if (s.length === 0) return 0;
  const e = [...s].sort(
    (n, a) => n - a
  ), i = Math.max(
    0,
    Math.min(1, t)
  ) * (e.length - 1), o = Math.floor(i), r = Math.ceil(i);
  if (o === r)
    return e[o];
  const c = i - o;
  return e[o] * (1 - c) + e[r] * c;
}
function Tt(s) {
  return _t(
    s,
    0.5
  );
}
function kt(s, t, e) {
  let i = 0, o = 0;
  for (let r = 0; r < s.length; r++) {
    const c = Math.max(
      1e-4,
      e[r] ?? 1e-4
    ), n = ((s[r] ?? 0) - (t[r] ?? 0)) / c;
    i += n * n, o++;
  }
  return Math.sqrt(
    i / Math.max(1, o)
  );
}
function os(s, t, e) {
  const i = [];
  let o = null, r = null, c = null;
  for (const n of s) {
    const a = n.faceMatrix;
    if (o === null || r === null || c === null) {
      const m = [...a];
      i.push(m), o = m, r = a.map(() => 0), c = n.timestampMs;
      continue;
    }
    const l = Math.max(
      1e-3,
      n.timestampMs - c
    ), d = 2 * Math.PI * ns * l, h = d / (d + 1), f = new Array(
      a.length
    ), v = new Array(
      a.length
    );
    for (let m = 0; m < a.length; m++) {
      const P = ((a[m] ?? 0) - (o[m] ?? 0)) / l, E = h * P + (1 - h) * (r[m] ?? 0), M = t + e * Math.abs(E), N = 2 * Math.PI * M * l, g = N / (N + 1);
      f[m] = g * (a[m] ?? 0) + (1 - g) * (o[m] ?? 0), v[m] = E;
    }
    i.push(f), o = f, r = v, c = n.timestampMs;
  }
  return i;
}
class as {
  samples = [];
  sinceLastSearch = 0;
  stableSearches = 0;
  lastBestKey = "";
  status;
  constructor(t, e) {
    this.status = {
      minCutOff: t,
      beta: e,
      converged: !1,
      progress: 0,
      score: Number.POSITIVE_INFINITY,
      sampleCount: 0
    };
  }
  resetWindow() {
    this.status.converged || (this.samples = [], this.sinceLastSearch = 0, this.stableSearches = 0, this.lastBestKey = "", this.status = {
      ...this.status,
      progress: 0,
      sampleCount: 0
    });
  }
  getStatus() {
    return {
      ...this.status
    };
  }
  addSample(t, e) {
    if (this.status.converged)
      return null;
    this.samples.push({
      timestampMs: t,
      faceMatrix: [...e]
    }), this.samples.length > ss && this.samples.shift(), this.sinceLastSearch++, this.status.sampleCount = this.samples.length;
    const i = Math.min(
      1,
      this.samples.length / pe
    );
    if (this.status.progress = Math.max(
      this.status.progress,
      i * 0.7
    ), this.samples.length < pe || this.sinceLastSearch < is)
      return null;
    this.sinceLastSearch = 0;
    const o = [];
    for (let m = 1; m < this.samples.length; m++) {
      const P = this.samples[m].faceMatrix, E = this.samples[m - 1].faceMatrix;
      o.push(
        P.map(
          (M, N) => M - (E[N] ?? 0)
        )
      );
    }
    const r = this.samples[0].faceMatrix.map(
      (m, P) => Math.max(
        1e-4,
        _t(
          o.map(
            (E) => Math.abs(
              E[P] ?? 0
            )
          ),
          0.75
        )
      )
    ), c = o.map(
      (m) => kt(
        m,
        m.map(() => 0),
        r
      )
    ), n = _t(
      c,
      0.35
    ), a = _t(
      c,
      0.65
    ), l = Math.max(
      1e-4,
      Tt(
        c.filter(
          (m) => m <= n
        )
      )
    ), d = Math.max(
      1e-4,
      Tt(
        c.filter(
          (m) => m >= a
        )
      )
    );
    let h = null;
    for (const m of ts)
      for (const P of es) {
        const E = os(
          this.samples,
          m,
          P
        ), M = [], N = [];
        for (let w = 1; w < E.length; w++)
          M.push(
            kt(
              E[w],
              E[w - 1],
              r
            )
          ), c[w - 1] >= a && N.push(
            kt(
              E[w],
              this.samples[w].faceMatrix,
              r
            )
          );
        const g = Tt(
          M.filter(
            (w, I) => c[I] <= n
          )
        ), u = Tt(
          N
        ), H = g / l, C = u / d, q = 0.55 * H + 0.45 * C;
        (h === null || q < h.score) && (h = {
          changed: !1,
          minCutOff: m,
          beta: P,
          converged: !1,
          progress: this.status.progress,
          score: q,
          staticJitterRatio: H,
          motionErrorRatio: C
        });
      }
    if (!h)
      return null;
    const f = `${h.minCutOff}:${h.beta}`;
    f === this.lastBestKey ? this.stableSearches++ : (this.lastBestKey = f, this.stableSearches = 1);
    const v = Math.abs(
      h.minCutOff - this.status.minCutOff
    ) > 1e-9 || Math.abs(
      h.beta - this.status.beta
    ) > 1e-9;
    return this.status.minCutOff = h.minCutOff, this.status.beta = h.beta, this.status.score = h.score, this.status.progress = Math.max(
      0.7,
      Math.min(
        1,
        0.7 + 0.3 * (this.stableSearches / ge)
      )
    ), this.stableSearches >= ge && (this.status.converged = !0, this.status.progress = 1), {
      ...h,
      changed: v,
      converged: this.status.converged,
      progress: this.status.progress
    };
  }
}
const ft = 5, pt = 20, rs = 1e3 / 30;
function cs(s) {
  return s.map((t) => [
    t.x,
    t.y,
    t.z
  ]);
}
function ls(s) {
  const t = new Array(
    s.length * 3
  );
  let e = 0;
  for (let i = 0; i < s.length; i++) {
    const o = s[i];
    t[e++] = o.x, t[e++] = o.y, t[e++] = o.z;
  }
  return t;
}
function ut(s) {
  const t = new Array(
    s.length * 3
  );
  let e = 0;
  for (let i = 0; i < s.length; i++) {
    const o = s[i];
    t[e++] = o[0] ?? 0, t[e++] = o[1] ?? 0, t[e++] = o[2] ?? 0;
  }
  return t;
}
function Ht(s) {
  const t = s.matrix?.elements;
  return t ? Array.from(t) : null;
}
class Ut {
  constructor(t, e) {
    this.maxWindowSize = t, this.velocityScale = e, this.window = Array.from(
      { length: t },
      () => ({
        distance: 0,
        durationMs: 0
      })
    );
  }
  lastValue = 0;
  lastValueScale = 1;
  lastTimestampMs = -1;
  window;
  lowPassInitialized = !1;
  lowPassValue = 0;
  reset() {
    this.lastValue = 0, this.lastValueScale = 1, this.lastTimestampMs = -1, this.window.length = 0;
    for (let t = 0; t < this.maxWindowSize; t++)
      this.window.push({
        distance: 0,
        durationMs: 0
      });
    this.lowPassInitialized = !1, this.lowPassValue = 0;
  }
  apply(t, e, i) {
    if (this.lastTimestampMs >= t)
      return e;
    let o = 1;
    if (this.lastTimestampMs !== -1) {
      const r = e * i - this.lastValue * this.lastValueScale, c = t - this.lastTimestampMs;
      let n = r, a = c;
      const l = (1 + this.window.length) * rs;
      for (const f of this.window) {
        if (a + f.durationMs > l)
          break;
        n += f.distance, a += f.durationMs;
      }
      const d = Math.max(1e-6, a / 1e3), h = n / d;
      o = 1 - 1 / (1 + this.velocityScale * Math.abs(h)), this.window.unshift({
        distance: r,
        durationMs: c
      }), this.window.length > this.maxWindowSize && this.window.pop();
    }
    return this.lastValue = e, this.lastValueScale = i, this.lastTimestampMs = t, this.lowPassInitialized ? (this.lowPassValue = o * e + (1 - o) * this.lowPassValue, this.lowPassValue) : (this.lowPassInitialized = !0, this.lowPassValue = e, e);
  }
}
function yt(s) {
  if (s.length === 0)
    return {
      mean: 0,
      p50: 0,
      p95: 0,
      max: 0
    };
  const t = [...s].sort(
    (i, o) => i - o
  ), e = (i) => {
    const o = Math.max(
      0,
      Math.min(1, i)
    ) * (t.length - 1), r = Math.floor(o), c = Math.ceil(o);
    if (r === c)
      return t[r];
    const n = o - r;
    return t[r] * (1 - n) + t[c] * n;
  };
  return {
    mean: s.reduce(
      (i, o) => i + o,
      0
    ) / s.length,
    p50: e(0.5),
    p95: e(0.95),
    max: t[t.length - 1]
  };
}
function Lt(s) {
  return s.map(
    (t) => [
      t[0] ?? 0,
      t[1] ?? 0,
      t[2] ?? 0
    ]
  );
}
function hs(s, t) {
  const e = t[0] ?? 0, i = t[1] ?? 0, o = t[2] ?? 0;
  return [
    (s[0] ?? 1) * e + (s[1] ?? 0) * i + (s[2] ?? 0) * o + (s[3] ?? 0),
    (s[4] ?? 0) * e + (s[5] ?? 1) * i + (s[6] ?? 0) * o + (s[7] ?? 0),
    (s[8] ?? 0) * e + (s[9] ?? 0) * i + (s[10] ?? 1) * o + (s[11] ?? 0)
  ];
}
class us {
  previousInput = [];
  previousOutput = [];
  previousRendered = [];
  reset() {
    this.previousInput = [], this.previousOutput = [], this.previousRendered = [];
  }
  measure(t, e, i, o) {
    const r = Math.max(
      1e-6,
      o
    ), c = e.map(
      (P) => hs(
        i,
        P
      )
    ), n = [], a = [], l = [];
    if (this.previousInput.length === t.length)
      for (let P = 0; P < t.length; P++) {
        const E = t[P], M = this.previousInput[P];
        n.push(
          Math.hypot(
            (E[0] ?? 0) - (M[0] ?? 0),
            (E[1] ?? 0) - (M[1] ?? 0),
            (E[2] ?? 0) - (M[2] ?? 0)
          ) * r
        );
      }
    if (this.previousOutput.length === e.length)
      for (let P = 0; P < e.length; P++) {
        const E = e[P], M = this.previousOutput[P];
        a.push(
          Math.hypot(
            (E[0] ?? 0) - (M[0] ?? 0),
            (E[1] ?? 0) - (M[1] ?? 0),
            (E[2] ?? 0) - (M[2] ?? 0)
          ) * r
        );
      }
    if (this.previousRendered.length === c.length)
      for (let P = 0; P < c.length; P++) {
        const E = c[P], M = this.previousRendered[P];
        l.push(
          Math.hypot(
            (E[0] ?? 0) - (M[0] ?? 0),
            (E[1] ?? 0) - (M[1] ?? 0),
            (E[2] ?? 0) - (M[2] ?? 0)
          ) * r
        );
      }
    const d = yt(
      n
    ), h = yt(
      a
    ), f = yt(
      l
    ), v = d.mean > 1e-9 ? Math.max(
      0,
      Math.min(
        1,
        1 - h.mean / d.mean
      )
    ) : 0, m = h.mean > 1e-9 ? f.mean / h.mean : f.mean > 1e-9 ? Number.POSITIVE_INFINITY : 1;
    return this.previousInput = Lt(
      t
    ), this.previousOutput = Lt(
      e
    ), this.previousRendered = Lt(
      c
    ), {
      inputMotionPx: d,
      geometryOutputMotionPx: h,
      renderedMotionProxyPx: f,
      geometrySuppressionRatio: v,
      renderedVsGeometryRatio: Number.isFinite(
        m
      ) ? m : 999
    };
  }
}
class ds {
  constructor(t) {
    this.thresholdPx = t, this.setThresholdPx(
      t
    );
  }
  heldPoints = [];
  heldCount = 0;
  changedCount = 0;
  decisionDistancePx = {
    mean: 0,
    p50: 0,
    p95: 0,
    max: 0
  };
  setThresholdPx(t) {
    this.thresholdPx = Math.min(
      Me,
      Math.max(
        0,
        Number.isFinite(
          t
        ) ? t : Se
      )
    );
  }
  reset() {
    this.heldPoints = [], this.heldCount = 0, this.changedCount = 0, this.decisionDistancePx = {
      mean: 0,
      p50: 0,
      p95: 0,
      max: 0
    };
  }
  applyMetric(t, e) {
    if (this.heldPoints.length !== t.length)
      return this.heldPoints = t.map(
        (n) => [
          n[0] ?? 0,
          n[1] ?? 0,
          n[2] ?? 0
        ]
      ), this.heldCount = 0, this.changedCount = t.length, this.decisionDistancePx = {
        mean: 0,
        p50: 0,
        p95: 0,
        max: 0
      }, this.heldPoints.map(
        (n) => [...n]
      );
    const i = Math.max(
      1e-6,
      e
    );
    let o = 0, r = 0;
    const c = [];
    for (let n = 0; n < t.length; n++) {
      const a = t[n], l = this.heldPoints[n], d = (a[0] ?? 0) - (l[0] ?? 0), h = (a[1] ?? 0) - (l[1] ?? 0), f = (a[2] ?? 0) - (l[2] ?? 0), v = Math.hypot(
        d,
        h,
        f
      ) * i;
      if (c.push(
        v
      ), v < this.thresholdPx) {
        o++;
        continue;
      }
      r++, l[0] = a[0] ?? 0, l[1] = a[1] ?? 0, l[2] = a[2] ?? 0;
    }
    return this.heldCount = o, this.changedCount = r, this.decisionDistancePx = yt(
      c
    ), this.heldPoints.map(
      (n) => [...n]
    );
  }
  getHeldCount() {
    return this.heldCount;
  }
  getChangedCount() {
    return this.changedCount;
  }
  getDecisionDistancePx() {
    return {
      ...this.decisionDistancePx
    };
  }
  getThresholdPx() {
    return this.thresholdPx;
  }
}
const fs = [
  [234, 454],
  [33, 263],
  [127, 356],
  [10, 152],
  [61, 291]
];
function ps(s, t, e, i) {
  const o = [];
  for (const [c, n] of fs) {
    const a = s[c], l = s[n], d = t[c], h = t[n];
    if (!a || !l || !d || !h)
      continue;
    const f = Math.hypot(
      ((a[0] ?? 0) - (l[0] ?? 0)) * e,
      ((a[1] ?? 0) - (l[1] ?? 0)) * i,
      ((a[2] ?? 0) - (l[2] ?? 0)) * e
    ), v = Math.hypot(
      (d[0] ?? 0) - (h[0] ?? 0),
      (d[1] ?? 0) - (h[1] ?? 0),
      (d[2] ?? 0) - (h[2] ?? 0)
    );
    v > 1e-6 && f > 0 && o.push(
      f / v
    );
  }
  if (o.length === 0)
    return 1;
  o.sort(
    (c, n) => c - n
  );
  const r = Math.floor(
    o.length / 2
  );
  return o.length % 2 === 1 ? o[r] : (o[r - 1] + o[r]) / 2;
}
class gs {
  xFilters = [];
  yFilters = [];
  zFilters = [];
  reset() {
    for (const t of this.xFilters) t.reset();
    for (const t of this.yFilters) t.reset();
    for (const t of this.zFilters) t.reset();
    this.xFilters = [], this.yFilters = [], this.zFilters = [];
  }
  smooth(t, e, i, o) {
    this.ensureFilters(t.length);
    const r = t.map((l) => [
      l.x * i,
      l.y * o,
      l.z * i
    ]), c = this.getObjectScale(r), n = 1 / Math.max(1e-6, c), a = new Array(t.length);
    for (let l = 0; l < t.length; l++) {
      const d = r[l], h = this.xFilters[l].apply(
        e,
        d[0],
        n
      ), f = this.yFilters[l].apply(
        e,
        d[1],
        n
      ), v = this.zFilters[l].apply(
        e,
        d[2],
        n
      );
      a[l] = [
        h / i,
        f / o,
        v / i
      ];
    }
    return a;
  }
  ensureFilters(t) {
    if (this.xFilters.length !== t) {
      this.xFilters = [], this.yFilters = [], this.zFilters = [];
      for (let e = 0; e < t; e++)
        this.xFilters.push(
          new Ut(
            ft,
            pt
          )
        ), this.yFilters.push(
          new Ut(
            ft,
            pt
          )
        ), this.zFilters.push(
          new Ut(
            ft,
            pt
          )
        );
    }
  }
  getObjectScale(t) {
    let e = Number.POSITIVE_INFINITY, i = Number.NEGATIVE_INFINITY, o = Number.POSITIVE_INFINITY, r = Number.NEGATIVE_INFINITY;
    for (const a of t)
      e = Math.min(e, a[0]), i = Math.max(i, a[0]), o = Math.min(o, a[1]), r = Math.max(r, a[1]);
    const c = i - e, n = r - o;
    return (c + n) / 2;
  }
}
async function ms() {
  const [s, t] = await Promise.all([
    import(
      /* @vite-ignore */
      We
    ),
    import(
      /* @vite-ignore */
      Ke
    )
  ]);
  return {
    MindARThree: s.MindARThree,
    THREE: t
  };
}
function xs() {
  const s = document.createElement("div");
  return Object.assign(s.style, {
    position: "fixed",
    left: "-10000px",
    top: "0",
    width: "960px",
    height: "540px",
    overflow: "hidden",
    pointerEvents: "none",
    opacity: "0"
  }), document.body.appendChild(s), s;
}
function Ss(s, t) {
  const e = document.createElement("canvas");
  e.width = s, e.height = t;
  const i = e.getContext("2d");
  if (!i)
    throw new Error(
      "MindAR 얼굴 추적 입력 Canvas를 만들지 못했습니다."
    );
  return {
    canvas: e,
    context: i
  };
}
async function Ms(s, t = {}) {
  const e = s.getVideoTracks()[0];
  if (!e)
    throw new Error(
      "복면 모드에 사용할 카메라 트랙이 없습니다."
    );
  if (!HTMLCanvasElement.prototype.captureStream)
    throw new Error(
      "현재 브라우저는 Canvas 영상 출력을 지원하지 않습니다."
    );
  const i = e.getSettings().deviceId ?? null;
  e.stop();
  const o = xs();
  let r, c, n, a = !1, l = !1;
  try {
    const { MindARThree: d, THREE: h } = await ms(), f = new d({
      container: o,
      userDeviceId: i
    });
    r = f, f.controller.processVideo = () => {
    };
    const { renderer: v, scene: m, camera: P } = f, E = new h.HemisphereLight(
      16777215,
      12303359,
      1
    );
    m.add(E);
    const M = f.addFaceMesh(), N = new h.TextureLoader().load(
      Ye
    );
    M.material.map = N, M.material.transparent = !0, M.material.needsUpdate = !0, m.add(M), await f.start();
    const g = f.video;
    if (!g || g.videoWidth <= 0 || g.videoHeight <= 0)
      throw new Error(
        "MindAR FaceMesh 카메라 영상을 초기화하지 못했습니다."
      );
    const u = f.controller, H = Je(
      i,
      g.videoWidth,
      g.videoHeight
    ), C = Ze(
      H
    ), q = C?.thresholdPx ?? ze, w = C?.expressionThresholdPx ?? qe, I = C?.verificationHz ?? Xe, Y = Number.isFinite(
      C?.oneEuroMinCutOff
    ) ? C.oneEuroMinCutOff : je, $ = Number.isFinite(
      C?.oneEuroBeta
    ) ? C.oneEuroBeta : Ge;
    u.faceMatrixFilter.minCutOff = Y, u.faceMatrixFilter.beta = $, u.faceScaleFilter.minCutOff = Y, u.faceScaleFilter.beta = $, u.faceMatrixFilter.reset(), u.faceScaleFilter.reset();
    const F = new as(
      Y,
      $
    );
    let B = !1;
    const Ct = C ? "saved" : "default";
    n = new Be({
      version: "mask-diagnostics-v2",
      runtimeVersion: bt,
      runtimeFeatures: {
        metricLandmarkDeadband: !0,
        liveDeadbandSlider: !0,
        liveOneEuroSliders: !0,
        frontendWorkerStabilityBacktest: !0,
        stabilityBacktestCaptureMs: ht,
        pointDeadbandEffectLogging: !0,
        loggingContinuesAfterConvergence: !0,
        runtimeProbeEndpoint: !0,
        latestStatusEndpoint: !0
      },
      video: {
        width: g.videoWidth,
        height: g.videoHeight,
        frameRate: g.srcObject?.getVideoTracks()[0]?.getSettings().frameRate ?? null
      },
      smoother: {
        type: "mediapipe-relative-velocity",
        windowSize: ft,
        velocityScale: pt
      },
      oneEuro: {
        filter: "MindAR 1.2.5 OneEuro",
        minCutOff: Y,
        beta: $,
        seed: C?.oneEuroMinCutOff !== void 0 ? "saved" : "log-replay-default",
        autoTune: !0
      },
      gate: {
        thresholdPx: q,
        verificationHz: I,
        initialExpressionThresholdPx: w,
        calibrationSeedSource: Ct,
        savedCalibration: C,
        coreLandmarkIndices: Array.from(
          xe
        ),
        rigidLandmarkIndices: Array.from(
          dt
        ),
        expressionLandmarkIndices: Array.from(
          Vt
        ),
        autoTuning: !0
      }
    }, {
      baseUrl: t.serviceBaseUrl
    }), fetch(
      Ve(
        t.serviceBaseUrl,
        "/__runtime-probe"
      ),
      {
        cache: "no-store"
      }
    ).then(async (p) => {
      const S = await p.json();
      n?.log(
        "runtime_probe",
        {
          clientRuntimeVersion: bt,
          serverRuntimeVersion: S?.runtimeVersion ?? null,
          railwayCommitSha: S?.railwayCommitSha ?? null,
          match: S?.runtimeVersion === bt,
          serverFeatures: S?.features ?? null
        }
      );
    }).catch((p) => {
      n?.log(
        "runtime_probe",
        {
          clientRuntimeVersion: bt,
          serverRuntimeVersion: null,
          match: !1,
          error: p instanceof Error ? p.message : String(p)
        }
      );
    });
    const qt = new gs(), _ = new ds(
      Se
    ), Xt = new us(), x = new De(
      q,
      I,
      w
    ), A = u.flipFace ? Ss(
      g.videoWidth,
      g.videoHeight
    ) : null;
    let jt = 0, It = !1, wt = 0, X = 33.3, st = 30, b = 0, Gt = !1, gt = !0, mt = 0, Wt = null, R = null, xt = null, Ft = !1, At = !1, it = 0;
    try {
      R = new Worker(
        new URL(
          /* @vite-ignore */
          "/assets/MaskStabilityBacktest.worker-Dj12b-1j.js",
          import.meta.url
        ),
        {
          type: "module"
        }
      ), R.onmessage = (p) => {
        if (a)
          return;
        const S = p.data;
        if (S.type === "error") {
          n?.log(
            "stability_backtest_error",
            {
              frameIndex: b,
              message: S.message ?? "unknown worker error",
              sampleCount: S.sampleCount ?? it
            }
          );
          return;
        }
        if (S.type !== "result" || !Number.isFinite(
          S.minCutOff
        ) || !Number.isFinite(
          S.beta
        ) || !Number.isFinite(
          S.pointDeadbandPx
        ))
          return;
        const y = u.faceMatrixFilter.minCutOff, T = u.faceMatrixFilter.beta, nt = _.getThresholdPx(), J = Math.min(
          ue,
          Math.max(
            he,
            S.minCutOff
          )
        ), V = Math.min(
          fe,
          Math.max(
            de,
            S.beta
          )
        ), k = Math.min(
          Me,
          Math.max(
            0,
            S.pointDeadbandPx
          )
        );
        B = !0, u.faceMatrixFilter.minCutOff = J, u.faceMatrixFilter.beta = V, u.faceScaleFilter.minCutOff = J, u.faceScaleFilter.beta = V, _.setThresholdPx(
          k
        ), mt++, At = !0, n?.log(
          "stability_backtest_result",
          {
            frameIndex: b,
            sampleCount: S.sampleCount ?? it,
            captureDurationMs: S.durationMs ?? ht,
            workerComputeMs: S.computeMs ?? null,
            previous: {
              minCutOff: y,
              beta: T,
              pointDeadbandPx: nt
            },
            applied: {
              minCutOff: J,
              beta: V,
              pointDeadbandPx: k
            },
            score: {
              staticJitterRatio: S.staticJitterRatio ?? null,
              motionErrorRatio: S.motionErrorRatio ?? null,
              deadbandJitterRatio: S.deadbandJitterRatio ?? null,
              deadbandMotionErrorRatio: S.deadbandMotionErrorRatio ?? null
            },
            execution: "frontend-web-worker"
          }
        ), R?.terminate(), R = null;
      }, R.onerror = (p) => {
        n?.log(
          "stability_backtest_error",
          {
            frameIndex: b,
            message: p.message,
            execution: "frontend-web-worker"
          }
        );
      };
    } catch (p) {
      n?.log(
        "stability_backtest_error",
        {
          frameIndex: b,
          message: p instanceof Error ? p.message : String(p),
          execution: "frontend-web-worker-init"
        }
      ), R = null;
    }
    const Pe = (p) => {
      if (wt > 0) {
        const S = p - wt;
        X += 0.12 * (S - X), st = 1e3 / Math.max(1, X);
      }
      wt = p;
    };
    l = !0;
    const Kt = async () => {
      if (a || !l)
        return;
      let p = g;
      A && (A.context.clearRect(
        0,
        0,
        A.canvas.width,
        A.canvas.height
      ), A.context.save(), A.context.translate(
        A.canvas.width,
        0
      ), A.context.scale(-1, 1), A.context.drawImage(
        g,
        0,
        0,
        A.canvas.width,
        A.canvas.height
      ), A.context.restore(), p = A.canvas);
      const S = performance.now();
      try {
        const y = await u.faceMeshHelper.detect(
          p
        );
        if (a || !l)
          return;
        const T = performance.now(), nt = T - S;
        if (Pe(T), b++, !y.faceLandmarks || y.faceLandmarks.length === 0)
          u.lastEstimateResult = null, u.onUpdate({
            hasFace: !1
          }), n?.log(
            "tracking_frame",
            {
              frameIndex: b,
              detected: !1,
              detectDurationMs: nt,
              trackerFps: st,
              trackerFrameIntervalMs: X,
              gate: x.getStatus(),
              renderedFaceMatrix: Ht(
                M
              )
            },
            T
          ), It && T - jt <= $e ? M.visible = !0 : It && (qt.reset(), _.reset(), Xt.reset(), x.reset(), u.faceMatrixFilter.reset(), u.faceScaleFilter.reset(), F.resetWindow(), R && !At && (R.postMessage({
            type: "reset"
          }), xt = null, Ft = !1, it = 0, n?.log(
            "stability_backtest_capture_reset",
            {
              frameIndex: b,
              reason: "face_lost"
            },
            T
          )), M.visible = !1);
        else {
          const J = cs(
            y.faceLandmarks[0]
          ), V = qt.smooth(
            y.faceLandmarks[0],
            T,
            g.videoWidth,
            g.videoHeight
          ), k = u.estimator.estimate(
            J
          ), Z = Date.now(), z = F.addSample(
            Z,
            k.faceMatrix
          );
          z && (z.changed && !B && (u.faceMatrixFilter.minCutOff = z.minCutOff, u.faceMatrixFilter.beta = z.beta, u.faceScaleFilter.minCutOff = z.minCutOff, u.faceScaleFilter.beta = z.beta), n?.log(
            "one_euro_tune",
            {
              frameIndex: b,
              ...z,
              manualOverride: B,
              appliedToLiveFilter: z.changed && !B
            },
            T
          ));
          const we = u.faceMatrixFilter.filter(
            Z,
            k.faceMatrix
          ), Fe = u.faceScaleFilter.filter(
            Z,
            [k.faceScale]
          )[0], ot = {
            metricLandmarks: k.metricLandmarks,
            faceMatrix: we,
            faceScale: Fe,
            blendshapes: y.faceBlendshapes?.[0]
          };
          u.lastEstimateResult = ot, u.onUpdate({
            hasFace: !0,
            estimateResult: ot
          });
          const L = u.estimator.estimate(
            V
          );
          L.blendshapes = y.faceBlendshapes?.[0];
          const at = ps(
            V,
            L.metricLandmarks,
            g.videoWidth,
            g.videoHeight
          );
          if (R && !Ft && !At) {
            xt === null && (xt = Z, n?.log(
              "stability_backtest_capture_start",
              {
                frameIndex: b,
                captureMs: ht,
                execution: "frontend-web-worker"
              },
              T
            ));
            const O = Z - xt;
            if (O <= ht) {
              const G = new Float32Array(
                k.faceMatrix
              ), W = new Float32Array(
                L.metricLandmarks.length * 3
              );
              let et = 0;
              for (const Rt of L.metricLandmarks)
                W[et++] = Rt[0] ?? 0, W[et++] = Rt[1] ?? 0, W[et++] = Rt[2] ?? 0;
              R.postMessage(
                {
                  type: "sample",
                  timestampMs: Z,
                  pixelsPerMetricUnit: at,
                  faceMatrixBuffer: G.buffer,
                  metricLandmarksBuffer: W.buffer
                },
                [
                  G.buffer,
                  W.buffer
                ]
              ), it++;
            }
            O >= ht && (Ft = !0, R.postMessage({
              type: "optimize"
            }), n?.log(
              "stability_backtest_capture_end",
              {
                frameIndex: b,
                captureElapsedMs: O,
                sampleCount: it,
                execution: "frontend-web-worker"
              },
              T
            ));
          }
          const Q = _.applyMetric(
            L.metricLandmarks,
            at
          ), Zt = Xt.measure(
            L.metricLandmarks,
            Q,
            ot.faceMatrix,
            at
          );
          Wt = Zt;
          const rt = Q.length, Qt = _.getHeldCount(), te = _.getChangedCount();
          n?.log(
            "point_deadband_effect",
            {
              frameIndex: b,
              revision: mt,
              thresholdPx: _.getThresholdPx(),
              decisionDistancePx: _.getDecisionDistancePx(),
              heldCount: Qt,
              changedCount: te,
              totalPoints: rt,
              heldRatio: rt > 0 ? Qt / rt : 0,
              changedRatio: rt > 0 ? te / rt : 0,
              pixelsPerMetricUnit: at,
              ...Zt,
              stage: "post-estimator-metric"
            },
            T
          );
          for (const O of u.customFaceGeometries)
            O.updatePositions(
              Q
            );
          const Ae = {
            faceScale: L.faceScale,
            faceMatrix: Array.from(
              L.faceMatrix
            ),
            metricLandmarks: ut(
              Q
            )
          }, tt = x.evaluate(
            V,
            g.videoWidth,
            g.videoHeight,
            T
          );
          if (tt.evaluated) {
            gt && tt.tuning.changed && n?.log(
              "auto_tune",
              {
                frameIndex: b,
                tuning: tt.tuning,
                gate: x.getStatus()
              },
              T
            ), gt && n?.log(
              "gate_evaluation",
              {
                frameIndex: b,
                detected: !0,
                detectDurationMs: nt,
                trackerFps: st,
                trackerFrameIntervalMs: X,
                videoWidth: g.videoWidth,
                videoHeight: g.videoHeight,
                rawNormalized: ls(
                  y.faceLandmarks[0]
                ),
                rawPoseInput: ut(
                  J
                ),
                smoothedNormalized: ut(
                  V
                ),
                deformationMetric: ut(
                  L.metricLandmarks
                ),
                deadbandedMetric: ut(
                  Q
                ),
                pointDeadband: {
                  thresholdPx: _.getThresholdPx(),
                  heldCount: _.getHeldCount(),
                  totalPoints: Q.length,
                  pixelsPerMetricUnit: at,
                  stage: "post-estimator-metric"
                },
                gate: {
                  ...x.getStatus(),
                  firstFrame: tt.firstFrame,
                  coreMeasurements: tt.coreMeasurements,
                  tuning: tt.tuning
                },
                appliedEstimate: Ae,
                rawPoseEstimate: {
                  faceScale: k.faceScale,
                  faceMatrix: Array.from(
                    k.faceMatrix
                  )
                },
                livePoseEstimate: {
                  faceScale: ot.faceScale,
                  faceMatrix: Array.from(
                    ot.faceMatrix
                  )
                },
                currentOutputEstimate: u.lastEstimateResult ? {
                  faceScale: u.lastEstimateResult.faceScale,
                  faceMatrix: Array.from(
                    u.lastEstimateResult.faceMatrix
                  )
                } : null,
                oneEuro: F.getStatus(),
                renderedFaceMatrix: Ht(
                  M
                )
              },
              T
            );
            const O = x.getStatus(), G = F.getStatus();
            if (O.calibrationConverged && G.converged && !Gt) {
              Gt = !0;
              const W = (/* @__PURE__ */ new Date()).toISOString(), et = {
                thresholdPx: O.thresholdPx,
                expressionThresholdPx: O.expressionThresholdPx,
                verificationHz: O.verificationHz,
                oneEuroMinCutOff: G.minCutOff,
                oneEuroBeta: G.beta,
                updatedAt: W
              };
              Qe(
                H,
                et
              ), n?.log(
                "calibration_converged",
                {
                  frameIndex: b,
                  calibrationDeviceKey: H,
                  calibrationSeedSource: Ct,
                  calibration: et,
                  trackingStatus: O,
                  oneEuro: G
                },
                T
              ), gt = !1, n?.log(
                "diagnostic_mode_change",
                {
                  frameIndex: b,
                  detailedDiagnosticsEnabled: !1,
                  lightweightEvents: [
                    "point_deadband_effect",
                    "point_deadband_config_change",
                    "tracking_frame"
                  ],
                  reason: "calibration_converged"
                },
                T
              );
            }
          } else gt && n?.log(
            "tracking_tick",
            {
              frameIndex: b,
              detected: !0,
              detectDurationMs: nt,
              trackerFps: st,
              trackerFrameIntervalMs: X,
              gate: x.getStatus(),
              renderedFaceMatrix: Ht(
                M
              )
            },
            T
          );
          jt = T, It = !0, M.visible = !0;
        }
      } finally {
        !a && l && requestAnimationFrame(
          () => void Kt()
        );
      }
    };
    requestAnimationFrame(
      () => void Kt()
    );
    const Yt = Math.min(
      1,
      960 / g.videoWidth,
      540 / g.videoHeight
    ), U = document.createElement("canvas");
    U.width = Math.max(
      320,
      Math.round(
        g.videoWidth * Yt
      )
    ), U.height = Math.max(
      240,
      Math.round(
        g.videoHeight * Yt
      )
    );
    const j = U.getContext(
      "2d",
      {
        alpha: !1,
        desynchronized: !0
      }
    );
    if (!j)
      throw new Error(
        "MindAR FaceMesh 출력 Canvas를 만들지 못했습니다."
      );
    const St = U.captureStream(60).getVideoTracks()[0];
    if (!St)
      throw new Error(
        "MindAR FaceMesh 출력 영상 트랙을 만들지 못했습니다."
      );
    St.contentHint = "motion", c = new MediaStream([
      St,
      ...s.getAudioTracks()
    ]), v.setAnimationLoop(() => {
      a || (v.render(
        m,
        P
      ), j.save(), j.translate(
        U.width,
        0
      ), j.scale(-1, 1), j.drawImage(
        g,
        0,
        0,
        U.width,
        U.height
      ), j.restore(), j.drawImage(
        v.domElement,
        0,
        0,
        U.width,
        U.height
      ));
    });
    const $t = () => ({
      fps: st,
      frameIntervalMs: X,
      smoothing: "mediapipe-relative-velocity",
      windowSize: ft,
      velocityScale: pt,
      globalThresholdPx: x.getStatus().thresholdPx,
      expressionThresholdPx: x.getStatus().expressionThresholdPx,
      targetThresholdPx: x.getStatus().targetThresholdPx,
      targetExpressionThresholdPx: x.getStatus().targetExpressionThresholdPx,
      verificationHz: x.getStatus().verificationHz,
      gateAccepted: x.getStatus().accepted,
      gateReason: x.getStatus().decisionReason,
      rigidSignalPx: x.getStatus().rigidSignalPx,
      expressionSignalPx: x.getStatus().expressionSignalPx,
      frameRigidMotionPx: x.getStatus().frameRigidMotionPx,
      frameExpressionMotionPx: x.getStatus().frameExpressionMotionPx,
      noiseFloorPx: x.getStatus().noiseFloorPx,
      expressionNoiseFloorPx: x.getStatus().expressionNoiseFloorPx,
      autoTuningEnabled: x.getStatus().autoTuningEnabled,
      autoTuneConfidence: x.getStatus().autoTuneConfidence,
      calibrationConverged: x.getStatus().calibrationConverged && F.getStatus().converged,
      convergenceProgress: Math.min(
        x.getStatus().convergenceProgress,
        F.getStatus().progress
      ),
      oneEuroMinCutOff: u.faceMatrixFilter.minCutOff,
      oneEuroBeta: u.faceMatrixFilter.beta,
      oneEuroConverged: F.getStatus().converged,
      oneEuroConvergenceProgress: F.getStatus().progress,
      oneEuroScore: F.getStatus().score,
      pointDeadbandPx: _.getThresholdPx(),
      pointDeadbandHeldCount: _.getHeldCount(),
      calibrationSeedSource: Ct,
      staticAcceptRate: x.getStatus().staticAcceptRate,
      outputUpdateRate: x.getStatus().outputUpdateRate,
      timeSinceLastAcceptMs: x.getStatus().timeSinceLastAcceptMs
    }), Ee = (p) => {
      x.setThresholdPx(
        p
      ), n?.log(
        "config_change",
        {
          globalThresholdPx: x.getStatus().thresholdPx,
          verificationHz: x.getStatus().verificationHz
        }
      );
    }, ve = (p) => {
      const S = _.getThresholdPx();
      _.setThresholdPx(
        p
      ), mt++, n?.log(
        "point_deadband_config_change",
        {
          frameIndex: b,
          revision: mt,
          fromPx: S,
          requestedPx: p,
          toPx: _.getThresholdPx(),
          heldCountBeforeChange: _.getHeldCount(),
          changedCountBeforeChange: _.getChangedCount(),
          decisionDistanceBeforeChangePx: _.getDecisionDistancePx(),
          effectBeforeChange: Wt,
          stage: "post-estimator-metric"
        }
      );
    }, be = (p) => {
      const S = u.faceMatrixFilter.minCutOff, y = Math.min(
        ue,
        Math.max(
          he,
          Number.isFinite(p) ? p : S
        )
      );
      B = !0, u.faceMatrixFilter.minCutOff = y, u.faceScaleFilter.minCutOff = y, n?.log(
        "one_euro_config_change",
        {
          frameIndex: b,
          parameter: "minCutOff",
          from: S,
          requested: p,
          to: y,
          beta: u.faceMatrixFilter.beta,
          manualOverride: !0
        }
      );
    }, Te = (p) => {
      const S = u.faceMatrixFilter.beta, y = Math.min(
        fe,
        Math.max(
          de,
          Number.isFinite(p) ? p : S
        )
      );
      B = !0, u.faceMatrixFilter.beta = y, u.faceScaleFilter.beta = y, n?.log(
        "one_euro_config_change",
        {
          frameIndex: b,
          parameter: "beta",
          from: S,
          requested: p,
          to: y,
          minCutOff: u.faceMatrixFilter.minCutOff,
          manualOverride: !0
        }
      );
    }, _e = (p) => {
      x.setVerificationHz(
        p
      ), n?.log(
        "config_change",
        {
          globalThresholdPx: x.getStatus().thresholdPx,
          verificationHz: x.getStatus().verificationHz,
          autoTuningEnabled: x.getStatus().autoTuningEnabled
        }
      );
    }, ye = (p) => {
      x.setAutoTuningEnabled(
        p
      ), n?.log(
        "config_change",
        {
          globalThresholdPx: x.getStatus().thresholdPx,
          expressionThresholdPx: x.getStatus().expressionThresholdPx,
          verificationHz: x.getStatus().verificationHz,
          autoTuningEnabled: p
        }
      );
    }, Ce = () => n.getSessionInfo(), Ie = async () => {
      await n?.flush();
    }, Jt = () => {
      if (!a) {
        a = !0, l = !1, R?.terminate(), R = null, n?.stop({
          trackingFrameIndex: b,
          trackingStatus: $t()
        });
        try {
          v.setAnimationLoop(null);
        } catch {
        }
        try {
          f.stop();
        } catch {
        }
        c?.getVideoTracks().forEach((p) => {
          p.readyState !== "ended" && p.stop();
        }), s.getAudioTracks().forEach((p) => {
          p.readyState !== "ended" && p.stop();
        });
        try {
          v.dispose?.();
        } catch {
        }
        o.remove();
      }
    };
    return St.addEventListener(
      "ended",
      Jt,
      { once: !0 }
    ), {
      stream: c,
      stop: Jt,
      setGlobalThresholdPx: Ee,
      setPointDeadbandPx: ve,
      setOneEuroMinCutOff: be,
      setOneEuroBeta: Te,
      setVerificationHz: _e,
      setAutoTuningEnabled: ye,
      getTrackingStatus: $t,
      getDebugSession: Ce,
      flushDebugSession: Ie
    };
  } catch (d) {
    a = !0, l = !1, n?.stop({
      error: d instanceof Error ? d.message : String(d)
    });
    try {
      r?.renderer.setAnimationLoop(
        null
      );
    } catch {
    }
    try {
      r?.stop();
    } catch {
    }
    throw s.getAudioTracks().forEach((h) => {
      h.readyState !== "ended" && h.stop();
    }), o.remove(), d;
  }
}
const Ps = "1.0.0";
function Es() {
  try {
    const s = new URL(import.meta.url);
    if (s.protocol === "http:" || s.protocol === "https:")
      return s.origin;
  } catch {
  }
  return typeof window > "u" ? "" : window.location.origin;
}
function me(s, t) {
  if (s === !1)
    return !1;
  const e = typeof s == "object" ? { ...s } : {};
  return t && (e.deviceId = {
    exact: t
  }), e;
}
class vs {
  constructor(t, e) {
    this.options = t, this.diagnosticsBaseUrl = e, this.currentMode = t.mode ?? "original";
  }
  currentStream;
  currentMode;
  maskController;
  stopped = !1;
  get stream() {
    return this.currentStream;
  }
  get mode() {
    return this.currentMode;
  }
  async start() {
    return await this.acquire(this.currentMode), this;
  }
  async setMode(t) {
    if (this.stopped)
      throw new Error(
        "이미 종료된 VideoCore 카메라 세션입니다."
      );
    return t === this.currentMode && this.currentStream ? this.currentStream : (await this.acquire(t), this.currentStream);
  }
  enableMask() {
    return this.setMode("mask");
  }
  disableMask() {
    return this.setMode("original");
  }
  async replaceVideoTrack(t) {
    const e = this.currentStream.getVideoTracks()[0];
    if (!e)
      throw new Error(
        "교체할 영상 트랙이 없습니다."
      );
    await t.replaceTrack(e);
  }
  async replaceAudioTrack(t) {
    const e = this.currentStream.getAudioTracks()[0];
    await t.replaceTrack(
      e ?? null
    );
  }
  getTrackingStatus() {
    return this.maskController?.getTrackingStatus() ?? null;
  }
  stop() {
    this.stopped || (this.stopped = !0, this.maskController?.stop(), this.maskController = void 0, this.currentStream?.getTracks().forEach((t) => {
      t.readyState !== "ended" && t.stop();
    }));
  }
  async acquire(t) {
    this.maskController?.stop(), this.maskController = void 0, this.currentStream?.getTracks().forEach((i) => {
      i.readyState !== "ended" && i.stop();
    });
    const e = await navigator.mediaDevices.getUserMedia({
      video: me(
        this.options.video ?? {
          width: {
            ideal: 1280
          },
          height: {
            ideal: 720
          },
          facingMode: "user"
        },
        this.options.cameraId
      ),
      audio: me(
        this.options.audio ?? {
          echoCancellation: !0,
          noiseSuppression: !0,
          autoGainControl: !0
        },
        this.options.microphoneId
      )
    });
    try {
      if (t === "mask") {
        const i = await Ms(
          e,
          {
            serviceBaseUrl: this.diagnosticsBaseUrl
          }
        );
        this.maskController = i, this.currentStream = i.stream;
      } else
        this.currentStream = e;
      this.currentMode = t, this.options.onStreamChanged?.(
        this.currentStream,
        this.currentMode
      );
    } catch (i) {
      throw e.getTracks().forEach((o) => {
        o.readyState !== "ended" && o.stop();
      }), i;
    }
  }
}
class zt {
  version = Ps;
  diagnosticsBaseUrl;
  constructor(t = {}) {
    this.diagnosticsBaseUrl = t.diagnosticsBaseUrl ?? Es();
  }
  static async create(t = {}) {
    return new zt(t);
  }
  async openCamera(t = {}) {
    return new vs(
      t,
      this.diagnosticsBaseUrl
    ).start();
  }
  async listDevices() {
    return navigator.mediaDevices.enumerateDevices();
  }
}
async function Ts(s = {}) {
  return zt.create(s);
}
export {
  Xe as DEFAULT_GATE_VERIFICATION_HZ,
  ze as DEFAULT_GLOBAL_THRESHOLD_PX,
  Ge as DEFAULT_ONE_EURO_BETA,
  je as DEFAULT_ONE_EURO_MIN_CUTOFF,
  Se as DEFAULT_POINT_DEADBAND_3D_PX,
  bt as MASK_RUNTIME_VERSION,
  Ps as VIDEO_CORE_SDK_VERSION,
  zt as VideoCore,
  Ms as createMaskedCameraStream,
  Ts as createVideoCore
};
//# sourceMappingURL=video-core.esm.js.map
