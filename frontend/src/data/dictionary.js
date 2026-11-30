/*
 * 축구 사전 (용어 · 더비/라이벌 매치).
 * 데이터는 같은 폴더의 dictionary.json 하나에만 있어요. 화면(이 파일)과 AI 챗봇(서버)이 같은 파일을 씀:
 * Gradle 이 빌드할 때 dictionary.json 을 서버 쪽 resources/dictionary/ 로 복사해요 (build.gradle 의 processResources).
 *
 * 새 항목은 dictionary.json 의 배열에 객체 하나를 추가하면 화면과 챗봇에 바로 반영돼요.
 * - categories: { key, label }
 * - terms: { id, ko, en, category, desc, see?: [관련 용어 id] }
 * - derbies: { id, name, en, country, teams: [{ ko, en: [영문 이름들] }, …], since?, summary, origin: [문단], points: [한 줄 사실], terms?: [용어 id] }
 *   teams.en 에 football-data.org 팀 이름(짧은 이름·정식 이름)을 적으면 우리 사이트 팀 페이지로 연결돼요.
 */
import data from './dictionary.json';

export const TERM_CATEGORIES = data.categories;
export const TERMS = data.terms;
export const DERBIES = data.derbies;

/* ── 팀 이름으로 더비 찾기 (경기 상세 배지 · 팀 연결용) ── */

/** 비교용 이름: 악센트·기호·대소문자 무시 ("Barça" → "barca") */
export function nameKey(name) {
  // NFD 로 악센트를 떼고 다시 NFC 로 합침 (한글이 자모로 쪼개진 채 남지 않게)
  return (name ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').normalize('NFC')
    .toLowerCase().replace(/[^a-z0-9가-힣]/g, '');
}

/** 우리 사이트 팀 이름이 더비의 그 팀인지 (영문 이름들 + 한글 이름) */
export function isSameTeam(derbyTeam, siteTeamName) {
  const key = nameKey(siteTeamName);
  if (!key) return false;
  if ([...derbyTeam.en, derbyTeam.ko].some((n) => nameKey(n) === key)) return true;
  // 한글 줄임 이름 ("토트넘" → 토트넘 홋스퍼)
  return /^[가-힣]{2,}$/.test(key) && nameKey(derbyTeam.ko).startsWith(key);
}

/** 두 팀이 맞붙는 더비 (순서 상관없음). 없으면 null */
export function findDerby(homeName, awayName) {
  return DERBIES.find(({ teams: [a, b] }) =>
    (isSameTeam(a, homeName) && isSameTeam(b, awayName)) || (isSameTeam(a, awayName) && isSameTeam(b, homeName))) ?? null;
}
