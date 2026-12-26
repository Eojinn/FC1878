import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import TacticLibrary from '../components/TacticLibrary';
import Emblem from '../components/Emblem';
import TeamPicker from '../components/TeamPicker';
import TacticPitch from '../components/TacticPitch';
import { useAsync } from '../hooks/useAsync';
import { useHistory } from '../hooks/useHistory';
import { POSITION_LABEL } from '../utils/countries';
import { dateTabs, hhmm } from '../utils/format';
import { positionNumber, slotNumbers } from '../utils/positionNumber';
import { FORMATIONS, PITCH_H, PITCH_W, arrange, formationSlots, placeholderPlayers } from '../utils/formations';
import { STORAGE_KEY, copyText, loadSavedMeta, shareUrl, storeSavedMeta } from '../utils/tacticStorage';
import { usePageTitle } from '../hooks/usePageTitle';

const DRAW_COLORS = ['#FFFFFF', '#FFE45C', '#FF4D63', '#5CC8FF'];
const TEAM_COLORS = ['#D7263D', '#2F6FEB', '#F5F5F5', '#111111', '#7A1F3D', '#6CABDD', '#FDB913', '#1D8F5A'];
const TOOLS = [
  { key: 'move', label: '이동', icon: '✥', hint: '선수·공을 끌어서 옮겨요' },
  { key: 'arrow', label: '패스', icon: '➝', hint: '화살표 (패스·이동)' },
  { key: 'run', label: '침투', icon: '⇢', hint: '점선 화살표 (침투·오프더볼)' },
  { key: 'line', label: '선', icon: '／', hint: '직선 (라인·간격)' },
  { key: 'pen', label: '펜', icon: '✎', hint: '자유롭게 그리기' },
  { key: 'erase', label: '지우개', icon: '⌫', hint: '그린 선을 눌러서 지워요' },
];
const ROLES = ['GK', 'DF', 'MF', 'FW'];

/** 새 팀 기본값 (포메이션대로 선 11명, 유니폼 색) */
function newTeam(side, formation, color, gkColor) {
  return {
    teamId: null, name: side === 'home' ? '홈' : '원정', logoUrl: null, color, gkColor, formation,
    players: arrange(side, formation, placeholderPlayers(side, formation)),
  };
}

/** 처음 전술판 (홈 4-3-3 vs 원정 4-4-2) */
function initialBoard() {
  return {
    numbering: 'position',
    show: 'both',
    teams: { home: newTeam('home', '4-3-3', '#D7263D', '#F2C94C'), away: newTeam('away', '4-4-2', '#2F6FEB', '#3DDC97') },
    ball: { x: PITCH_W / 2, y: PITCH_H / 2 },
    drawings: [],
  };
}

/** 이 브라우저에 저장해 둔 전술판 불러오기 (형식이 맞지 않으면 처음 상태) */
function loadBoard() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY));
    if (saved?.teams?.home?.players && saved?.teams?.away?.players && Array.isArray(saved.drawings)) {
      if (saved.numbering === 'position') return saved;
      // 예전에 저장한 판은 실제 등번호가 들어 있어서, 한 번만 자리별 포지션 번호로 바꿈
      const renumber = (team) => {
        const nums = slotNumbers(team.formation);
        return { ...team, players: team.players.map((p, i) => ({ ...p, number: nums[i] ?? p.number })) };
      };
      return { ...saved, numbering: 'position', teams: { home: renumber(saved.teams.home), away: renumber(saved.teams.away) } };
    }
  } catch { /* 저장된 게 없거나 깨졌으면 새 판 */ }
  return initialBoard();
}

// 등번호는 피치에 놓일 때 자리 번호로 정해짐 (arrange · 교체). 실제 등번호는 shirt 에 따로 (보기 옵션)
const fromSquad = (p) => ({ key: `s${p.id}`, name: p.name, role: p.role, shirt: p.number ?? null });

/** 스쿼드에서 포메이션에 맞게 11명 고르기 (포지션별 등번호 순). 실제 선발과는 다를 수 있음 */
function pickLineup(squad, formation) {
  const need = { GK: 0, DF: 0, MF: 0, FW: 0 };
  formationSlots(formation).forEach((s) => { need[s.role] += 1; });
  const chosen = [];
  ROLES.forEach((role) => chosen.push(...squad.filter((p) => p.role === role).slice(0, need[role])));
  const rest = squad.filter((p) => !chosen.includes(p) && p.role !== 'GK');
  while (chosen.length < 11 && rest.length) chosen.push(rest.shift());
  return chosen.map(fromSquad);
}

/** 판 제목용 요약: "토트넘 4-3-3 vs 아스널 4-4-2" */
function boardTitle(board) {
  const { home, away } = board.teams;
  return board.show === 'both'
    ? `${home.name} ${home.formation}  vs  ${away.name} ${away.formation}`
    : `${board.teams[board.show].name} ${board.teams[board.show].formation}`;
}

/** 피치 SVG → PNG 파일 저장 */
async function savePng(svg, board) {
  const blob = await renderPng(svg, board);
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `fc1878-tactics-${new Date().toISOString().slice(0, 10)}.png`;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1000);
}

/** 피치 SVG → PNG 이미지 (위에 팀 이름·포메이션을 적어서). 게시판에 올릴 때도 씀 */
export async function renderPng(svg, board) {
  const W = 2100;
  const H = Math.round((W * (PITCH_H + 8)) / (PITCH_W + 8));
  const head = 120;
  const clone = svg.cloneNode(true);
  clone.setAttribute('width', W);
  clone.setAttribute('height', H);
  clone.querySelectorAll('[data-export-hide]').forEach((el) => el.remove()); // 선택 표시는 그림에서 뺌
  const url = URL.createObjectURL(new Blob([new XMLSerializer().serializeToString(clone)], { type: 'image/svg+xml' }));
  try {
    const img = await new Promise((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = reject;
      i.src = url;
    });
    const canvas = document.createElement('canvas');
    canvas.width = W;
    canvas.height = H + head;
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#140B0D';
    ctx.fillRect(0, 0, W, H + head);
    const title = boardTitle(board);
    ctx.fillStyle = '#F3E9EB';
    ctx.font = '700 52px "Noto Sans KR", sans-serif';
    ctx.textBaseline = 'middle';
    ctx.fillText(title, 48, head / 2);
    ctx.fillStyle = '#FF4D63';
    ctx.font = '700 36px "Space Grotesk", sans-serif';
    ctx.textAlign = 'right';
    ctx.fillText('FC1878', W - 48, head / 2);
    ctx.drawImage(img, 0, head, W, H);
    return await new Promise((resolve, reject) => canvas.toBlob((b) => (b ? resolve(b) : reject(new Error('이미지를 만들지 못했어요'))), 'image/png'));
  } finally {
    URL.revokeObjectURL(url);
  }
}

/** 경기를 골라서 두 팀으로 시작 */
function MatchPicker({ onPick }) {
  const tabs = useMemo(() => dateTabs(), []);
  const [date, setDate] = useState(tabs[1].iso);
  const { data, loading } = useAsync(() => api.fixtures({ date }), [date]);
  const fixtures = (data ?? []).flatMap((g) => g.fixtures.map((f) => ({ ...f, leagueName: g.league.name })));
  return (
    <section className="card tb-match" aria-label="경기로 시작">
      <div className="tb-match__head">
        <strong>경기로 시작</strong>
        <div className="chips">
          {tabs.map((t) => (
            <button key={t.iso} type="button" className={'chip chip--sm' + (date === t.iso ? ' is-active' : '')}
                    onClick={() => setDate(t.iso)}>{t.label} <span className="muted">{t.short}</span></button>
          ))}
        </div>
      </div>
      <div className="tb-match__list">
        {loading && <span className="muted small">불러오는 중…</span>}
        {!loading && !fixtures.length && <span className="muted small">이 날은 경기가 없어요. 아래에서 팀을 직접 골라도 돼요.</span>}
        {fixtures.map((f) => (
          <button key={f.id} type="button" className="tb-fixture" onClick={() => onPick(f)}>
            <span className="muted small">{f.leagueName} · {hhmm(f.kickoffAt)}</span>
            <span className="tb-fixture__teams">
              <Emblem src={f.home.logoUrl} name={f.home.name} size={20} /> {f.home.name}
              <span className="muted">vs</span>
              <Emblem src={f.away.logoUrl} name={f.away.name} size={20} /> {f.away.name}
            </span>
          </button>
        ))}
      </div>
    </section>
  );
}

/** 전술판 화면 (선수 배치, 그리기, 팀 · 경기 불러오기, 교체, 저장 · 공유 · 이미지 저장) */
export default function TacticBoardPage() {
  usePageTitle('전술판');
  const history = useHistory(loadBoard());
  const { state: board, set, replace, checkpoint, dropCheckpointIfUnchanged, undo, redo, canUndo, canRedo } = history;
  const [tool, setTool] = useState('move');
  const [color, setColor] = useState(DRAW_COLORS[0]);
  const [showNames, setShowNames] = useState(true);
  const [selected, setSelected] = useState(null);
  const [panelSide, setPanelSide] = useState('home');
  const [sideTab, setSideTab] = useState('team');
  const [squads, setSquads] = useState({ home: null, away: null });
  const [squadLoading, setSquadLoading] = useState({ home: false, away: false });
  const [benchQuery, setBenchQuery] = useState('');
  const [notice, setNotice] = useState('');
  const { user } = useAuth();
  const navigate = useNavigate();
  const [saved, setSaved] = useState(loadSavedMeta);   // 지금 판이 서버의 어느 저장본인지 { id, title, shareCode }
  const [library, setLibrary] = useState(null);        // 'save' | 'list' | null
  const [afterSave, setAfterSave] = useState(null);    // 저장 뒤 이어서 할 일: 'share' | 'post'
  const [posting, setPosting] = useState(false);
  const svgRef = useRef(null);
  const wrapRef = useRef(null);
  const { data: teams } = useAsync(() => api.teams(), []);
  const [params, setParams] = useSearchParams();

  // 판은 이 브라우저에 자동 저장 (새로고침해도 유지)
  useEffect(() => {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(board)); } catch { /* 저장 공간이 막혀 있으면 무시 */ }
  }, [board]);

  const updateTeam = useCallback((side, fn) => set((b) => ({ ...b, teams: { ...b.teams, [side]: fn(b.teams[side]) } })), [set]);

  /** 팀 스쿼드를 불러와서 (autoFill 이면) 포메이션대로 11명 배치 */
  const loadSquad = useCallback(async (side, teamId, autoFill) => {
    if (!teamId) { setSquads((s) => ({ ...s, [side]: null })); return; }
    setSquadLoading((s) => ({ ...s, [side]: true }));
    try {
      const list = await api.squad(teamId);
      setSquads((s) => ({ ...s, [side]: list ?? [] }));
      if (autoFill && list?.length) {
        replace((b) => {
          const team = b.teams[side];
          if (team.teamId !== teamId) return b; // 그 사이에 다른 팀으로 바꿨으면 무시
          return { ...b, teams: { ...b.teams, [side]: { ...team, players: arrange(side, team.formation, pickLineup(list, team.formation)) } } };
        });
        setNotice('스쿼드에서 포지션별로 11명을 자동 배치했어요. 실제 선발과 다를 수 있으니 벤치에서 바꿔 주세요.');
      }
    } catch {
      setSquads((s) => ({ ...s, [side]: [] }));
    } finally {
      setSquadLoading((s) => ({ ...s, [side]: false }));
    }
  }, [replace]);

  // 처음 열었을 때 저장된 팀이 있으면 스쿼드만 다시 불러옴
  useEffect(() => {
    ['home', 'away'].forEach((side) => board.teams[side].teamId && loadSquad(side, board.teams[side].teamId, false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  /** 팀 고르기: 이름 · 엠블럼을 바꾸고 선수단을 불러옴 */
  const chooseTeam = (side, teamId) => {
    const t = teams?.find((x) => String(x.id) === String(teamId));
    setSelected(null);
    updateTeam(side, (team) => ({
      ...team, teamId: t?.id ?? null, name: t?.name ?? (side === 'home' ? '홈' : '원정'), logoUrl: t?.logoUrl ?? null,
      players: arrange(side, team.formation, placeholderPlayers(side, team.formation)),
    }));
    loadSquad(side, t?.id ?? null, true);
  };

  // 팀 페이지의 "전술판에서 보기"(/tacticboard?team=3) → 그 팀을 홈 쪽에 불러와서 보여줌
  useEffect(() => {
    const want = params.get('team');
    if (!want || !teams) return;
    const t = teams.find((x) => String(x.id) === want);
    if (t) {
      chooseTeam('home', t.id);
      set((b) => ({ ...b, show: 'home' }));
      setPanelSide('home');
      setSideTab('team');
      setNotice(`${t.name} 선수단을 불러왔어요. 상대 팀도 보려면 왼쪽 '피치에 보이기'에서 '두 팀'을 누르세요.`);
    }
    // 새로고침해도 다시 불러오지 않게 주소에서 ?team= 을 지움
    setParams((p) => { p.delete('team'); return p; }, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [teams, params]);

  /** 경기 고르기: 두 팀을 한꺼번에 정하고 선수단을 불러옴 */
  const pickMatch = (f) => {
    setSelected(null);
    set((b) => {
      const make = (side, t) => ({
        ...b.teams[side], teamId: t.id, name: t.name, logoUrl: t.logoUrl,
        players: arrange(side, b.teams[side].formation, placeholderPlayers(side, b.teams[side].formation)),
      });
      return { ...b, show: 'both', drawings: [], ball: { x: PITCH_W / 2, y: PITCH_H / 2 },
        teams: { home: make('home', f.home), away: make('away', f.away) } };
    });
    loadSquad('home', f.home.id, true);
    loadSquad('away', f.away.id, true);
  };

  /** 포메이션 바꾸기 (선수들을 새 자리로) */
  const changeFormation = (side, formation) => updateTeam(side, (team) => ({
    ...team, formation, players: arrange(side, formation, team.players),
  }));

  /** 선수 위치를 포메이션 기본 자리로 되돌리기 */
  const resetPositions = (side) => updateTeam(side, (team) => ({
    ...team, players: arrange(side, team.formation, team.players),
  }));

  // 선택한 선수 / 벤치
  const selectedTeam = selected ? board.teams[selected.side] : null;
  const selectedPlayer = selectedTeam?.players.find((p) => p.key === selected.key) ?? null;
  const benchSide = selected?.side ?? panelSide;
  const onPitchKeys = new Set(board.teams[benchSide].players.map((p) => p.key));
  const bench = (squads[benchSide] ?? [])
    .filter((p) => !onPitchKeys.has(`s${p.id}`))
    .filter((p) => !benchQuery || p.name.toLowerCase().includes(benchQuery.trim().toLowerCase()));

  /** 교체: 피치에서 고른 선수를 벤치 선수로 바꿈 */
  const substitute = (squadPlayer) => {
    if (!selected || selected.side !== benchSide) {
      setNotice('피치에서 바꿀 선수를 먼저 눌러 주세요.');
      return;
    }
    const incoming = fromSquad(squadPlayer);
    updateTeam(selected.side, (team) => ({
      // 들어온 선수는 나간 선수 자리의 번호를 그대로 받음
      ...team, players: team.players.map((p) => (p.key === selected.key ? { ...p, ...incoming, number: p.number } : p)),
    }));
    setSelected({ side: selected.side, key: incoming.key });
  };

  /** 고른 선수의 이름 · 번호 등 고치기 */
  const editSelected = (field, value) => replace((b) => ({
    ...b,
    teams: {
      ...b.teams,
      [selected.side]: {
        ...b.teams[selected.side],
        players: b.teams[selected.side].players.map((p) => (p.key === selected.key ? { ...p, [field]: value } : p)),
      },
    },
  }));

  // 단축키: Ctrl+Z 실행 취소, Ctrl+Shift+Z / Ctrl+Y 다시 실행, Esc 선택 해제
  useEffect(() => {
    const onKey = (e) => {
      if (e.target.closest('input, textarea, select')) return;
      const mod = e.ctrlKey || e.metaKey;
      if (mod && e.key.toLowerCase() === 'z') { e.preventDefault(); if (e.shiftKey) redo(); else undo(); }
      else if (mod && e.key.toLowerCase() === 'y') { e.preventDefault(); redo(); }
      else if (e.key === 'Escape') setSelected(null);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [undo, redo]);

  useEffect(() => {
    if (!notice) return undefined;
    const t = setTimeout(() => setNotice(''), 4000);
    return () => clearTimeout(t);
  }, [notice]);

  /** 전체 화면 켜기 / 끄기 */
  const toggleFullscreen = () => {
    if (document.fullscreenElement) document.exitFullscreen();
    else wrapRef.current?.requestFullscreen?.();
  };

  /** 전술판 처음 상태로 */
  const resetBoard = () => {
    setSelected(null);
    setSquads({ home: null, away: null });
    set(initialBoard());
    detachSaved();
  };

  /* ===== 저장 · 공유 · 게시판에 올리기 ===== */
  const detachSaved = () => { setSaved(null); storeSavedMeta(null); };
  /** 로그인 안 했으면 로그인 화면으로 보내고 true */
  const needLogin = () => {
    if (user) return false;
    navigate('/login', { state: { from: '/tacticboard' } });
    return true;
  };

  /** 공유 링크 복사 (저장 안 한 판이면 먼저 저장 창을 띄움) */
  const share = async (meta = saved) => {
    if (needLogin()) return;
    if (!meta) { setAfterSave('share'); setLibrary('save'); return; }
    const url = shareUrl(meta.shareCode);
    setNotice((await copyText(url)) ? `공유 링크를 복사했어요: ${url}` : `공유 링크: ${url}`);
  };

  /** 전술 게시판에 글로 올리기 (저장 안 한 판이면 먼저 저장) */
  const postToBoard = async (meta = saved) => {
    if (needLogin()) return;
    if (!meta) { setAfterSave('post'); setLibrary('save'); return; }
    setPosting(true);
    try {
      // 게시글에는 지금 모습이 보이게 저장본을 최신으로 맞추고, 이미지도 만들어 첨부
      const latest = await api.updateTactic(meta.id, meta.title, board)
        .catch((e) => (e.status === 404 || e.status === 403 ? api.saveTactic(meta.title, board) : Promise.reject(e)));
      const m = { id: latest.id, title: latest.title, shareCode: latest.shareCode };
      setSaved(m); storeSavedMeta(m);
      const png = await renderPng(svgRef.current, board);
      const { url } = await api.uploadImage(new File([png], 'tactics.png', { type: 'image/png' }));
      navigate('/community/write', {
        state: { preset: { category: 'TACTICS', title: m.title, tacticCode: m.shareCode, tacticTitle: m.title, imageUrls: [url] } },
      });
    } catch (e) {
      setNotice(`게시판에 올리지 못했어요: ${e.message}`);
    } finally {
      setPosting(false);
    }
  };

  /** 저장 창에서 저장 · 삭제한 뒤 처리 (저장 뒤 하려던 공유 · 글올리기 이어서 진행) */
  const onSaved = (meta, deleted = false) => {
    if (deleted) { detachSaved(); return; }
    setSaved(meta); storeSavedMeta(meta); setLibrary(null);
    setNotice(`'${meta.title}' 저장했어요. 공유 링크: ${shareUrl(meta.shareCode)}`);
    const next = afterSave;
    setAfterSave(null);
    if (next === 'share') share(meta);
    if (next === 'post') postToBoard(meta);
  };

  /** 저장한 전술판 열기 */
  const openSaved = (b, meta) => {
    setLibrary(null);
    setSelected(null);
    set(b);
    setSaved(meta); storeSavedMeta(meta);
    ['home', 'away'].forEach((side) => loadSquad(side, b.teams?.[side]?.teamId ?? null, false));
    setNotice(`'${meta.title}' 전술판을 열었어요.`);
  };

  const team = board.teams[panelSide];

  return (
    <div className="stack tb-page">
      <div className="section-head">
        <div>
          <h1 className="h1">전술판</h1>
          <p className="muted">두 팀의 포메이션을 한 피치에 올리고, 선수를 옮기고, 움직임을 그려 보세요.</p>
        </div>
      </div>

      <MatchPicker onPick={pickMatch} />

      <div className="tb-layout">
        {/* 가운데: 도구 + 피치 */}
        <div className="tb-center" ref={wrapRef}>
          <div className="card tb-toolbar" role="toolbar" aria-label="전술판 도구">
            <div className="tb-group">
              {TOOLS.map((t) => (
                <button key={t.key} type="button" title={t.hint} aria-pressed={tool === t.key}
                        className={'tb-tool' + (tool === t.key ? ' is-active' : '')} onClick={() => setTool(t.key)}>
                  <span aria-hidden="true">{t.icon}</span>{t.label}
                </button>
              ))}
            </div>
            <div className="tb-group" role="radiogroup" aria-label="선 색">
              {DRAW_COLORS.map((c) => (
                <button key={c} type="button" role="radio" aria-checked={color === c} aria-label={`선 색 ${c}`}
                        className={'tb-swatch tb-swatch--sm' + (color === c ? ' is-active' : '')} style={{ background: c }}
                        onClick={() => { setColor(c); if (tool === 'move' || tool === 'erase') setTool('arrow'); }} />
              ))}
            </div>
            <div className="tb-group">
              <button type="button" className="tb-tool" onClick={() => set((b) => ({ ...b, ball: b.ball ? null : { x: PITCH_W / 2, y: PITCH_H / 2 } }))}>
                <span aria-hidden="true">⚽</span>{board.ball ? '공 빼기' : '공 추가'}
              </button>
              <button type="button" className="tb-tool" onClick={undo} disabled={!canUndo} title="실행 취소 (Ctrl+Z)">
                <span aria-hidden="true">↶</span>실행 취소
              </button>
              <button type="button" className="tb-tool" onClick={redo} disabled={!canRedo} title="다시 실행 (Ctrl+Shift+Z)">
                <span aria-hidden="true">↷</span>다시 실행
              </button>
              <button type="button" className="tb-tool" disabled={!board.drawings.length}
                      onClick={() => set((b) => ({ ...b, drawings: [] }))}>그림 지우기</button>
            </div>
            <span className="grow" />
            <div className="tb-group tb-group--share" aria-label="저장 · 공유">
              <button type="button" className="tb-tool" onClick={() => !needLogin() && setLibrary('save')}>저장</button>
              <button type="button" className="tb-tool" onClick={() => !needLogin() && setLibrary('list')}>내 전술판</button>
              <button type="button" className="tb-tool" onClick={() => share()}>공유 링크</button>
              <button type="button" className="btn btn--primary btn--sm" disabled={posting} onClick={() => postToBoard()}>
                {posting ? '올릴 준비 중…' : '전술 게시판에 올리기'}
              </button>
            </div>
            <div className="tb-group">
              <button type="button" className="tb-tool" onClick={toggleFullscreen}>⛶ 전체 화면</button>
              <button type="button" className="tb-tool" onClick={resetBoard}>초기화</button>
              <button type="button" className="tb-tool" onClick={() => savePng(svgRef.current, board)}>
                이미지로 저장
              </button>
            </div>
          </div>

          <div className="tb-pitch-wrap">
            <div className="tb-teambar">
              {['home', 'away'].filter((s) => board.show === 'both' || board.show === s).map((side) => (
                <span key={side} className={'tb-teambar__team tb-teambar__team--' + side}>
                  <Emblem src={board.teams[side].logoUrl} name={board.teams[side].name} size={22} />
                  <strong>{board.teams[side].name}</strong>
                  <span className="num muted">{board.teams[side].formation}</span>
                </span>
              ))}
            </div>
            <TacticPitch ref={svgRef} board={board} tool={tool} color={color} colors={DRAW_COLORS}
                         showNames={showNames} selected={selected} history={history}
                         onSelect={(sel) => { setSelected(sel); if (sel) setSideTab('players'); }} />
            {saved && (
              <p className="tb-saved muted small">
                저장본: <strong>{saved.title}</strong>
                {' · '}<a href={`/tactics/${saved.shareCode}`} target="_blank" rel="noreferrer">공유 보기</a>
                {' · '}<button type="button" className="link-btn" onClick={detachSaved} title="다음 저장은 새 전술판으로">새 판으로 분리</button>
              </p>
            )}
            {notice && <p className="tb-notice" role="status">{notice}</p>}
          </div>
          <p className="muted small">
            이동 도구로 선수·공을 끌어 옮기고, 선수를 누르면 왼쪽 ‘선수 교체’에서 벤치 선수와 바꿀 수 있어요.
            판은 이 브라우저에 자동으로 저장되고, 로그인하면 ‘저장’으로 서버에 보관하고 공유 링크를 만들 수 있어요.
          </p>
        </div>

        {/* 왼쪽(CSS order 로 앞에 배치): 팀 설정 / 선수 교체 탭 */}
        <aside className="card tb-panel tb-side" aria-label="전술판 설정">
          <div className="tb-tabs tb-tabs--main" role="tablist">
            <button type="button" role="tab" aria-selected={sideTab === 'team'}
                    className={'tb-tab' + (sideTab === 'team' ? ' is-active' : '')} onClick={() => setSideTab('team')}>팀 설정</button>
            <button type="button" role="tab" aria-selected={sideTab === 'players'}
                    className={'tb-tab' + (sideTab === 'players' ? ' is-active' : '')} onClick={() => setSideTab('players')}>선수 교체</button>
          </div>
          {sideTab === 'team' ? (
            <>
            <div className="tb-tabs" role="tablist">
              {['home', 'away'].map((side) => (
                <button key={side} type="button" role="tab" aria-selected={panelSide === side}
                        className={'tb-tab' + (panelSide === side ? ' is-active' : '')} onClick={() => setPanelSide(side)}>
                  <span className="tb-dot" style={{ background: board.teams[side].color }} />
                  {side === 'home' ? '홈' : '원정'}
                </button>
              ))}
            </div>

            <div className="field"><span>팀</span>
              <TeamPicker key={panelSide} teams={teams ?? []} value={team.teamId}
                          onChange={(id) => chooseTeam(panelSide, id ?? '')}
                          emptyLabel={`팀 선택 안 함 (${panelSide === 'home' ? '홈' : '원정'})`} />
            </div>

            <label className="field"><span>포메이션</span>
              <select value={team.formation} onChange={(e) => changeFormation(panelSide, e.target.value)}>
                {FORMATIONS.map((f) => <option key={f} value={f}>{f}</option>)}
              </select>
            </label>

            <div className="field"><span>유니폼 색</span>
              <div className="tb-swatches" role="radiogroup" aria-label="유니폼 색">
                {TEAM_COLORS.map((c) => (
                  <button key={c} type="button" role="radio" aria-checked={team.color === c} aria-label={c}
                          className={'tb-swatch' + (team.color === c ? ' is-active' : '')} style={{ background: c }}
                          onClick={() => updateTeam(panelSide, (t) => ({ ...t, color: c }))} />
                ))}
              </div>
            </div>

            <button type="button" className="btn btn--ghost btn--sm" onClick={() => resetPositions(panelSide)}>
              포메이션 위치로 되돌리기
            </button>

            <hr className="tb-sep" />

            <div className="field"><span>피치에 보이기</span>
              <div className="chips">
                {[['both', '두 팀'], ['home', '홈만'], ['away', '원정만']].map(([k, l]) => (
                  <button key={k} type="button" className={'chip chip--sm' + (board.show === k ? ' is-active' : '')}
                          onClick={() => set((b) => ({ ...b, show: k }))}>{l}</button>
                ))}
              </div>
            </div>
            <label className="tb-check">
              <input type="checkbox" checked={showNames} onChange={(e) => setShowNames(e.target.checked)} /> 선수 이름 표시
            </label>
            <label className="tb-check" title="끄면 포메이션 자리 번호(4-3-3 → 1 · 2 3 4 5 …), 켜면 실제 등번호 (모르는 선수는 자리 번호)">
              <input type="checkbox" checked={Boolean(board.showShirt)}
                     onChange={(e) => set((b) => ({ ...b, showShirt: e.target.checked }))} /> 실제 등번호
            </label>
            </>
          ) : (
            <>
            {selectedPlayer ? (
              <div className="tb-selected">
                <strong className="small muted">선택한 선수 · {selected.side === 'home' ? '홈' : '원정'}</strong>
                <div className="tb-selected__row">
                  <label className="field tb-num"><span>번호</span>
                    <input type="number" min={1} max={99} value={selectedPlayer.number ?? ''}
                           onFocus={checkpoint} onBlur={dropCheckpointIfUnchanged}
                           onChange={(e) => editSelected('number', e.target.value === '' ? null : Number(e.target.value))} />
                  </label>
                  <label className="field grow"><span>이름</span>
                    <input maxLength={30} value={selectedPlayer.name} placeholder="직접 입력"
                           onFocus={checkpoint} onBlur={dropCheckpointIfUnchanged}
                           onChange={(e) => editSelected('name', e.target.value)} />
                  </label>
                </div>
              </div>
            ) : (
              <p className="muted small">피치에서 선수를 누르면 번호·이름을 바꾸거나 벤치 선수와 교체할 수 있어요.</p>
            )}

            <hr className="tb-sep" />

            <div className="tb-bench-head">
              <strong>{board.teams[benchSide].name} 벤치 · 스쿼드</strong>
              {squads[benchSide] && <span className="muted small num">{bench.length}명</span>}
            </div>
            <div className="search tb-bench-search">
              <span aria-hidden="true">⌕</span>
              <input value={benchQuery} onChange={(e) => setBenchQuery(e.target.value)} placeholder="선수 검색" aria-label="벤치 선수 검색" />
            </div>
            <div className="tb-bench">
              {squadLoading[benchSide] && <p className="muted small">스쿼드 불러오는 중…</p>}
              {!squadLoading[benchSide] && !board.teams[benchSide].teamId && (
                <p className="muted small">왼쪽에서 팀을 고르거나 위에서 경기를 고르면 스쿼드가 나와요.</p>
              )}
              {!squadLoading[benchSide] && board.teams[benchSide].teamId && squads[benchSide]?.length === 0 && (
                <p className="muted small">이 팀의 스쿼드 정보를 불러오지 못했어요. 선수를 눌러 이름을 직접 입력해 주세요.</p>
              )}
              {ROLES.map((role) => {
                const list = bench.filter((p) => p.role === role);
                if (!list.length) return null;
                return (
                  <div key={role} className="tb-bench__group">
                    <span className="tb-bench__role">{POSITION_LABEL[role]}</span>
                    {list.map((p) => (
                      <button key={p.id} type="button" className="tb-bench__player" onClick={() => substitute(p)}
                              title={selectedPlayer ? `${selectedPlayer.name || selectedPlayer.number} 대신 투입` : '피치에서 선수를 먼저 누르세요'}>
                        <span className={'num tb-bench__num' + (board.showShirt && p.number != null ? '' : ' is-position')}>
                          {board.showShirt && p.number != null ? p.number : positionNumber(p.position, p.role) ?? '-'}
                        </span>
                        <span className="tb-bench__name">{p.name}</span>
                        <span className="muted small">{p.position}</span>
                      </button>
                    ))}
                  </div>
                );
              })}
            </div>
            </>
          )}
        </aside>
      </div>
      {library && (
        <TacticLibrary mode={library} board={board} saved={saved} defaultTitle={boardTitle(board).replace(/\s+/g, ' ')}
                       onClose={() => { setLibrary(null); setAfterSave(null); }} onSaved={onSaved} onOpen={openSaved} />
      )}
    </div>
  );
}
