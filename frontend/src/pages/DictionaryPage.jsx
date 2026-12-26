import { useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import Emblem from '../components/Emblem';
import { useAsync } from '../hooks/useAsync';
import { DERBIES, TERMS, TERM_CATEGORIES, isSameTeam, nameKey } from '../data/dictionary';
import { askAi } from '../utils/askAi';
import { usePageTitle } from '../hooks/usePageTitle';

/*
 * 축구 사전: 용어 · 더비/라이벌 매치 유래.
 * 주소: /dictionary?tab=terms|derbies&q=검색어#항목id
 */

const TERM_BY_ID = Object.fromEntries(TERMS.map((t) => [t.id, t]));
const CATEGORY_LABEL = Object.fromEntries(TERM_CATEGORIES.map((c) => [c.key, c.label]));

/** 검색어가 글자들 중 하나에 들어 있는지 (띄어쓰기 · 대소문자 무시) */
function matches(q, ...texts) {
  if (!q) return true;
  const key = nameKey(q);
  return texts.flat(Infinity).filter((t) => typeof t === 'string').some((t) => nameKey(t).includes(key));
}

/** 다른 탭의 항목으로 이동 (탭 바꾸고 그 카드로 스크롤) */
function scrollToId(id) {
  setTimeout(() => {
    const el = document.getElementById(id);
    if (!el) return;
    el.scrollIntoView({ behavior: 'smooth', block: 'center' });
    el.classList.add('is-flash');
    setTimeout(() => el.classList.remove('is-flash'), 1600);
  }, 60);
}

/** 축구 용어 카드 (설명, 관련 용어 링크, AI에게 묻기) */
function TermCard({ term, onGoTerm }) {
  return (
    <article className="card dict-term" id={`term-${term.id}`}>
      <div className="dict-term__head">
        <h3>{term.ko}</h3>
        <span className="muted small">{term.en}</span>
        <span className="dict-tag">{CATEGORY_LABEL[term.category]}</span>
      </div>
      <p>{term.desc}</p>
      <div className="dict-foot">
        {term.see?.length > 0 && (
          <div className="dict-links">
            <span className="muted small">관련 용어</span>
            {term.see.filter((id) => TERM_BY_ID[id]).map((id) => (
              <button key={id} type="button" className="chip chip--sm" onClick={() => onGoTerm(id)}>{TERM_BY_ID[id].ko}</button>
            ))}
          </div>
        )}
        <button type="button" className="ask-ai-btn" onClick={() => askAi(`'${term.ko}'을(를) 실제 경기 장면 예시를 들어서 더 쉽게 설명해줘`)}>
          AI에게 더 묻기
        </button>
      </div>
    </article>
  );
}

/** 더비 팀 한 개 (사이트에 있는 팀이면 팀 페이지 링크) */
function DerbyTeam({ team, siteTeams }) {
  const site = siteTeams.find((t) => isSameTeam(team, t.name));
  const body = (
    <>
      <Emblem src={site?.logoUrl} name={team.ko} size={36} />
      <span>{team.ko}</span>
    </>
  );
  return site
    ? <Link to={`/teams/${site.id}`} className="dict-team is-link" title={`${team.ko} 팀 정보`}>{body}</Link>
    : <span className="dict-team">{body}</span>;
}

/** 더비 카드 (요약, 펼치면 유래 · 볼거리 · 관련 용어) */
function DerbyCard({ derby, siteTeams, open, onToggle, onGoTerm }) {
  return (
    <article className="card dict-derby" id={`derby-${derby.id}`}>
      <div className="dict-derby__head">
        <div>
          <h3>{derby.name}</h3>
          <span className="muted small">{derby.en} · {derby.country}{derby.since ? ` · ${derby.since}년부터` : ''}</span>
        </div>
      </div>
      <div className="dict-derby__teams">
        <DerbyTeam team={derby.teams[0]} siteTeams={siteTeams} />
        <span className="dict-vs">VS</span>
        <DerbyTeam team={derby.teams[1]} siteTeams={siteTeams} />
      </div>
      <p className="dict-derby__summary">{derby.summary}</p>
      <div className="dict-foot">
        <button type="button" className="dict-more" aria-expanded={open} onClick={onToggle}>
          {open ? '유래 접기 ▴' : '유래 보기 ▾'}
        </button>
        <button type="button" className="ask-ai-btn"
                onClick={() => askAi(`${derby.name}에 대해 알려줘. ${derby.teams[0].ko}와 ${derby.teams[1].ko}의 이번 시즌 순위와 다음 맞대결도 같이`)}>
          AI에게 더 묻기
        </button>
      </div>
      {open && (
        <div className="dict-derby__body">
          <h4>유래</h4>
          {derby.origin.map((p, i) => <p key={i}>{p}</p>)}
          {derby.points?.length > 0 && (
            <>
              <h4>알아 두면 좋은 이야기</h4>
              <ul>{derby.points.map((p, i) => <li key={i}>{p}</li>)}</ul>
            </>
          )}
          {derby.terms?.length > 0 && (
            <div className="dict-links">
              <span className="muted small">관련 용어</span>
              {derby.terms.filter((id) => TERM_BY_ID[id]).map((id) => (
                <button key={id} type="button" className="chip chip--sm" onClick={() => onGoTerm(id)}>{TERM_BY_ID[id].ko}</button>
              ))}
            </div>
          )}
        </div>
      )}
    </article>
  );
}

/** 축구 사전 (용어 · 더비 탭, 분류, 검색) */
export default function DictionaryPage() {
  usePageTitle('축구 사전');
  const [params, setParams] = useSearchParams();
  const location = useLocation();
  const tab = params.get('tab') === 'derbies' ? 'derbies' : 'terms';
  const q = params.get('q') ?? '';
  const [category, setCategory] = useState('all');
  const [openIds, setOpenIds] = useState(() => new Set());
  const { data: siteTeams } = useAsync(() => api.teams().catch(() => []), []);

  /** 주소의 검색 조건 일부를 바꾸기 (값이 비면 뺌) */
  const setParam = (patch) => {
    const next = new URLSearchParams(params);
    Object.entries(patch).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next, { replace: true });
  };

  // 주소 끝 #north-london 처럼 오면 그 더비를 펼치고 스크롤
  useEffect(() => {
    const id = location.hash.replace('#', '');
    if (!id) return;
    if (DERBIES.some((d) => d.id === id)) {
      setOpenIds((s) => new Set(s).add(id));
      scrollToId(`derby-${id}`);
    } else if (TERM_BY_ID[id]) {
      scrollToId(`term-${id}`);
    }
  }, [location.hash]);

  const terms = useMemo(() => TERMS.filter((t) =>
    (category === 'all' || t.category === category) && matches(q, t.ko, t.en, t.desc)), [q, category]);
  const derbies = useMemo(() => DERBIES.filter((d) =>
    matches(q, d.name, d.en, d.country, d.summary, d.teams.map((t) => [t.ko, ...t.en]), d.origin)), [q]);

  /** 관련 용어를 누르면 용어 탭에서 그 카드로 스크롤 */
  const goTerm = (id) => {
    setCategory('all');
    setParam({ tab: 'terms', q: '' });
    scrollToId(`term-${id}`);
  };

  /** 더비 카드 펼치기 / 접기 */
  const toggle = (id) => setOpenIds((s) => {
    const n = new Set(s);
    if (n.has(id)) n.delete(id); else n.add(id);
    return n;
  });

  return (
    <div className="stack page-narrow dict-page">
      <div>
        <h1 className="h1">축구 사전</h1>
        <p className="muted">헷갈리는 축구 용어와, 로즈 더비 · 엘 클라시코 같은 라이벌 매치가 어떻게 생겨났는지 정리했어요.</p>
      </div>

      <div className="dict-toolbar">
        <div className="tb-tabs dict-tabs" role="tablist">
          <button type="button" role="tab" aria-selected={tab === 'terms'} className={'tb-tab' + (tab === 'terms' ? ' is-active' : '')}
                  onClick={() => setParam({ tab: '' })}>용어 <span className="muted">{TERMS.length}</span></button>
          <button type="button" role="tab" aria-selected={tab === 'derbies'} className={'tb-tab' + (tab === 'derbies' ? ' is-active' : '')}
                  onClick={() => setParam({ tab: 'derbies' })}>더비 · 라이벌 <span className="muted">{DERBIES.length}</span></button>
        </div>
        <input className="input-sm dict-search" type="search" value={q} onChange={(e) => setParam({ q: e.target.value })}
               placeholder={tab === 'terms' ? '용어 검색 (예: 오프사이드, xG)' : '더비·팀 검색 (예: 로즈, 아스널)'} aria-label="축구 사전 검색" />
      </div>

      {tab === 'terms' ? (
        <>
          <div className="chips">
            <button type="button" className={'chip chip--sm' + (category === 'all' ? ' is-active' : '')} onClick={() => setCategory('all')}>전체</button>
            {TERM_CATEGORIES.map((c) => (
              <button key={c.key} type="button" className={'chip chip--sm' + (category === c.key ? ' is-active' : '')}
                      onClick={() => setCategory(c.key)}>{c.label}</button>
            ))}
          </div>
          {terms.length === 0 && <p className="muted">"{q}"에 맞는 용어가 없어요.</p>}
          <div className="dict-grid">{terms.map((t) => <TermCard key={t.id} term={t} onGoTerm={goTerm} />)}</div>
        </>
      ) : (
        <>
          {derbies.length === 0 && <p className="muted">"{q}"에 맞는 더비가 없어요.</p>}
          <div className="dict-derbies">
            {derbies.map((d) => (
              <DerbyCard key={d.id} derby={d} siteTeams={siteTeams ?? []} open={openIds.has(d.id) || Boolean(q)}
                         onToggle={() => toggle(d.id)} onGoTerm={goTerm} />
            ))}
          </div>
        </>
      )}
    </div>
  );
}
