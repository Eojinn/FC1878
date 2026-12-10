package Eojinn.FC1878.news;

import Eojinn.FC1878.chat.ChatProperties;
import Eojinn.FC1878.chat.GeminiClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 해외 기사 제목 · 요약을 한국어로 번역 (Gemini, 챗봇과 같은 키).
 * - 번역은 백그라운드에서: 화면은 먼저 원문을 보여 주고, 번역이 끝나면 다시 요청해서 한국어로 바꿈
 * - 번역 결과는 기사 주소별로 서버 메모리에 저장 → 같은 기사는 다시 번역하지 않음 (AI 사용량 아끼기)
 * - 실패(사용량 초과 등)하면 몇 분 동안 번역을 쉬고 원문을 그대로 보여 줌
 */
@Slf4j
@Component
public class NewsTranslator {

    /** 한 번에 번역할 기사 수 */
    static final int BATCH = 20;
    private static final int MAX_CACHE = 2000;
    private static final Duration PAUSE_AFTER_FAIL = Duration.ofMinutes(5);

    private static final String SYSTEM = """
            너는 해외 축구 기사 제목과 요약을 한국 축구 팬이 읽기 좋은 자연스러운 한국어로 옮기는 번역가야.
            - 선수 · 감독 · 구단 · 대회 이름은 한국 언론에서 흔히 쓰는 표기로 (예: Arsenal → 아스널, Bukayo Saka → 부카요 사카, Champions League → 챔피언스리그)
            - 원문에 없는 내용은 더하지 말고, 제목은 짧은 기사 제목 말투로
            - 입력은 [{"id": 번호, "title": 제목, "summary": 요약}] JSON 배열
            - 출력도 같은 id 로 [{"id": 번호, "title": 번역한 제목, "summary": 번역한 요약}] JSON 배열만 (요약이 비어 있으면 빈 글자)
            """;

    private final GeminiClient gemini;
    private final ChatProperties chatProps;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Set<String> pending = ConcurrentHashMap.newKeySet();
    private final Map<String, Translation> cache = Collections.synchronizedMap(new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Translation> eldest) {
            return size() > MAX_CACHE;
        }
    });
    private volatile Instant pausedUntil = Instant.MIN;

    /** Gemini 연결 · 설정 · JSON 읽기 준비 */
    public NewsTranslator(GeminiClient gemini, ChatProperties chatProps, ObjectMapper objectMapper) {
        this.gemini = gemini;
        this.chatProps = chatProps;
        this.objectMapper = objectMapper;
    }

    /** AI 키가 있어서 번역할 수 있는지 */
    public boolean enabled() {
        return chatProps.configured();
    }

    /** 이 기사의 번역 (아직 없으면 null) */
    public Translation get(String link) {
        return cache.get(link);
    }

    /**
     * 번역 안 된 기사를 백그라운드에서 번역 시작.
     * @return 번역 중인 기사가 있으면 true (화면이 잠시 뒤 다시 물어보도록)
     */
    public boolean translateLater(List<Article> articles) {
        if (!enabled() || Instant.now().isBefore(pausedUntil)) return false;
        List<Article> todo = articles.stream().filter(a -> !cache.containsKey(a.link())).toList();
        if (todo.isEmpty()) return false;
        List<Article> fresh = todo.stream().filter(a -> pending.add(a.link())).toList();
        for (int i = 0; i < fresh.size(); i += BATCH) {
            List<Article> batch = fresh.subList(i, Math.min(fresh.size(), i + BATCH));
            executor.submit(() -> run(batch));
        }
        return true;
    }

    /** 한 묶음 번역 (실패하면 잠시 번역을 쉼) */
    private void run(List<Article> batch) {
        try {
            translate(batch).forEach(cache::put);
        } catch (Exception e) {
            pausedUntil = Instant.now().plus(PAUSE_AFTER_FAIL);
            log.warn("해외 기사 번역 실패 ({}개): {} — {}분 동안 원문으로 보여 줘요", batch.size(), e.getMessage(),
                    PAUSE_AFTER_FAIL.toMinutes());
        } finally {
            batch.forEach(a -> pending.remove(a.link()));
        }
    }

    /** Gemini 에 묶음으로 번역 요청 → 기사 주소별 번역 */
    @SuppressWarnings("unchecked")
    Map<String, Translation> translate(List<Article> batch) {
        List<Map<String, Object>> input = new ArrayList<>();
        for (int i = 0; i < batch.size(); i++) {
            Article a = batch.get(i);
            input.add(Map.of("id", i, "title", a.title(), "summary", a.summary() == null ? "" : a.summary()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM))));
        body.put("contents", List.of(Map.of("role", "user",
                "parts", List.of(Map.of("text", objectMapper.writeValueAsString(input))))));
        body.put("generationConfig", Map.of("temperature", 0.2, "responseMimeType", "application/json"));

        String text = textOf(gemini.generate(body, null).body());
        List<Map<String, Object>> out = objectMapper.readValue(text, List.class);
        Map<String, Translation> result = new HashMap<>();
        for (Map<String, Object> row : out) {
            if (!(row.get("id") instanceof Number n) || n.intValue() < 0 || n.intValue() >= batch.size()) continue;
            String title = row.get("title") instanceof String t ? t.trim() : "";
            if (title.isEmpty()) continue;
            String summary = row.get("summary") instanceof String s && !s.isBlank() ? s.trim() : null;
            result.put(batch.get(n.intValue()).link(), new Translation(title, summary));
        }
        return result;
    }

    /** Gemini 응답에서 글자 부분만 */
    @SuppressWarnings("unchecked")
    private static String textOf(Map<String, Object> res) {
        if (res == null || !(res.get("candidates") instanceof List<?> cands) || cands.isEmpty()) {
            throw new IllegalStateException("Gemini 응답에 내용이 없어요");
        }
        Object c = ((Map<String, Object>) cands.get(0)).get("content");
        if (!(c instanceof Map<?, ?> content) || !(content.get("parts") instanceof List<?> parts)) {
            throw new IllegalStateException("Gemini 응답에 내용이 없어요");
        }
        StringBuilder sb = new StringBuilder();
        for (Object p : parts) {
            if (p instanceof Map<?, ?> part && part.get("text") instanceof String t && part.get("thought") == null) sb.append(t);
        }
        return sb.toString();
    }

    /** 번역할 기사 (제목, 요약, 주소) */
    public record Article(String title, String summary, String link, String source, java.time.LocalDateTime publishedAt) {
    }

    /** 번역 결과 (요약은 없을 수 있음) */
    public record Translation(String title, String summary) {
    }
}
