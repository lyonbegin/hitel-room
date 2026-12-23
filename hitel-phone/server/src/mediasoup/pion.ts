/**
 * mediasoup 모듈의 자리를 대신하는 연결부.
 * 기존 코드가 쓰던 Worker/Router/Transport/Producer/Consumer 모양을 그대로 제공하고,
 * 실제 패킷 처리는 같은 폰에서 도는 Pion 엔진(Go)에 맡긴다.
 * RTP 형식 계산은 mediasoup 의 ortc 모듈(순수 JS)을 그대로 쓰므로 mediasoup-client 와 호환된다.
 */
import { EventEmitter } from 'events';
import { randomUUID } from 'crypto';
import WebSocket from 'ws';
import * as ortc from 'mediasoup/ortc';
import type { Worker } from 'mediasoup/types';

const TWCC = 'http://www.ietf.org/id/draft-holmer-rmcat-transport-wide-cc-extensions-01';
// 엔진이 처리하는 확장만 협상한다. 화면 회전 확장을 빼면 브라우저가 직접 회전해서 보낸다.
const EXTENSIONS = new Set(['urn:ietf:params:rtp-hdrext:sdes:mid', TWCC]);

class Engine extends EventEmitter {
  private seq = 0;
  private pending = new Map<number, { resolve: (v: any) => void; reject: (e: Error) => void }>();
  private constructor(private readonly ws: WebSocket) {
    super();
    ws.on('message', (raw) => {
      const m = JSON.parse(String(raw));
      const p = this.pending.get(m.id);
      if (!p) return;
      this.pending.delete(m.id);
      if (m.error) p.reject(new Error(m.error));
      else p.resolve(m.result);
    });
    ws.on('close', () => {
      for (const p of this.pending.values()) p.reject(new Error('영상 엔진 연결이 끊겼습니다.'));
      this.pending.clear();
      this.emit('died', new Error('Pion engine disconnected'));
    });
  }

  static async connect(): Promise<Engine> {
    const url = `ws://127.0.0.1:${process.env.ENGINE_PORT ?? 18081}/`;
    for (let i = 0; ; i += 1) {
      try {
        const ws = await new Promise<WebSocket>((resolve, reject) => {
          const s = new WebSocket(url, { headers: { 'x-engine-secret': process.env.ENGINE_SECRET ?? '' } });
          s.once('open', () => { s.removeAllListeners('error'); s.on('error', () => undefined); resolve(s); });
          s.once('error', reject);
        });
        return new Engine(ws);
      } catch (error) {
        if (i % 10 === 0) console.error(`영상 엔진 연결 시도 ${i + 1}: ${(error as any)?.code ?? ''} ${(error as Error)?.message}`);
        if (i >= 240) throw error;
        await new Promise((r) => setTimeout(r, 500));
      }
    }
  }

  call<T = any>(queue: string, method: string, args: Record<string, unknown>): Promise<T> {
    if (this.ws.readyState !== WebSocket.OPEN) return Promise.reject(new Error('영상 엔진이 준비되지 않았습니다.'));
    const id = (this.seq += 1);
    return new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, queue, method, args }));
    });
  }

  send(queue: string, method: string, args: Record<string, unknown>) {
    this.call(queue, method, args).catch(() => undefined);
  }
}

export async function createWorker(_settings?: unknown): Promise<Worker> {
  const engine = await Engine.connect();
  const worker = new EventEmitter() as any;
  engine.on('died', (e) => worker.emit('died', e));
  worker.pid = process.pid;
  worker.close = () => undefined;
  worker.createWebRtcServer = async () => ({ close: () => undefined });
  worker.createRouter = async ({ mediaCodecs }: any) => new PionRouter(engine, mediaCodecs);
  return worker as Worker;
}

class PionRouter {
  readonly id = randomUUID();
  readonly observer = new EventEmitter();
  readonly rtpCapabilities: any;
  readonly producers = new Map<string, PionProducer>();
  private readonly transports = new Set<PionTransport>();
  private closed = false;

  constructor(private readonly engine: Engine, mediaCodecs: any[]) {
    const caps: any = ortc.generateRouterRtpCapabilities(mediaCodecs);
    caps.codecs = caps.codecs.filter((c: any) => !/\/rtx$/i.test(c.mimeType));
    caps.headerExtensions = caps.headerExtensions.filter((e: any) => EXTENSIONS.has(e.uri));
    this.rtpCapabilities = caps;
  }

  canConsume({ producerId, rtpCapabilities }: any) {
    const producer = this.producers.get(producerId);
    if (!producer) return false;
    try {
      const caps = structuredClone(rtpCapabilities);
      ortc.validateAndNormalizeRtpCapabilities(caps);
      return ortc.canConsume(producer.consumableRtpParameters, caps);
    } catch { return false; }
  }

  async createWebRtcTransport({ appData }: any) {
    const id = randomUUID();
    const data = await this.engine.call(id, 'createTransport', { id, direction: appData.direction });
    const transport = new PionTransport(this.engine, this, id, data, appData);
    this.transports.add(transport);
    transport.observer.once('close', () => this.transports.delete(transport));
    return transport;
  }

  close() {
    if (this.closed) return;
    this.closed = true;
    for (const t of [...this.transports]) t.close();
    this.observer.emit('close');
  }
}

class PionTransport {
  readonly observer = new EventEmitter();
  iceParameters: any;
  readonly iceCandidates: any;
  readonly dtlsParameters: any;
  readonly iceServers: any;
  readonly sctpParameters = undefined;
  private readonly children = new Set<{ transportClosed: () => void }>();
  private nextMid = 0;
  private closed = false;

  constructor(readonly engine: Engine, readonly router: PionRouter, readonly id: string, data: any, readonly appData: any) {
    this.iceParameters = data.iceParameters;
    this.iceCandidates = data.iceCandidates;
    this.dtlsParameters = data.dtlsParameters;
    this.iceServers = data.iceServers ?? [];
  }

  async setMaxIncomingBitrate(_bitrate: number) { /* 엔진이 REMB 로 조절한다 */ }

  async connect({ dtlsParameters }: any) {
    const fp = dtlsParameters?.fingerprints?.find((f: any) => f.algorithm === 'sha-256');
    if (!fp) throw new Error('sha-256 fingerprint is required');
    await this.engine.call(this.id, 'connect', { transportId: this.id, fingerprint: fp.value });
  }

  /** 브라우저의 연결 주소. mediasoup(ICE-Lite)에는 없던 단계로, 폰이 먼저 패킷을 보내려면 필요하다. */
  async setRemoteIce(input: { usernameFragment: string; password: string; candidates: string[] }) {
    await this.engine.call(this.id, 'remoteIce', { transportId: this.id, ...input });
  }

  async restartIce() {
    this.iceParameters = await this.engine.call(this.id, 'restartIce', { transportId: this.id });
    return this.iceParameters;
  }

  async produce({ kind, rtpParameters, appData }: any) {
    const params = structuredClone(rtpParameters);
    ortc.validateAndNormalizeRtpParameters(params);
    params.rtcp ??= {};
    params.rtcp.cname ||= randomUUID().slice(0, 8);
    const mapping = ortc.getProducerRtpParametersMapping(params, this.router.rtpCapabilities);
    const consumable = ortc.getConsumableRtpParameters(kind, params, this.router.rtpCapabilities, mapping);
    const codec = params.codecs[0];
    const id = randomUUID();
    await this.engine.call(this.id, 'produce', {
      transportId: this.id, producerId: id, kind, mimeType: codec.mimeType, clockRate: codec.clockRate,
      payloadType: codec.payloadType, ssrc: params.encodings[0]?.ssrc ?? 0,
      twccId: params.headerExtensions?.find((e: any) => e.uri === TWCC)?.id ?? 0,
    });
    const producer = new PionProducer(this, id, kind, appData, consumable, params.rtcp.cname);
    this.router.producers.set(id, producer);
    this.track(producer);
    return producer;
  }

  async consume({ producerId, rtpCapabilities, paused, appData }: any) {
    const producer = this.router.producers.get(producerId);
    if (!producer) throw new Error('Producer not found');
    const caps = structuredClone(rtpCapabilities);
    ortc.validateAndNormalizeRtpCapabilities(caps);
    const rtpParameters: any = ortc.getConsumerRtpParameters({
      consumableRtpParameters: producer.consumableRtpParameters, remoteRtpCapabilities: caps, pipe: false, enableRtx: false,
    } as any);
    rtpParameters.mid = String(this.nextMid++);
    rtpParameters.headerExtensions = [];
    rtpParameters.encodings = [{ ssrc: rtpParameters.encodings[0].ssrc }];
    rtpParameters.rtcp = { cname: producer.cname, reducedSize: true };
    const codec = rtpParameters.codecs[0];
    codec.rtcpFeedback = codec.rtcpFeedback.filter((f: any) => (f.type === 'nack' && f.parameter) || f.type === 'ccm');
    // ortc 는 RTX 를 끄면 재전송 요청(nack)까지 뺀다. 엔진은 같은 SSRC 로 재전송하므로 다시 넣는다.
    if (producer.kind === 'video') codec.rtcpFeedback.push({ type: 'nack', parameter: '' });
    const id = randomUUID();
    await this.engine.call(this.id, 'consume', {
      transportId: this.id, id, producerId, mimeType: codec.mimeType, clockRate: codec.clockRate,
      payloadType: codec.payloadType, ssrc: rtpParameters.encodings[0].ssrc, paused: Boolean(paused),
    });
    const consumer = new PionConsumer(this, producer, id, rtpParameters, appData);
    this.track(consumer);
    return consumer;
  }

  private track(child: PionProducer | PionConsumer) {
    this.children.add(child);
    child.observer.once('close', () => this.children.delete(child));
  }

  close() {
    if (this.closed) return;
    this.closed = true;
    for (const c of [...this.children]) c.transportClosed();
    this.engine.send(this.id, 'closeTransport', { transportId: this.id });
    this.observer.emit('close');
  }
}

class PionProducer extends EventEmitter {
  readonly observer = new EventEmitter();
  readonly type = 'simple';
  paused = false;
  private closed = false;

  constructor(
    private readonly transport: PionTransport, readonly id: string, readonly kind: string,
    readonly appData: any, readonly consumableRtpParameters: any, readonly cname: string,
  ) { super(); }

  async pause() { this.paused = true; await this.transport.engine.call(this.transport.id, 'pauseProducer', { producerId: this.id }); }
  async resume() { this.paused = false; await this.transport.engine.call(this.transport.id, 'resumeProducer', { producerId: this.id }); }

  close() {
    if (this.closed) return;
    this.transport.engine.send(this.transport.id, 'closeProducer', { producerId: this.id });
    this.finish();
  }
  transportClosed() { if (!this.closed) { this.emit('transportclose'); this.finish(); } }
  private finish() {
    this.closed = true;
    this.transport.router.producers.delete(this.id);
    this.observer.emit('close');
  }
}

class PionConsumer extends EventEmitter {
  readonly observer = new EventEmitter();
  readonly type = 'simple';
  readonly kind: string;
  readonly producerId: string;
  private closed = false;

  constructor(
    private readonly transport: PionTransport, private readonly producer: PionProducer,
    readonly id: string, readonly rtpParameters: any, readonly appData: any,
  ) {
    super();
    this.kind = producer.kind;
    this.producerId = producer.id;
    producer.observer.once('close', this.onProducerClose);
  }

  get producerPaused() { return this.producer.paused; }
  async pause() { await this.transport.engine.call(this.transport.id, 'pauseConsumer', { id: this.id }); }
  async resume() { await this.transport.engine.call(this.transport.id, 'resumeConsumer', { id: this.id }); }
  async setPreferredLayers(_layers: unknown) { /* 화질 단계는 아직 하나만 쓴다 */ }

  close() {
    if (this.closed) return;
    this.transport.engine.send(this.transport.id, 'closeConsumer', { id: this.id });
    this.finish();
  }
  transportClosed() { if (!this.closed) { this.emit('transportclose'); this.finish(); } }
  private onProducerClose = () => { if (!this.closed) { this.emit('producerclose'); this.close(); } };
  private finish() {
    this.closed = true;
    this.producer.observer.off('close', this.onProducerClose);
    this.observer.emit('close');
  }
}
