import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api } from '../api/api';
import { refreshAccessToken, scheduleRefresh, tokenStore } from '../api/client';

const AuthContext = createContext(null);

/** 로그인 상태를 앱 전체에 나눠 주는 곳. 처음 열 때 쿠키의 리프레시 토큰으로 자동 로그인을 시도함 */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState('');   // 이용 정지처럼 강제로 로그아웃된 이유

  /** 내 정보 다시 불러오기 (포인트 등이 바뀌었을 때) */
  const refresh = useCallback(async () => {
    if (!tokenStore.get()) { setUser(null); return; }
    try { setUser(await api.me()); } catch { setUser(null); }
  }, []);

  useEffect(() => {
    // 처음 열었을 때: 리프레시 쿠키가 있으면 로그인 상태 복구
    (async () => {
      if (await refreshAccessToken()) await refresh();
      setLoading(false);
    })();
    const onLogout = () => { tokenStore.clear(); setUser(null); };
    const onSuspended = (e) => { onLogout(); setNotice(e.detail || '이용이 정지된 계정이에요.'); };
    window.addEventListener('fc1878:logout', onLogout);
    window.addEventListener('fc1878:suspended', onSuspended);
    return () => {
      window.removeEventListener('fc1878:logout', onLogout);
      window.removeEventListener('fc1878:suspended', onSuspended);
    };
  }, [refresh]);

  /** 이메일 로그인: 토큰을 저장하고, 만료 전에 자동으로 새 토큰을 받도록 예약한 뒤 내 정보를 불러옴 */
  const login = async (email, password, rememberMe = false) => {
    const { accessToken, expiresIn } = await api.login({ email, password, rememberMe });
    tokenStore.set(accessToken);
    scheduleRefresh(expiresIn);
    await refresh();
  };

  /** 로그아웃: 서버에 알리고 토큰과 내 정보를 지움 */
  const logout = async () => {
    try { await api.logout(); } catch { /* 이미 만료돼도 괜찮음 */ }
    tokenStore.clear();
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, logout, refresh, setUser, notice, setNotice }}>
      {children}
    </AuthContext.Provider>
  );
}

/** 어느 화면에서든 로그인 정보(user, login, logout 등)를 꺼내 쓰는 훅 */
export const useAuth = () => useContext(AuthContext);
