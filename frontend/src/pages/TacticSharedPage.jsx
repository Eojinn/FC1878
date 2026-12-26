import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import StateBox from '../components/StateBox';
import TacticView from '../components/TacticView';
import { useAsync } from '../hooks/useAsync';
import { relativeTime } from '../utils/format';
import { copyText, putBoard, shareUrl } from '../utils/tacticStorage';
import { usePageTitle } from '../hooks/usePageTitle';

/* 공유된 전술판 보기 (/tactics/:code): 누구나 읽기 전용. 내 전술판으로 가져가서 고칠 수 있음 */

/** 공유 링크로 연 전술판 보기 (/tactics/코드), 내 전술판으로 복사 · 전술 게시판에 올리기 */
export default function TacticSharedPage() {
  const { code } = useParams();
  const { user, loading: authLoading } = useAuth();
  const navigate = useNavigate();
  const { data, loading, error } = useAsync(
    () => (authLoading ? new Promise(() => {}) : api.sharedTactic(code)), [code, authLoading]);
  const board = useMemo(() => { try { return data ? JSON.parse(data.data) : null; } catch { return null; } }, [data]);
  usePageTitle(data?.title ? `${data.title} · 전술판` : '전술판');
  const [copied, setCopied] = useState(false);

  /** 공유 링크 복사 (잠깐 "복사됨" 표시) */
  const copy = async () => {
    await copyText(shareUrl(code));
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  // 내 판이면 저장본과 연결된 채로, 남의 판이면 복사본으로 전술판에 열기
  const openInBoard = () => {
    putBoard(board, data.mine ? { id: data.id, title: data.title, shareCode: data.shareCode } : null);
    navigate('/tacticboard');
  };

  return (
    <div className="stack page-narrow">
      <StateBox loading={loading} error={error} empty={!board} emptyText="전술판을 읽지 못했어요.">
        {board && (
          <>
            <div className="section-head">
              <div>
                <p className="muted small">공유된 전술판</p>
                <h1 className="h1">{data.title}</h1>
                <p className="muted small">{data.authorNickname} · {relativeTime(data.updatedAt)} 수정</p>
              </div>
              <div className="row-gap">
                <button type="button" className="btn btn--ghost btn--sm" onClick={copy}>{copied ? '복사됨' : '링크 복사'}</button>
                <button type="button" className="btn btn--primary btn--sm" onClick={openInBoard}>
                  {data.mine ? '전술판에서 고치기' : '내 전술판으로 가져오기'}
                </button>
              </div>
            </div>
            <section className="card tactic-shared">
              <TacticView board={board} />
            </section>
            <p className="muted small">
              {data.mine ? '내가 저장한 판이에요. 전술판에서 고친 뒤 저장하면 이 링크에도 반영돼요.'
                : `가져오면 지금 전술판이 이 판으로 바뀌어요. 고친 뒤 ${user ? '저장하면 내 전술판이 돼요' : '로그인해서 저장하면 내 전술판이 돼요'}.`}
              {' '}<Link to="/community?category=TACTICS">전술 게시판 보기</Link>
            </p>
          </>
        )}
      </StateBox>
    </div>
  );
}
