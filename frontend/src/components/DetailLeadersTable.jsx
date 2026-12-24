import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';
import KorBadge from './KorBadge';
import PlayerAvatar from './PlayerAvatar';
import StateBox from './StateBox';
import { POSITION_LABEL } from '../utils/countries';
import { seasonText } from '../utils/leagues';
import { DETAIL_RECORDS } from '../utils/playerRecords';
import { hasPlayerPage, playerHref, rowClick } from '../utils/playerLink';

/*
 * 선수 세부 기록 순위 (API-Football 에서 받아 둔 기록): 평점 · 태클 · 가로채기 · 블록 · 경합 승리 · 드리블 · 키패스 ·
 * 유효 슈팅 · 선방 · 경고. 순위 화면 "통계 → 선수 기록"에서 득점 · 도움 · 공격포인트 옆 칩으로 고름
 */

/** 값 표시: 평점은 소수 둘째 자리, 나머지는 정수 */
const show = (key, v) => (v == null ? '-' : key === 'rating' ? v.toFixed(2) : Math.round(v));

/** "3시간 전" 같은 상대 시각 */
function ago(iso) {
  if (!iso) return null;
  const min = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 60000));
  if (min < 60) return `${min}분 전`;
  if (min < 60 * 24) return `${Math.round(min / 60)}시간 전`;
  return `${Math.round(min / 60 / 24)}일 전`;
}

/** 동기화 상태 안내 (키 없음 · 받는 중 · 플랜 제한 오류) */
function StatusNote({ status, empty }) {
  if (!status) return null;
  if (!status.keyConfigured) {
    return (
      <p className="detail-notice">
        세부 기록은 <strong>API-Football</strong> 무료 키를 넣으면 볼 수 있어요. 서버 설정의 <code>apifootball.key</code>
        (또는 환경변수 <code>API_FOOTBALL_KEY</code>)에 키를 넣고 서버를 다시 켜면, 15분 뒤부터 리그별로 조금씩 받아 와요.
      </p>
    );
  }
  if (!status.enabled) return <p className="detail-notice">이 대회는 세부 기록을 받도록 연결돼 있지 않아요.</p>;
  if (status.error) {
    return (
      <p className="detail-notice is-error">
        세부 기록을 받지 못했어요: <span className="muted">{status.error}</span>
        <br />무료 플랜에서 이 시즌을 열어 주지 않으면 이런 안내가 나와요. 서버 설정 <code>apifootball.season</code> 을 오류에 나온 범위 안으로 바꾸면 돼요.
      </p>
    );
  }
  if (status.progress != null) return <p className="detail-notice">선수 기록을 받는 중이에요 ({status.progress}%). 무료 플랜은 하루 요청 수가 적어서 몇 시간에 걸쳐 채워져요.</p>;
  if (empty) return <p className="detail-notice">아직 받은 세부 기록이 없어요. 리그 순서대로 받고 있어서 하루 이틀 걸릴 수 있어요.</p>;
  return null;
}

/** 선수 사진 + 이름 (사이트 선수와 이어졌으면 선수 정보 화면 · 한글 이름, 아니면 이름으로 선수 검색) */
function PlayerCell({ row }) {
  return (
    <span className="leaders-player">
      <PlayerAvatar src={row.photoUrl} focus={row.photoFocus} name={row.name} role={row.role} size={38} />
      <span className="leaders-player__line">
        <Link to={playerHref(row)} title={hasPlayerPage(row) ? '선수 정보 보기' : '선수 검색으로 찾기'}>{row.name}</Link>
        {row.korean && <KorBadge />}
      </span>
      {row.koreanName && <span className="muted small">{row.koreanName}</span>}
      {row.team?.name && <span className="leaders-player__team muted small">{row.team.name}</span>}
    </span>
  );
}

/** 세부 기록 순위표 (record: DETAIL_RECORDS 의 key, role: GK · DF · MF · FW 또는 null) */
export default function DetailLeadersTable({ league, record, role }) {
  const navigate = useNavigate();
  const meta = DETAIL_RECORDS.find((r) => r.key === record) ?? DETAIL_RECORDS[0];
  const { data, loading, error } = useAsync(
    () => (league ? api.playerStats(league.id, meta.key, role) : Promise.resolve(null)), [league?.id, meta.key, role]);
  const rows = data?.rows ?? [];
  const roleLabel = POSITION_LABEL[role];
  const title = `${roleLabel ? `${roleLabel} ` : ''}${meta.label} 순위`;
  const isRating = meta.key === 'rating';
  // 무료 플랜은 지난 시즌만 받을 수 있어서, 순위표의 이번 시즌보다 이전 기록이면 눈에 띄게 알려 줌
  const oldSeason = data?.season != null && data?.currentSeason != null && data.season < data.currentSeason;
  const seasonLabel = seasonText(data?.season, league?.externalId);

  return (
    <section className="card leaders" aria-label={`${league?.name ?? ''} ${title}`}>
      <StatusNote status={data?.status} empty={!rows.length} />
      <StateBox loading={loading} error={error} empty={!rows.length}
                emptyText={data?.season ? `${roleLabel ?? ''} ${meta.label} 기록이 있는 선수가 아직 없어요.` : '세부 기록이 아직 없어요.'}>
        <div className="leaders__head">
          <h2 className="h3">{league?.name} {title}</h2>
          {oldSeason
            ? <span className="detail-season" title="API-Football 무료 플랜은 지난 시즌 기록만 받을 수 있어요">{seasonLabel} 기록</span>
            : <span className="muted small">{seasonLabel}</span>}
        </div>
        {oldSeason && (
          <p className="detail-notice">
            세부 기록은 API-Football 무료 플랜이 열어 둔 가장 최근 시즌인 <strong>{seasonLabel}</strong> 기록이에요.
            팀 순위 · 득점 · 도움(이번 시즌)과 시즌이 달라요.
          </p>
        )}

        {data?.koreans?.length > 0 && (
          <div className="kor-strip">
            <span className="kor-strip__label"><KorBadge /> 한국 선수</span>
            <div className="kor-strip__list">
              {data.koreans.map((r) => {
                const body = (
                  <>
                    <span className="kor-strip__name">{r.koreanName || r.name}</span>
                    <strong className="num">{r.rank}위</strong>
                    <span className="muted small">{show(meta.key, r.value)}{meta.unit}</span>
                  </>
                );
                return r.playerId
                  ? <Link key={r.name} to={`/players/${r.playerId}`} className="kor-strip__item">{body}</Link>
                  : <span key={r.name} className="kor-strip__item">{body}</span>;
              })}
            </div>
          </div>
        )}

        <div className="table-wrap">
          <table className="table leaders-table">
            <thead>
              <tr>
                <th>#</th><th className="left">선수</th><th className="left col-team">팀</th><th>경기</th>
                <th className="col-pk" title="출전 시간(분)">출전</th>
                <th className="is-main">{meta.label}</th>
                {!isRating && <th className="col-pg" title={`90분당 ${meta.label}`}>90분당</th>}
                {!isRating && <th className="col-pk" title="평균 평점">평점</th>}
              </tr>
            </thead>
            <tbody>
              {rows.map((r, i) => (
                <tr key={`${r.name}-${i}`} onClick={rowClick(navigate, playerHref(r))}
                    className={['is-clickable', i > 0 && rows[i - 1].rank === r.rank ? 'is-tie' : '', r.korean ? 'is-korean' : ''].filter(Boolean).join(' ')}>
                  <td className="rank-num">{r.rank}</td>
                  <td className="left"><PlayerCell row={r} /></td>
                  <td className="left col-team">
                    {r.team?.name ? <span className="team-cell"><Emblem src={r.team.logoUrl} name={r.team.name} size={20} /><span className="ellipsis">{r.team.name}</span></span> : '-'}
                  </td>
                  <td>{r.appearances ?? '-'}</td>
                  <td className="muted col-pk">{r.minutes != null ? `${r.minutes.toLocaleString()}′` : '-'}</td>
                  <td className="is-main">{show(meta.key, r.value)}</td>
                  {!isRating && <td className="muted col-pg">{r.per90 != null ? r.per90.toFixed(2) : '-'}</td>}
                  {!isRating && <td className="muted col-pk">{r.rating != null ? r.rating.toFixed(2) : '-'}</td>}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="muted small leaders__note">
          {isRating
            ? '평점은 경기 평점의 평균이에요. 리그 최다 출전 시간의 40% 이상 뛴 선수만 순위에 들어요.'
            : `같은 기록이면 출전 시간이 적은 선수가 위에 있어요. 90분당은 출전 시간 90분마다 몇 번인지예요.`}
          {' '}기록 출처: API-Football{data?.status?.syncedAt ? ` · ${ago(data.status.syncedAt)} 갱신` : ''}. 선수 이름은 데이터 제공처 표기라 사이트 선수와 이어지지 않으면 영문으로 나와요.
        </p>
      </StateBox>
    </section>
  );
}
