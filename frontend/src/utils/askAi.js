/**
 * 어디서든 AI 챗봇 창을 열고 질문 보내기 (예: 축구 사전의 "AI에게 더 묻기" 버튼).
 * ChatWidget 이 이 이벤트를 듣고 창을 연 뒤 바로 질문해요.
 */
export const ASK_EVENT = 'fc1878:ask';

/** 챗봇 창을 열고 이 질문을 바로 보내게 함 (어느 화면에서든) */
export function askAi(question) {
  window.dispatchEvent(new CustomEvent(ASK_EVENT, { detail: { question } }));
}

