import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import MemberBadge, { TIER_LABEL } from './MemberBadge';
import StateBox from './StateBox';
import { num } from '../utils/format';

/**
 * 뱃지 상점 (내 정보 화면): 승부예측으로 번 포인트로 뱃지를 사고, 산 뱃지 중 하나를 닉네임 옆에 담.
 * 뱃지를 사도 번 포인트(랭킹 점수)는 줄지 않고, 쓸 수 있는 포인트만 줄어듦
 */
export default function BadgeShop() {
  const { refresh } = useAuth();
  const [shop, setShop] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(null);   // 처리 중인 뱃지 code
  const [msg, setMsg] = useState('');
  const [pending, setPending] = useState(null);
  const { hash } = useLocation();
  const loaded = shop != null;   // 구매 확인을 기다리는 뱃지 code (한 번 더 눌러야 삼)

  useEffect(() => {
    let alive = true;
    api.badgeShop().then((s) => { if (alive) setShop(s); }).catch((e) => { if (alive) setError(e); });
    return () => { alive = false; };
  }, []);

  // 헤더 메뉴의 "뱃지 상점"(/me#badges)으로 오면 상점이 그려진 뒤 그 위치로 내려감
  useEffect(() => {
    if (hash !== '#badges' || !loaded) return;
    const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    document.getElementById('badges')?.scrollIntoView({ behavior: reduce ? 'auto' : 'smooth', block: 'start' });
  }, [hash, loaded]);

  /** 사기 · 달기 · 떼기 공통: 상점 상태를 새로 받고, 내 정보(쓸 수 있는 포인트 · 뱃지)도 다시 불러옴 */
  const run = async (code, action, done) => {
    setBusy(code);
    setPending(null);
    setMsg('');
    try {
      setShop(await action());
      setMsg(done);
      refresh?.();
    } catch (e) {
      setMsg(e.message);
    } finally {
      setBusy(null);
    }
  };

  const buy = (b) => run(b.code, () => api.buyBadge(b.code), `${b.emoji} ${b.name} 뱃지를 샀어요.`);

  return (
    <section id="badges" className="card side-card badge-shop" aria-labelledby="badge-shop-title">
      <div className="side-card__head">
        <h2 id="badge-shop-title" className="h3">뱃지 상점</h2>
        {shop && (
          <span className="small">
            쓸 수 있는 포인트 <strong className="num">{num(shop.walletPoint)}P</strong>
          </span>
        )}
      </div>
      <p className="muted small">
        뱃지를 사면 닉네임 옆(커뮤니티 글 · 댓글 · 랭킹)에 달 수 있어요. 뱃지를 사도 랭킹 포인트는 줄지 않아요.
        {shop && ` (번 포인트 ${num(shop.point)}P · 쓴 포인트 ${num(shop.spentPoint)}P)`}
      </p>
      <StateBox loading={!shop && !error} error={error} empty={false}>
        <ul className="badge-grid">
          {shop?.badges.map((b) => {
            const short = !b.owned && shop.walletPoint < b.price;
            return (
              <li key={b.code} className={`badge-card tier-${b.tier}` + (b.equipped ? ' is-equipped' : '') + (b.owned ? ' is-owned' : '')}>
                {b.equipped && <span className="badge-card__state">착용 중</span>}
                {!b.equipped && b.owned && <span className="badge-card__state is-owned">보유</span>}
                <MemberBadge badge={b} size="lg" />
                <span className={`tier-chip tier-${b.tier}`}>{TIER_LABEL[b.tier] || '일반'}</span>
                <strong className="badge-card__name">{b.name}</strong>
                <span className="muted small badge-card__desc">{b.description}</span>
                {b.equipped ? (
                  <button type="button" className="btn btn--ghost btn--sm" disabled={busy != null}
                          onClick={() => run(b.code, () => api.equipBadge(null), '뱃지를 뗐어요.')}>
                    달고 있음 · 떼기
                  </button>
                ) : b.owned ? (
                  <button type="button" className="btn btn--sm" disabled={busy != null}
                          onClick={() => run(b.code, () => api.equipBadge(b.code), `${b.emoji} ${b.name} 뱃지를 달았어요.`)}>
                    달기
                  </button>
                ) : pending === b.code ? (
                  <span className="badge-card__confirm">
                    <button type="button" className="btn btn--primary btn--sm" disabled={busy != null} onClick={() => buy(b)}>
                      {num(b.price)}P 쓰기
                    </button>
                    <button type="button" className="btn btn--ghost btn--sm" onClick={() => setPending(null)}>취소</button>
                  </span>
                ) : (
                  <button type="button" className="btn btn--primary btn--sm" disabled={busy != null || short}
                          title={short ? `${num(b.price - shop.walletPoint)}P가 더 필요해요` : undefined}
                          onClick={() => setPending(b.code)}>
                    {num(b.price)}P{short ? ' · 포인트 부족' : ' 사기'}
                  </button>
                )}
              </li>
            );
          })}
        </ul>
      </StateBox>
      {msg && <p className="small" role="status">{msg}</p>}
    </section>
  );
}
