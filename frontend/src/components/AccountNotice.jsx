import { useAuth } from '../auth/AuthContext';

/** 강제로 로그아웃된 이유 (이용 정지 등)를 화면 위에 알려 줌. 닫을 수 있음 */
export default function AccountNotice() {
  const { notice, setNotice } = useAuth();
  if (!notice) return null;
  return (
    <div className="verify-banner account-notice" role="alert">
      <span><strong>로그아웃됐어요.</strong> {notice}</span>
      <button type="button" className="btn btn--sm btn--ghost" onClick={() => setNotice('')}>닫기</button>
    </div>
  );
}
