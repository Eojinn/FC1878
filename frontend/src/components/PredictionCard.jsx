import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import { useAsync } from '../hooks/useAsync';
import { kickoffLabel, num, roundLabel } from '../utils/format';
import Emblem from './Emblem';

const DEFAULT_RULES = { win: 10, exactBonus: 20, upsetBonus: 5, upsetPercent: 25, upsetMinTotal: 5 };

/** 스코어 → 승무패 */
export const pickOf = (h, a) => (h > a ? 'HOME' : h < a ? 'AWAY' : 'DRAW');

/** 승무패만 골랐을 때 스코어 칸의 시작 값 */
const SUGGEST = { HOME: { home: 1, away: 0 }, DRAW: { home: 1, away: 1 }, AWAY: { home: 0, away: 1 } };

/** 스코어 입력 (- 숫자 +) */
function Stepper({ label, value, onChange, disabled }) {
  return (
    <div className="score-step">
      <span className="score-step__label">{label}</span>
      <div className="score-step__box">
        <button type="button" aria-label={`${label} 골 줄이기`} disabled={disabled || value <= 0} onClick={() => onChange(value - 1)}>−</button>
        <strong className="num" aria-live="polite">{value}</strong>
        <button type="button" aria-label={`${label} 골 늘리기`} disabled={disabled || value >= 20} onClick={() => onChange(value + 1)}>+</button>
      </div>
    </div>
  );
}

/** 경기가 끝나고 정산된 뒤: 적중 / 실패와 받은 포인트 내역 */
function SettledResult({ s, rules }) {
  if (s.myResult === 'LOSE') {
    return (
      <div className="pick-result is-lose">
        <strong>아쉽게 빗나갔어요</strong>
        <span className="muted small">연속 적중이 처음부터 다시 시작돼요.</span>
      </div>
    );
  }
  const parts = [[`승무패 적중`, rules.win]];
  if (s.myExact) parts.push(['스코어 적중', rules.exactBonus]);
  if (s.myUpset) parts.push(['소수 의견', rules.upsetBonus]);
  if (s.myStreakBonus > 0) parts.push(['연속 적중', s.myStreakBonus]);
  return (
    <div className="pick-result is-win">
      <strong>적중! <span className="num">+{s.myEarned}P</span></strong>
      <div className="pick-result__parts">
        {parts.map(([label, p]) => <span key={label} className="pick-chip">{label} +{p}</span>)}
      </div>
    </div>
  );
}

/**
 * 승무패 + 정확한 스코어 예측 카드
 * large: 크게 (기본), compact: 홈 오른쪽 사이드용 작은 카드 (엠블럼 · 글자 · 버튼을 줄임)
 */
export default function PredictionCard({ fixture, title = '오늘의 승부예측', large = true, compact = false }) {
  const { user, refresh } = useAuth();
  const navigate = useNavigate();
  const { data: stats, setData: setStats } = useAsync(() => api.predictionStats(fixture.id), [fixture.id, user?.id]);
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const [score, setScore] = useState(null);       // 편집 중인 스코어 { home, away }
  const [notice, setNotice] = useState('');

  const open = fixture.status === 'SCHEDULED' && new Date(fixture.kickoffAt + '+09:00') > new Date();
  const s = stats || { total: 0, homePercent: 0, drawPercent: 0, awayPercent: 0, myPick: null };
  const rules = s.rules || DEFAULT_RULES;
  const savedScore = s.myHomeScore != null ? { home: s.myHomeScore, away: s.myAwayScore } : null;

  // 서버에서 받은 내 스코어로 편집 칸 맞추기
  useEffect(() => {
    setScore(savedScore ?? (s.myPick ? SUGGEST[s.myPick] : null));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [s.myPick, s.myHomeScore, s.myAwayScore]);

  /** 예측 보내기 (로그인 안 했으면 로그인 화면으로) */
  const send = async (pick, sc, msg = '') => {
    if (!user) { navigate('/login', { state: { from: window.location.pathname } }); return; }
    setError(''); setNotice(''); setSending(true);
    try { setStats(await api.predict(fixture.id, pick, sc)); setNotice(msg); refresh(); }
    catch (e) { setError(e.message); }
    finally { setSending(false); }
  };

  // 승무패 버튼: 저장된 스코어가 새 선택과 맞으면 유지, 안 맞으면 스코어 예측은 지움
  const choose = (pick) => {
    const keep = savedScore && pickOf(savedScore.home, savedScore.away) === pick ? savedScore : null;
    send(pick, keep, savedScore && !keep ? '승무패를 바꿔서 스코어 예측은 지웠어요.' : '');
  };

  const scorePick = score ? pickOf(score.home, score.away) : null;
  const scoreDirty = score && (!savedScore || savedScore.home !== score.home || savedScore.away !== score.away);
  /** 스코어 예측 저장 (스코어와 다른 승무패를 골랐으면 스코어에 맞춰 바꾸고 알려 줌) */
  const saveScore = () => send(scorePick, score,
    scorePick !== s.myPick ? `스코어에 맞춰 ${scorePick === 'HOME' ? `${fixture.home.name} 승` : scorePick === 'AWAY' ? `${fixture.away.name} 승` : '무승부'}으로 바꿨어요.` : '스코어 예측을 저장했어요.');

  const options = [
    ['HOME', `${fixture.home.name} 승`],
    ['DRAW', '무승부'],
    ['AWAY', `${fixture.away.name} 승`],
  ];

  return (
    <section className={'card pick-card' + (compact ? ' pick-card--compact' : large ? ' pick-card--large' : '')} aria-label={title}>
      <div className="pick-card__head">
        <div>
          <h2 className={compact ? 'h3 titled titled--blue' : 'h2'}>{title}</h2>
          <p className="muted">
            {fixture.league.name} · {roundLabel(fixture.round)} · {kickoffLabel(fixture.kickoffAt)} 킥오프
          </p>
        </div>
        <span className="badge-soft">적중 +{rules.win}P · 스코어 +{rules.exactBonus}P</span>
      </div>

      <div className="pick-card__teams">
        <div className="pick-card__team">
          <Emblem src={fixture.home.logoUrl} name={fixture.home.name} size={compact ? 44 : large ? 80 : 56} />
          <strong>{fixture.home.name}</strong>
        </div>
        <div className="pick-card__vs">
          <span>VS</span>
          <small className="muted">참여 {num(s.total)}명</small>
        </div>
        <div className="pick-card__team">
          <Emblem src={fixture.away.logoUrl} name={fixture.away.name} size={compact ? 44 : large ? 80 : 56} />
          <strong>{fixture.away.name}</strong>
        </div>
      </div>

      <div>
        <div className="ratio" role="img"
             aria-label={`홈 승 ${s.homePercent}%, 무승부 ${s.drawPercent}%, 원정 승 ${s.awayPercent}%`}>
          {s.total === 0 ? <span className="ratio__empty" /> : (
            <>
              <span className="ratio__home" style={{ width: `${s.homePercent}%` }} />
              <span className="ratio__draw" style={{ width: `${s.drawPercent}%` }} />
              <span className="ratio__away" style={{ width: `${s.awayPercent}%` }} />
            </>
          )}
        </div>
        <div className="ratio__labels">
          <span>홈 {s.homePercent}%</span><span className="muted">무 {s.drawPercent}%</span><span>원정 {s.awayPercent}%</span>
        </div>
      </div>

      <div className="pick-card__buttons">
        {options.map(([key, label]) => (
          <button key={key} type="button" disabled={!open || sending} aria-pressed={s.myPick === key}
                  className={'pick-btn' + (s.myPick === key ? ' is-picked' : '')} onClick={() => choose(key)}>
            {label}
          </button>
        ))}
      </div>

      {/* 정확한 스코어 예측: 승무패를 고른 뒤, 킥오프 전까지 */}
      {open && s.myPick && score && (
        <div className="score-pick">
          <div className="score-pick__head">
            <strong>정확한 스코어도 맞혀 보세요</strong>
            <span className="pick-chip">맞히면 +{rules.exactBonus}P 더</span>
          </div>
          <div className="score-pick__row">
            <Stepper label={fixture.home.name} value={score.home} disabled={sending}
                     onChange={(v) => setScore((x) => ({ ...x, home: v }))} />
            <span className="score-pick__colon">:</span>
            <Stepper label={fixture.away.name} value={score.away} disabled={sending}
                     onChange={(v) => setScore((x) => ({ ...x, away: v }))} />
          </div>
          {scoreDirty && scorePick !== s.myPick && (
            <p className="muted small center">이 스코어로 저장하면 승무패도 같이 바뀌어요.</p>
          )}
          <div className="score-pick__actions">
            {savedScore && !scoreDirty
              ? <span className="muted small">저장한 스코어: <strong className="num">{savedScore.home} : {savedScore.away}</strong></span>
              : <button type="button" className="btn btn--primary btn--sm" disabled={sending} onClick={saveScore}>스코어 저장</button>}
            {savedScore && (
              <button type="button" className="btn btn--ghost btn--sm" disabled={sending}
                      onClick={() => send(s.myPick, null, '스코어 예측을 지웠어요.')}>스코어 지우기</button>
            )}
          </div>
        </div>
      )}

      {!open && s.myPick && (
        <p className="pick-mine center">
          내 예측: <strong>{options.find(([k]) => k === s.myPick)?.[1]}</strong>
          {savedScore && <> · <strong className="num">{savedScore.home} : {savedScore.away}</strong></>}
        </p>
      )}
      {!open && (s.myResult === 'WIN' || s.myResult === 'LOSE') && <SettledResult s={s} rules={rules} />}
      {!open && (!s.myResult || s.myResult === 'PENDING') && (
        <p className="muted center">{s.myPick ? '예측이 마감됐어요. 경기가 끝나면 자동으로 정산돼요.' : '예측이 마감된 경기예요.'}</p>
      )}
      {!user && open && <p className="muted center">로그인하면 예측에 참여할 수 있어요.</p>}
      {notice && <p className="muted small center" role="status">{notice}</p>}
      {error && <p className="error-text">{error}</p>}

      <details className="pick-rules">
        <summary>포인트 규칙</summary>
        <ul>
          <li>승무패 적중 <strong>+{rules.win}P</strong></li>
          <li>정확한 스코어까지 적중 <strong>+{rules.exactBonus}P</strong> 추가</li>
          <li>소수 의견 적중 <strong>+{rules.upsetBonus}P</strong> 추가 (참여 {rules.upsetMinTotal}명 이상, 고른 사람이 {rules.upsetPercent}% 미만인 결과)</li>
          <li>연속 적중 보너스: 3연속 <strong>+5P</strong>, 5연속 <strong>+10P</strong>, 10연속부터 5연속마다 <strong>+30P</strong></li>
          <li>승부차기까지 간 경기는 무승부로 정산해요.</li>
        </ul>
        {user && <Link to="/predict/me" className="more">내 예측 기록 보기</Link>}
      </details>
    </section>
  );
}
