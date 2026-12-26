import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/api';
import AiReview from '../components/AiReview';
import Emblem from '../components/Emblem';
import FormDots from '../components/FormDots';
import FanRatings from '../components/FanRatings';
import HeadToHead from '../components/HeadToHead';
import MatchLineups from '../components/MatchLineups';
import { findDerby } from '../data/dictionary';
import PredictionCard from '../components/PredictionCard';
import StateBox from '../components/StateBox';
import TeamCompare from '../components/TeamCompare';
import { useAsync } from '../hooks/useAsync';
import { useLiveScores } from '../hooks/useLiveScores';
import AlertButton from '../components/AlertButton';
import MiniScoreButton from '../components/MiniScoreButton';
import { kickoffLabel, roundLabel } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

const STATUS = { SCHEDULED: '경기 전', LIVE: '진행 중', FINISHED: '경기 종료', POSTPONED: '연기', CANCELLED: '취소' };

/** 경기 상세 (스코어, 라인업, 승부예측, 순위 비교, 상대 전적, 팬 평점, AI 리뷰). 실시간 스코어를 받으면 바로 바뀜 */
export default function FixtureDetailPage() {
  const { id } = useParams();
  const { data: f, loading, error, setData } = useAsync(() => api.fixture(id), [id]);
  useLiveScores((u) => { if (String(u.id) === id) setData(u); });
  const [ratingVersion, setRatingVersion] = useState(0);   // 내 평점을 저장하면 AI 리뷰 다시 확인
  usePageTitle(f ? `${f.home.name} vs ${f.away.name}` : '경기 상세');

  return (
    <div className="stack-lg page-narrow">
      <StateBox loading={loading} error={error}>
        {f && (
          <>
            <section className="card scoreboard">
              {(() => {
                const derby = findDerby(f.home.name, f.away.name);
                return derby && (
                  <Link to={`/dictionary?tab=derbies#${derby.id}`} className="derby-badge" title="이 라이벌 매치의 유래 보기">
                    🔥 {derby.name} <span>유래 보기 →</span>
                  </Link>
                );
              })()}
              <p className="muted center">
                <Emblem src={f.league.logoUrl} name={f.league.name} size={20} light /> {f.league.name} · {roundLabel(f.round)} · {kickoffLabel(f.kickoffAt)}
              </p>
              <div className="scoreboard__main">
                <Link to={`/teams/${f.home.id}`} className="pick-card__team team-link" title={`${f.home.name} 팀 정보`}><Emblem src={f.home.logoUrl} name={f.home.name} size={88} /><strong>{f.home.name}</strong><FormDots form={f.home.form} /><span className="muted small">팀 정보 →</span></Link>
                <div className="scoreboard__score">
                  <span>{f.homeScore ?? '-'} : {f.awayScore ?? '-'}</span>
                  <small className={f.status === 'LIVE' ? 'is-live' : 'muted'}>
                    {f.status === 'LIVE' ? `${f.elapsed ?? ''}' 진행 중` : STATUS[f.status]}
                  </small>
                  {f.homePenalty != null && <small className="muted">승부차기 {f.homePenalty} - {f.awayPenalty}</small>}
                </div>
                <Link to={`/teams/${f.away.id}`} className="pick-card__team team-link" title={`${f.away.name} 팀 정보`}><Emblem src={f.away.logoUrl} name={f.away.name} size={88} /><strong>{f.away.name}</strong><FormDots form={f.away.form} /><span className="muted small">팀 정보 →</span></Link>
              </div>
              {(f.status === 'SCHEDULED' || f.status === 'LIVE') && (
                <div className="scoreboard__actions">
                  <AlertButton fixture={f} />
                  <MiniScoreButton fixture={f} />
                </div>
              )}
            </section>
            {f.status === 'FINISHED' && (
              <>
                <AiReview fixtureId={f.id} version={ratingVersion}
                          onGoRatings={() => document.getElementById('fan-ratings')?.scrollIntoView({ behavior: 'smooth', block: 'start' })} />
                <FanRatings fixture={f} onSaved={() => setRatingVersion((v) => v + 1)} />
              </>
            )}
            <MatchLineups fixture={f} />
            <TeamCompare fixture={f} />
            <PredictionCard fixture={f} title="승부예측" large={false} />
            <HeadToHead fixture={f} />
          </>
        )}
      </StateBox>
    </div>
  );
}
