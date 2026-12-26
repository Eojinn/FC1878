import { useState } from 'react';
import { Link, Navigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import StateBox from '../components/StateBox';
import SuspendDialog from '../components/SuspendDialog';
import { REPORT_REASONS } from '../components/ReportDialog';
import { useAsync } from '../hooks/useAsync';
import { CATEGORY_LABEL, num, relativeTime } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/* 관리자 (/admin): 대시보드 · 신고 처리 · 회원. 서버가 매 요청마다 DB 권한을 다시 확인함 */

const TABS = [
  { key: 'dash', label: '대시보드' },
  { key: 'reports', label: '신고 처리' },
  { key: 'members', label: '회원' },
];

const REPORT_FILTERS = [
  { key: 'PENDING', label: '처리 대기' },
  { key: 'BLINDED', label: '가려진 글' },
  { key: 'ALL', label: '전체 기록' },
];

const ROLE_FILTERS = [
  { key: '', label: '전체' },
  { key: 'USER', label: '일반' },
  { key: 'ADMIN', label: '관리자' },
  { key: 'WITHDRAWN', label: '탈퇴' },
  { key: 'SUSPENDED', label: '이용 정지' },
];

const ROLE_LABEL = { USER: '일반', ADMIN: '관리자', WITHDRAWN: '탈퇴' };
const REASON_LABEL = Object.fromEntries(REPORT_REASONS.map((r) => [r.key, r.label]));

/** 관리자 페이지 (대시보드 · 신고 글 · 회원 탭). 관리자가 아니면 안내만 보여 줌 */
export default function AdminPage() {
  usePageTitle('관리자');
  const { user, loading } = useAuth();
  const [params, setParams] = useSearchParams();
  const tab = TABS.some((t) => t.key === params.get('tab')) ? params.get('tab') : 'dash';
  const isAdmin = user?.role === 'ADMIN';
  const stats = useAsync(() => (isAdmin ? api.adminStats() : Promise.resolve(null)), [isAdmin]);

  if (!loading && !user) return <Navigate to="/login" state={{ from: '/admin' }} replace />;
  if (!user) return null;
  if (!isAdmin) {
    return (
      <div className="page-narrow card admin-denied">
        <h1 className="h1">관리자만 볼 수 있어요</h1>
        <p className="muted">관리자 권한이 있는데 이 화면이 보이면 로그아웃 후 다시 로그인해 보세요.</p>
        <Link to="/" className="btn btn--ghost">홈으로</Link>
      </div>
    );
  }

  /** 탭 · 필터를 주소(?tab=…)로 바꿈 (새로고침해도 그대로) */
  const go = (next) => setParams(next);
  const pending = stats.data?.pendingReports ?? 0;

  return (
    <div className="stack admin">
      <div className="section-head">
        <div>
          <h1 className="h1">관리자</h1>
          <p className="muted small">신고 처리 · 회원 관리</p>
        </div>
      </div>

      <div className="tb-tabs admin-tabs" role="tablist" aria-label="관리자 메뉴">
        {TABS.map((t) => (
          <button key={t.key} type="button" role="tab" aria-selected={tab === t.key}
                  className={'tb-tab' + (tab === t.key ? ' is-active' : '')}
                  onClick={() => go(t.key === 'dash' ? {} : { tab: t.key })}>
            {t.label}
            {t.key === 'reports' && pending > 0 && <span className="admin-count">{pending}</span>}
          </button>
        ))}
      </div>

      {tab === 'dash' && <Dashboard stats={stats} go={go} />}
      {tab === 'reports' && <ReportsPanel params={params} go={go} onChanged={stats.reload} />}
      {tab === 'members' && <MembersPanel params={params} go={go} me={user.id} onChanged={stats.reload} />}
    </div>
  );
}

/* ===== 대시보드 ===== */

/** 대시보드: 숫자 카드들과 처리 대기 신고 글 미리보기 */
function Dashboard({ stats, go }) {
  const s = stats.data;
  const preview = useAsync(() => api.adminReports({ status: 'PENDING', size: 5 }), []);
  return (
    <>
      <StateBox loading={stats.loading} error={stats.error}>
        {s && (
          <div className="admin-stats">
            <StatCard label="회원" value={s.members} sub={`오늘 +${num(s.membersToday)}`} />
            <StatCard label="관리자" value={s.admins} onClick={() => go({ tab: 'members', role: 'ADMIN' })} />
            <StatCard label="게시글" value={s.posts} sub={`오늘 +${num(s.postsToday)}`} />
            <StatCard label="처리 대기 신고" value={s.pendingReports} tone={s.pendingReports > 0 ? 'alert' : ''}
                      onClick={() => go({ tab: 'reports' })} />
            <StatCard label="가려진 글" value={s.blindedPosts} tone={s.blindedPosts > 0 ? 'warn' : ''}
                      onClick={() => go({ tab: 'reports', status: 'BLINDED' })} />
            <StatCard label="이용 정지" value={s.suspendedMembers ?? 0} tone={s.suspendedMembers > 0 ? 'warn' : ''}
                      onClick={() => go({ tab: 'members', role: 'SUSPENDED' })} />
          </div>
        )}
      </StateBox>

      <section className="card admin-section">
        <div className="side-card__head">
          <h2 className="h2">처리 대기 신고</h2>
          <button type="button" className="more link-btn" onClick={() => go({ tab: 'reports' })}>전체 보기</button>
        </div>
        <StateBox loading={preview.loading} error={preview.error} empty={!preview.data?.content?.length}
                  emptyText="처리할 신고가 없어요.">
          <ul className="admin-preview">
            {preview.data?.content.map((r) => (
              <li key={r.postId}>
                <span className={`cat cat--${r.category}`}>{CATEGORY_LABEL[r.category]}</span>
                <Link to={`/community/${r.postId}`} className="admin-preview__title">{r.title}</Link>
                {r.blinded && <span className="admin-badge admin-badge--warn">가려짐</span>}
                <span className="admin-badge admin-badge--alert">신고 {r.pendingReports}</span>
                <span className="muted small">{relativeTime(r.lastReportedAt)}</span>
              </li>
            ))}
          </ul>
        </StateBox>
      </section>
    </>
  );
}

/** 숫자 카드 하나 (누르면 해당 탭으로 이동) */
function StatCard({ label, value, sub, tone = '', onClick }) {
  const body = (
    <>
      <span className="admin-stat__label">{label}</span>
      <strong className="admin-stat__value num">{num(value)}</strong>
      {sub && <span className="muted small">{sub}</span>}
    </>
  );
  const cls = 'card admin-stat' + (tone ? ` admin-stat--${tone}` : '');
  return onClick
    ? <button type="button" className={cls + ' is-link'} onClick={onClick}>{body}</button>
    : <div className={cls}>{body}</div>;
}

/* ===== 신고 처리 ===== */

/** 신고 글 탭 (필터 · 목록 · 페이지) */
function ReportsPanel({ params, go, onChanged }) {
  const status = REPORT_FILTERS.some((f) => f.key === params.get('status')) ? params.get('status') : 'PENDING';
  const page = Math.max(0, Number(params.get('page')) || 0);
  const { data, loading, error, setData } = useAsync(() => api.adminReports({ status, page }), [status, page]);

  /** 목록의 글 한 줄을 처리 결과로 바로 고침 (다시 불러오지 않고) */
  const patch = (postId, changes) => setData((d) => d && ({
    ...d, content: d.content.map((r) => (r.postId === postId ? { ...r, ...changes } : r)),
  }));

  /** 신고 글 탭 안에서 필터 · 페이지 바꾸기 */
  const setQuery = (next) => go({ tab: 'reports', ...next });

  return (
    <>
      <div className="chips">
        {REPORT_FILTERS.map((f) => (
          <button key={f.key} type="button" className={'chip' + (status === f.key ? ' is-active' : '')}
                  onClick={() => setQuery(f.key === 'PENDING' ? {} : { status: f.key })}>{f.label}</button>
        ))}
        <span className="grow" />
        <span className="muted small">
          {status === 'PENDING' ? '마지막 처리 뒤 새 신고가 들어온 글 · 가려진 글 먼저'
            : status === 'BLINDED' ? '지금 다른 사람에게 안 보이는 글' : '신고가 한 번이라도 들어온 글 (삭제 포함)'}
        </span>
      </div>

      <StateBox loading={loading} error={error} empty={!data?.content?.length}
                emptyText={status === 'PENDING' ? '처리할 신고가 없어요. 깔끔하네요!' : '해당하는 글이 없어요.'}>
        <ul className="admin-reports">
          {data?.content.map((r) => (
            <ReportCard key={r.postId} r={r} onDone={(res, handled) => { patch(r.postId, { ...res, handled }); onChanged(); }} />
          ))}
        </ul>
      </StateBox>

      {data && data.totalPages > 1 && (
        <nav className="pager" aria-label="페이지">
          <button type="button" className="btn btn--ghost" disabled={page === 0}
                  onClick={() => setQuery({ ...(status !== 'PENDING' && { status }), page: page - 1 })}>이전</button>
          <span className="muted">{page + 1} / {data.totalPages}</span>
          <button type="button" className="btn btn--ghost" disabled={data.last}
                  onClick={() => setQuery({ ...(status !== 'PENDING' && { status }), page: page + 1 })}>다음</button>
        </nav>
      )}
    </>
  );
}

/** 신고 글 한 장 (사유 통계, 신고 내역 펼치기, 가리기 · 문제없음 · 삭제) */
function ReportCard({ r, onDone }) {
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState(null);
  const [busy, setBusy] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [msg, setMsg] = useState('');

  /** 신고 내역 펼치기 / 접기 (처음 펼칠 때만 불러옴) */
  const toggle = async () => {
    const next = !open;
    setOpen(next);
    if (next && !items) {
      try { setItems(await api.adminPostReports(r.postId)); } catch (e) { setMsg(e.message); }
    }
  };

  /** 관리 동작 실행 (중복 클릭 방지, 결과를 목록에 반영) */
  const act = async (fn, handled) => {
    if (busy) return;
    setBusy(true); setMsg('');
    try { onDone(await fn(r.postId), handled); } catch (e) { setMsg(e.message); }
    finally { setBusy(false); setConfirmDelete(false); }
  };

  return (
    <li className={'card admin-report' + (r.handled ? ' is-handled' : '') + (r.deleted ? ' is-deleted' : '')}>
      <div className="admin-report__head">
        <span className={`cat cat--${r.category}`}>{CATEGORY_LABEL[r.category]}</span>
        {r.deleted
          ? <span className="admin-report__title is-deleted">{r.title}</span>
          : <Link to={`/community/${r.postId}`} className="admin-report__title">{r.title}</Link>}
        {r.deleted && <span className="admin-badge">삭제됨</span>}
        {!r.deleted && r.blinded && <span className="admin-badge admin-badge--warn">가려짐</span>}
        {r.pendingReports > 0 && <span className="admin-badge admin-badge--alert">새 신고 {r.pendingReports}</span>}
        {r.handled && <span className="admin-badge admin-badge--ok">{r.handled}</span>}
      </div>
      <p className="muted small">
        {r.authorNickname} · 작성 {relativeTime(r.createdAt)} · 신고 총 {num(r.reportCount)}건
        {r.lastReportedAt && ` · 마지막 신고 ${relativeTime(r.lastReportedAt)}`}
      </p>
      <div className="admin-reasons">
        {r.reasons.map((x) => (
          <span key={x.reason} className="admin-reason">{REASON_LABEL[x.reason] ?? x.reason} <strong className="num">{x.count}</strong></span>
        ))}
      </div>

      <div className="admin-report__foot">
        <button type="button" className="link-btn" aria-expanded={open} onClick={toggle}>
          {open ? '신고 내역 접기' : '신고 내역 보기'}
        </button>
        <span className="grow" />
        {!r.deleted && (confirmDelete ? (
          <>
            <span className="small admin-confirm">정말 삭제할까요?</span>
            <button type="button" className="btn btn--sm btn--danger" disabled={busy}
                    onClick={() => act(api.adminDeletePost, '삭제함')}>삭제</button>
            <button type="button" className="btn btn--sm btn--ghost" onClick={() => setConfirmDelete(false)}>취소</button>
          </>
        ) : (
          <>
            {(r.blinded || r.pendingReports > 0) && (
              <button type="button" className="btn btn--sm btn--ghost" disabled={busy}
                      title="문제없는 글: 가림을 풀고 지금까지 신고는 처리한 것으로"
                      onClick={() => act(api.adminKeep, '문제없음')}>{r.blinded ? '가림 해제' : '문제없음'}</button>
            )}
            {(!r.blinded || r.pendingReports > 0) && (
              <button type="button" className="btn btn--sm btn--ghost" disabled={busy}
                      title="목록에서 빼고 글쓴이 · 관리자만 보게"
                      onClick={() => act(api.adminBlind, '가림')}>{r.blinded ? '가림 유지' : '가리기'}</button>
            )}
            <button type="button" className="btn btn--sm btn--ghost admin-danger" disabled={busy}
                    onClick={() => setConfirmDelete(true)}>삭제</button>
          </>
        ))}
      </div>
      {msg && <p className="error-text small" role="alert">{msg}</p>}

      {open && (
        <ul className="admin-report-items">
          {!items && !msg && <li className="muted small">불러오는 중…</li>}
          {items?.map((it) => (
            <li key={it.id}>
              <span className="admin-reason">{REASON_LABEL[it.reason] ?? it.reason}</span>
              <span className="admin-report-items__who">{it.reporterNickname}</span>
              <span className="admin-report-items__detail">{it.detail || <span className="muted">내용 없음</span>}</span>
              <span className="muted small">{relativeTime(it.createdAt)}</span>
            </li>
          ))}
        </ul>
      )}
    </li>
  );
}

/* ===== 회원 ===== */

/** 회원 탭 (닉네임 · 이메일 검색, 권한 필터, 권한 바꾸기) */
function MembersPanel({ params, go, me, onChanged }) {
  const q = params.get('q') ?? '';
  const role = ROLE_FILTERS.some((f) => f.key === params.get('role')) ? params.get('role') : '';
  const page = Math.max(0, Number(params.get('page')) || 0);
  const suspendedOnly = role === 'SUSPENDED';
  const { data, loading, error, setData } = useAsync(
    () => api.adminMembers({ q, role: suspendedOnly ? '' : role, suspended: suspendedOnly || undefined, page }),
    [q, role, page]);
  const [text, setText] = useState(q);
  const [confirm, setConfirm] = useState(null);   // { id, role } 또는 { id, unsuspend: true }
  const [suspending, setSuspending] = useState(null); // 정지 창을 연 회원
  const [msg, setMsg] = useState('');

  /** 목록에서 한 회원 줄 바꾸기 */
  const replaceRow = (row) => setData((d) => d && ({ ...d, content: d.content.map((x) => (x.id === row.id ? row : x)) }));

  /** 정지 완료 */
  const suspended = (row) => {
    replaceRow(row);
    setSuspending(null);
    setMsg(`${row.nickname} 님을 ${row.suspendedForever ? '영구 정지' : `${row.suspendedUntil?.slice(0, 16).replace('T', ' ')} 까지 정지`}했어요. 바로 로그아웃돼요.`);
    onChanged();
  };

  /** 정지 해제 */
  const unsuspend = async (m) => {
    setMsg('');
    try {
      const row = await api.adminUnsuspend(m.id);
      replaceRow(row);
      setMsg(`${row.nickname} 님의 이용 정지를 풀었어요.`);
      onChanged();
    } catch (e) { setMsg(e.message); }
    setConfirm(null);
  };

  /** 검색어 · 권한 필터 · 페이지를 주소에 반영 (빈 값은 뺌) */
  const setQuery = (next) => {
    const merged = { tab: 'members', q, role, ...next };
    go(Object.fromEntries(Object.entries(merged).filter(([, v]) => v !== '' && v !== null && v !== undefined && v !== 0)));
  };

  /** 회원 권한 바꾸기 (관리자 ↔ 일반) */
  const changeRole = async (m, next) => {
    setMsg('');
    try {
      const row = await api.adminChangeRole(m.id, next);
      replaceRow(row);
      setMsg(`${row.nickname} 님을 ${ROLE_LABEL[next]}(으)로 바꿨어요. 그 회원이 새로고침하면 바로 반영돼요.`);
      onChanged();
    } catch (e) { setMsg(e.message); }
    setConfirm(null);
  };

  return (
    <>
      <form className="admin-search" onSubmit={(e) => { e.preventDefault(); setQuery({ q: text.trim(), page: 0 }); }}>
        <input type="search" value={text} onChange={(e) => setText(e.target.value)}
               placeholder="닉네임 · 이메일 검색" aria-label="회원 검색" />
        <button type="submit" className="btn btn--primary">검색</button>
      </form>
      <div className="chips">
        {ROLE_FILTERS.map((f) => (
          <button key={f.key} type="button" className={'chip chip--sm' + (role === f.key ? ' is-active' : '')}
                  onClick={() => setQuery({ role: f.key, page: 0 })}>{f.label}</button>
        ))}
        {data && <span className="muted small">{num(data.totalElements)}명</span>}
      </div>
      {msg && <p className="muted small" role="status">{msg}</p>}

      <section className="card side-card--flush">
        <StateBox loading={loading} error={error} empty={!data?.content?.length} emptyText="찾는 회원이 없어요.">
          <div className="table-wrap">
            <table className="table admin-members">
              <thead>
                <tr>
                  <th className="left">닉네임</th><th className="left">이메일</th><th>권한</th>
                  <th>포인트</th><th>글</th><th>가입</th><th>관리</th>
                </tr>
              </thead>
              <tbody>
                {data?.content.map((m) => (
                  <tr key={m.id} className={m.role === 'WITHDRAWN' ? 'is-withdrawn' : ''}>
                    <td className="left"><strong>{m.nickname}</strong>{m.id === me && <span className="muted small"> (나)</span>}</td>
                    <td className="left">
                      {m.email ?? <span className="muted">-</span>}
                      {!m.passwordLogin && m.role !== 'WITHDRAWN' && <span className="admin-badge">소셜</span>}
                    </td>
                    <td>
                      <span className={'admin-role admin-role--' + m.role.toLowerCase()}>{ROLE_LABEL[m.role]}</span>
                      {m.suspendedUntil && (
                        <span className="admin-badge admin-badge--alert" title={m.suspendReason ? `사유: ${m.suspendReason}` : undefined}>
                          {m.suspendedForever ? '영구 정지' : `정지 ~${m.suspendedUntil.slice(5, 10).replace('-', '.')}`}
                        </span>
                      )}
                    </td>
                    <td className="num">{num(m.point)}</td>
                    <td className="num">{num(m.postCount)}</td>
                    <td className="muted small">{m.createdAt?.slice(0, 10)}</td>
                    <td>
                      {m.role === 'WITHDRAWN' || m.id === me ? <span className="muted">-</span>
                        : confirm?.id === m.id && confirm.unsuspend ? (
                          <span className="row-gap admin-confirm-row">
                            <button type="button" className="btn btn--sm btn--primary" onClick={() => unsuspend(m)}>해제 확인</button>
                            <button type="button" className="btn btn--sm btn--ghost" onClick={() => setConfirm(null)}>취소</button>
                          </span>
                        ) : confirm?.id === m.id ? (
                          <span className="row-gap admin-confirm-row">
                            <button type="button" className="btn btn--sm btn--primary" onClick={() => changeRole(m, confirm.role)}>
                              {confirm.role === 'ADMIN' ? '관리자로' : '일반으로'} 확인
                            </button>
                            <button type="button" className="btn btn--sm btn--ghost" onClick={() => setConfirm(null)}>취소</button>
                          </span>
                        ) : (
                          <span className="row-gap admin-confirm-row">
                            <button type="button" className="btn btn--sm btn--ghost"
                                    onClick={() => setConfirm({ id: m.id, role: m.role === 'ADMIN' ? 'USER' : 'ADMIN' })}>
                              {m.role === 'ADMIN' ? '관리자 해제' : '관리자로'}
                            </button>
                            {m.suspendedUntil ? (
                              <button type="button" className="btn btn--sm btn--ghost" onClick={() => setConfirm({ id: m.id, unsuspend: true })}>
                                정지 해제
                              </button>
                            ) : m.role !== 'ADMIN' && (
                              <button type="button" className="btn btn--sm btn--danger-ghost" onClick={() => setSuspending(m)}>
                                이용 정지
                              </button>
                            )}
                          </span>
                        )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </StateBox>
      </section>

      {suspending && <SuspendDialog member={suspending} onClose={() => setSuspending(null)} onDone={suspended} />}

      {data && data.totalPages > 1 && (
        <nav className="pager" aria-label="페이지">
          <button type="button" className="btn btn--ghost" disabled={page === 0} onClick={() => setQuery({ page: page - 1 })}>이전</button>
          <span className="muted">{page + 1} / {data.totalPages}</span>
          <button type="button" className="btn btn--ghost" disabled={data.last} onClick={() => setQuery({ page: page + 1 })}>다음</button>
        </nav>
      )}
    </>
  );
}
