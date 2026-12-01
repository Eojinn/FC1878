import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';

/**
 * 서버가 /topic/live 로 보내는 경기 변경을 받아 콜백 실행 (실시간 스코어)
 * enabled 가 false 면 연결하지 않음 (경기 알림이 꺼져 있을 때 등)
 */
export function useLiveScores(onUpdate, enabled = true) {
  // 콜백은 늘 최신 것을 부르되, 콜백이 바뀔 때마다 다시 연결하지는 않게
  const callback = useRef(onUpdate);
  useEffect(() => { callback.current = onUpdate; });

  useEffect(() => {
    if (!enabled) return undefined;
    const proto = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const client = new Client({
      brokerURL: `${proto}://${window.location.host}/ws`,
      reconnectDelay: 10000,
      debug: () => {},
    });
    client.onConnect = () => {
      client.subscribe('/topic/live', (msg) => {
        try { callback.current(JSON.parse(msg.body)); } catch { /* ignore */ }
      });
    };
    client.activate();
    return () => { client.deactivate(); };
  }, [enabled]);
}
