import { useMemo } from 'react';
import Emblem from './Emblem';
import { groupLeagues } from '../utils/leagues';

/**
 * 리그 고르기 (순위 · 통계 화면 공통): 리그(정규 시즌)와 대회(챔스 · 월드컵 · 유로)를 줄로 나눠 칩으로 보여 줌.
 * 홈 왼쪽 메뉴와 같은 분류 (주요 대회 = 대회, 나머지 = 리그)
 */
export default function LeaguePicker({ leagues, leagueId, onPick }) {
  const rows = useMemo(() => {
    const groups = groupLeagues(leagues);
    return [
      { key: 'league', label: '리그', leagues: groups.filter((g) => g.key !== 'cup').flatMap((g) => g.leagues) },
      { key: 'cup', label: '대회', leagues: groups.find((g) => g.key === 'cup')?.leagues || [] },
    ].filter((r) => r.leagues.length > 0);
  }, [leagues]);
  return (
    <div className="league-picker">
      {rows.map((row) => (
        <div key={row.key} className="league-picker__row" role="group" aria-label={row.label}>
          <span className={`league-picker__label is-${row.key}`}>{row.label}</span>
          <div className="chips">
            {row.leagues.map((l) => (
              <button key={l.id} type="button" className={'chip chip--emblem' + (l.id === leagueId ? ' is-active' : '')}
                      aria-pressed={l.id === leagueId} onClick={() => onPick(l.id)}>
                <Emblem src={l.logoUrl} name={l.name} size={20} light />{l.name}
              </button>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}
