import { request, upload } from './client';

export const api = {
  // 인증 / 회원
  signup: (body) => request('/auth/signup', { method: 'POST', body }),
  login: (body) => request('/auth/login', { method: 'POST', body }),
  logout: () => request('/auth/logout', { method: 'POST' }),
  providers: () => request('/auth/providers'),
  me: () => request('/members/me'),
  myRank: (period = 'all') => request('/members/me/rank', { params: { period } }),
  myPredictions: (params) => request('/members/me/predictions', { params }),
  setFavoriteTeam: (teamId) => request('/members/me/favorite-team', { method: 'PUT', body: { teamId } }),
  clearFavoriteTeam: () => request('/members/me/favorite-team', { method: 'DELETE' }),
  // 뱃지 상점 (승부예측 포인트로 사서 닉네임 옆에 달기)
  badgeShop: () => request('/members/me/badges'),
  buyBadge: (code) => request(`/members/me/badges/${code}`, { method: 'POST' }),
  equipBadge: (code) => request('/members/me/badge', { method: 'PUT', body: { code } }),
  changeNickname: (nickname) => request('/members/me/nickname', { method: 'PATCH', body: { nickname } }),
  changePassword: (currentPassword, newPassword) =>
    request('/members/me/password', { method: 'PATCH', body: { currentPassword, newPassword } }),
  withdraw: (password) => request('/members/me/withdraw', { method: 'POST', body: { password } }),
  // 비밀번호 재설정 · 이메일 인증 (메일 링크의 token)
  forgotPassword: (email) => request('/auth/password/forgot', { method: 'POST', body: { email } }),
  checkResetToken: (token) => request('/auth/password/reset/check', { method: 'POST', body: { token } }),
  resetPassword: (token, newPassword) => request('/auth/password/reset', { method: 'POST', body: { token, newPassword } }),
  verifyEmail: (token) => request('/auth/email/verify', { method: 'POST', body: { token } }),
  resendVerification: () => request('/members/me/email-verification', { method: 'POST' }),

  // 축구 데이터
  leagues: () => request('/leagues'),
  teams: () => request('/teams'),
  squad: (teamId) => request(`/teams/${teamId}/squad`),
  // 팀빌더
  lineupPlayers: (ids) => request('/lineup/players', { params: { ids: ids.join(',') } }),
  lineupPopular: (role, limit = 12) => request('/lineup/popular', { params: { role, limit } }),
  lineupTeam: (teamId) => request(`/lineup/teams/${teamId}`),
  search: (q, limit = 20) => request('/search', { params: { q, limit } }),
  teamProfile: (id) => request(`/teams/${id}/profile`),
  player: (id) => request(`/players/${id}`),
  playerCareer: (id) => request(`/players/${id}/career`),
  career: (params) => request('/career', { params }),
  fixtures: (params) => request('/fixtures', { params }),
  fixture: (id) => request(`/fixtures/${id}`),
  headToHead: (id) => request(`/fixtures/${id}/h2h`),
  matchLineups: (id) => request(`/fixtures/${id}/lineups`),
  ratings: (id) => request(`/fixtures/${id}/ratings`),
  review: (id) => request(`/fixtures/${id}/review`),
  saveRatings: (id, body) => request(`/fixtures/${id}/ratings`, { method: 'PUT', body }),
  featured: () => request('/fixtures/featured'),

  // AI 축구 챗봇
  chatStatus: () => request('/chat/status'),
  chat: (messages) => request('/chat', { method: 'POST', body: { messages } }),
  /** type: goals · assists · points(골+도움), role: FW · MF · DF · GK (없으면 전체) */
  leaders: (leagueId, type = 'goals', size = 50, role = null) =>
    request(`/leagues/${leagueId}/leaders`, { params: { type, size, role } }),
  /** 선수 세부 기록 순위 (API-Football): type = rating · tackles · interceptions · blocks · duelsWon · dribbles · keyPasses · shotsOn · saves · yellowCards */
  playerStats: (leagueId, type = 'rating', role = null, size = 50) =>
    request(`/leagues/${leagueId}/player-stats`, { params: { type, role, size } }),
  /** 통계 화면 팀 기록 (끝난 경기 결과로 계산한 득점 · 실점 · 무실점 · 홈/원정 · 연승) */
  teamStats: (leagueId) => request(`/leagues/${leagueId}/team-stats`),
  standings: (leagueId, season) => request(`/leagues/${leagueId}/standings`, { params: { season } }),
  liveStandings: (leagueId) => request(`/leagues/${leagueId}/standings/live`),
  tournament: (leagueId) => request(`/leagues/${leagueId}/tournament`),
  /** 영문 이름 배열 → { 이름: 엠블럼 주소 } (DB 에 있는 팀만) */
  teamLogos: (names) => request('/teams/logos', { params: { names: names.join(',') } }),

  // 승부예측 / 랭킹
  predictionStats: (fixtureId) => request(`/fixtures/${fixtureId}/predictions`),
  /** score: { home, away } 를 같이 보내면 정확한 스코어 예측도 저장 (없으면 스코어 예측은 지워짐) */
  predict: (fixtureId, pick, score) => request(`/fixtures/${fixtureId}/predictions`, {
    method: 'POST', body: { pick, homeScore: score?.home ?? null, awayScore: score?.away ?? null } }),
  rankings: (size = 50, period = 'all') => request('/rankings', { params: { size, period } }),

  // 해외파
  overseas: () => request('/overseas'),

  // 해외축구 뉴스
  news: (params) => request('/news', { params }),
  /** 해외 매체 (BBC · ESPN · 가디언 RSS + AI 번역). translating 이면 잠시 뒤 다시 요청 */
  newsGlobal: (params) => request('/news/global', { params }),

  // 이적시장
  transfers: (params) => request('/transfers', { params }),

  // 커뮤니티
  posts: (params) => request('/posts', { params }),
  post: (id) => request(`/posts/${id}`),
  createPost: (body) => request('/posts', { method: 'POST', body }),
  updatePost: (id, body) => request(`/posts/${id}`, { method: 'PUT', body }),
  deletePost: (id) => request(`/posts/${id}`, { method: 'DELETE' }),
  likePost: (id) => request(`/posts/${id}/like`, { method: 'POST' }),
  unlikePost: (id) => request(`/posts/${id}/like`, { method: 'DELETE' }),
  uploadImage: (file) => upload('/uploads/images', file),
  myTactics: () => request('/tactics/me'),
  saveTactic: (title, board) => request('/tactics', { method: 'POST', body: { title, data: JSON.stringify(board) } }),
  updateTactic: (id, title, board) => request(`/tactics/${id}`, { method: 'PUT', body: { title, data: JSON.stringify(board) } }),
  deleteTactic: (id) => request(`/tactics/${id}`, { method: 'DELETE' }),
  sharedTactic: (code) => request(`/tactics/shared/${code}`),
  reportPost: (id, reason, detail) => request(`/posts/${id}/report`, { method: 'POST', body: { reason, detail } }),

  // 관리자 (ADMIN 만)
  adminStats: () => request('/admin/stats'),
  adminReports: (params) => request('/admin/reports', { params }),
  adminPostReports: (postId) => request(`/admin/posts/${postId}/reports`),
  adminBlind: (postId) => request(`/admin/posts/${postId}/blind`, { method: 'POST' }),
  adminKeep: (postId) => request(`/admin/posts/${postId}/keep`, { method: 'POST' }),
  adminDeletePost: (postId) => request(`/admin/posts/${postId}`, { method: 'DELETE' }),
  adminMembers: (params) => request('/admin/members', { params }),
  adminChangeRole: (memberId, role) => request(`/admin/members/${memberId}/role`, { method: 'PATCH', body: { role } }),
  adminSuspend: (memberId, days, reason) => request(`/admin/members/${memberId}/suspension`, { method: 'POST', body: { days, reason } }),
  adminUnsuspend: (memberId) => request(`/admin/members/${memberId}/suspension`, { method: 'DELETE' }),
  comments: (postId) => request(`/posts/${postId}/comments`),
  createComment: (postId, content) => request(`/posts/${postId}/comments`, { method: 'POST', body: { content } }),
  deleteComment: (id) => request(`/comments/${id}`, { method: 'DELETE' }),
};
