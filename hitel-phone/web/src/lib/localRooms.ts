// 외부 Communication SDK 대신, 폰 안의 기존 서버(SessionService + rtc:* 메시지)로 공개방을 처리한다.
import { API_BASE_URL, request } from './api';
import { createRealtimeSocket, emitAck, waitForSocketReady } from '../realtime/socket';
import { MediasoupSession } from '../realtime/MediasoupSession';
import type { ConsultationSession, RemoteTile } from '../types';
import type { Socket } from 'socket.io-client';

interface Options {
  token: string;
  onRemote: (tiles: RemoteTile[]) => void;
  onStatus: (status: string) => void;
  onEnded: () => void;
}

export function createLocalRoomSdk({ token, onRemote, onStatus, onEnded }: Options) {
  let socket: Socket | null = null;
  let engine: MediasoupSession | null = null;
  let roomId = '';
  let stream: MediaStream | null = null;
  let mic = true;
  let camera = true;
  let building: Promise<void> | null = null;
  let retry: number | undefined;

  // 통화 연결을 처음부터 다시 만든다. 처음 입장과 끊긴 뒤 복구에 똑같이 쓴다.
  function build(): Promise<void> {
    building ??= (async () => {
      const sock = socket;
      if (!sock || !stream || !roomId) return;
      const old = engine;
      engine = null;
      await old?.dispose(true);
      await emitAck(sock, 'session:join', { sessionId: roomId });
      const next = new MediasoupSession(sock, roomId, onRemote, onStatus, () => { if (engine === next) recover(1000); });
      engine = next;
      try {
        await next.start(stream);
        if (!mic) await next.setMicrophoneEnabled(false);
        if (!camera) await next.setCameraEnabled(false);
      } catch (error) {
        await next.dispose(true);
        if (engine === next) engine = null;
        throw error;
      }
    })().finally(() => { building = null; });
    return building;
  }

  function recover(delay: number) {
    window.clearTimeout(retry);
    if (!roomId) return;
    onStatus('다시 연결하는 중…');
    retry = window.setTimeout(() => {
      if (!roomId || !socket?.connected) return;
      build().catch((error) => {
        if (/not found|closed|full/i.test(String(error?.message))) { void leave(); onEnded(); return; }
        recover(Math.min(delay * 2, 10000));
      });
    }, delay);
  }

  async function leave() {
    const sock = socket, eng = engine, id = roomId;
    roomId = ''; socket = null; engine = null; stream = null;
    window.clearTimeout(retry);
    if (sock?.connected && id) await emitAck(sock, 'session:leave', { sessionId: id }, 4000).catch(() => undefined);
    await eng?.dispose(false);
    sock?.disconnect();
  }

  return {
    listPublicRooms: () => request<ConsultationSession[]>('/public-rooms', {}, token),
    createPublicRoom: (input: { title: string; maxParticipants?: number }) =>
      request<ConsultationSession>('/public-rooms', { method: 'POST', body: JSON.stringify(input) }, token),
    endPublicRoom: (id: string) =>
      request<ConsultationSession>(`/public-rooms/${encodeURIComponent(id)}/end`, { method: 'POST' }, token),
    async joinPublicRoom(id: string, local: MediaStream) {
      await leave();
      mic = camera = true;
      const sock = createRealtimeSocket(API_BASE_URL, token);
      socket = sock; roomId = id; stream = local;
      try {
        await waitForSocketReady(sock);
        await build();
      } catch (error) {
        await leave();
        throw error;
      }
      sock.on('connection:ready', () => recover(300));
      sock.on('disconnect', () => { if (roomId) onStatus('다시 연결하는 중…'); });
      sock.on('session:ended', (p: { session: ConsultationSession }) => { if (p.session.id === roomId) { void leave(); onEnded(); } });
      return {
        isStarted: () => engine?.isStarted() ?? false,
        async replaceLocalTracks(next: MediaStream) { stream = next; await engine?.replaceLocalTracks(next); },
        async setMicrophoneEnabled(v: boolean) { mic = v; await engine?.setMicrophoneEnabled(v); },
        async setCameraEnabled(v: boolean) { camera = v; await engine?.setCameraEnabled(v); },
      };
    },
    leaveRoom: leave,
    dispose: leave,
  };
}
