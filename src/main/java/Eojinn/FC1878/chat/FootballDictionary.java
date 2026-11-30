package Eojinn.FC1878.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.text.Normalizer;
import java.util.*;

/**
 * 사이트 "축구 사전" (용어 · 더비 유래) 검색. 챗봇 도구 lookup_dictionary 가 씀.
 * 데이터: frontend/src/data/dictionary.json → 빌드 때 classpath 의 dictionary/dictionary.json 으로 복사됨 (build.gradle).
 * 파일이 없으면(복사 전) 빈 사전으로 동작하고 경고만 남김.
 */
@Slf4j
@Component
public class FootballDictionary {

    private static final String PATH = "dictionary/dictionary.json";

    private final ObjectMapper objectMapper;
    private volatile Data data;

    public FootballDictionary(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record Term(String id, String ko, String en, String category, String desc, List<String> see) {
    }

    public record DerbyTeam(String ko, List<String> en) {
    }

    public record Derby(String id, String name, String en, String country, List<DerbyTeam> teams, Integer since,
                        String summary, List<String> origin, List<String> points, List<String> terms) {
    }

    public record Category(String key, String label) {
    }

    public record Data(List<Category> categories, List<Term> terms, List<Derby> derbies) {
    }

    /** 검색 결과 (점수 높은 순) */
    public record Result(List<Term> terms, List<Derby> derbies) {
    }

    private Data data() {
        Data d = data;
        if (d != null) return d;
        synchronized (this) {
            if (data != null) return data;
            ClassPathResource res = new ClassPathResource(PATH);
            if (!res.exists()) {
                log.warn("축구 사전 파일({})이 없어요. gradlew bootRun 으로 다시 빌드하면 frontend/src/data/dictionary.json 이 복사돼요.", PATH);
                data = new Data(List.of(), List.of(), List.of());
            } else {
                try (InputStream in = res.getInputStream()) {
                    data = objectMapper.readValue(in, Data.class);
                    log.info("축구 사전 불러옴: 용어 {}개, 더비 {}개", data.terms().size(), data.derbies().size());
                } catch (Exception e) {
                    log.warn("축구 사전을 읽지 못했어요: {}", e.getMessage());
                    data = new Data(List.of(), List.of(), List.of());
                }
            }
            return data;
        }
    }

    public Optional<Term> term(String id) {
        return data().terms().stream().filter(t -> t.id().equals(id)).findFirst();
    }

    /** 용어 이름 · 영문 · 더비 이름 · 팀 이름을 먼저 보고, 없으면 설명 본문에서 찾음 */
    public Result search(String query, int maxTerms, int maxDerbies) {
        String q = key(query);
        if (q.isEmpty()) return new Result(List.of(), List.of());
        List<String> words = Arrays.stream(query.split("[\\s,·/]+")).map(FootballDictionary::key)
                .filter(w -> w.length() >= 2).toList();

        Map<Term, Integer> termScore = new LinkedHashMap<>();
        for (Term t : data().terms()) {
            int s = score(q, words, List.of(t.ko(), t.en(), t.id()), List.of(t.desc()));
            if (s > 0) termScore.put(t, s);
        }
        Map<Derby, Integer> derbyScore = new LinkedHashMap<>();
        for (Derby d : data().derbies()) {
            List<String> names = new ArrayList<>(List.of(d.name(), d.en(), d.id()));
            d.teams().forEach(t -> { names.add(t.ko()); names.addAll(t.en()); });
            List<String> body = new ArrayList<>();
            body.add(d.summary());
            if (d.origin() != null) body.addAll(d.origin());
            int s = score(q, words, names, body);
            // "아스널 토트넘"처럼 두 팀을 모두 말하면 그 더비를 크게 올림
            long teamHits = d.teams().stream().filter(t -> words.stream().anyMatch(w ->
                    key(t.ko()).contains(w) || t.en().stream().anyMatch(e -> key(e).contains(w)))).count();
            if (teamHits >= 2) s += 60;
            if (s > 0) derbyScore.put(d, s);
        }
        return new Result(top(termScore, maxTerms), top(derbyScore, maxDerbies));
    }

    /** 이름이 같으면 100, 이름에 포함 60, 단어가 이름에 포함 30, 본문에만 있으면 10 */
    private static int score(String q, List<String> words, List<String> names, List<String> body) {
        int best = 0;
        for (String n : names) {
            if (n == null) continue;
            // "페널티킥 (PK)" · "옐로카드 · 레드카드" 처럼 여러 이름이 한 칸에 있는 경우 나눠서도 비교
            for (String part : n.split("[()·/]")) {
                String k = key(part);
                if (k.isEmpty()) continue;
                if (k.equals(q)) best = Math.max(best, 100);
                else if (k.length() >= 2 && (k.contains(q) || q.contains(k))) best = Math.max(best, 60);
                else if (words.stream().anyMatch(w -> k.contains(w) || (k.length() >= 2 && w.contains(k)))) best = Math.max(best, 30);
            }
        }
        if (best == 0 && q.length() >= 2) {
            for (String b : body) {
                if (b != null && key(b).contains(q)) return 10;
            }
        }
        return best;
    }

    private static <T> List<T> top(Map<T, Integer> scores, int n) {
        return scores.entrySet().stream()
                .sorted(Map.Entry.<T, Integer>comparingByValue().reversed())
                .limit(n).map(Map.Entry::getKey).toList();
    }

    /** 비교용: 악센트 · 기호 · 띄어쓰기 · 대소문자 무시 (한글은 그대로) */
    static String key(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .transform(x -> Normalizer.normalize(x, Normalizer.Form.NFC))
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9가-힣]", "");
    }
}
