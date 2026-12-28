package Eojinn.FC1878.player;

import Eojinn.FC1878.career.WikidataClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 선수 사진 채우기 (Wikidata 의 사진 P18 → 위키미디어 공용 파일) + 사진 속 얼굴 위치 찾기 + 실제 등번호.
 * 등번호: Wikidata 소속팀 기록(P54) 중 끝나지 않은 기록의 등번호(P1618), 그 팀 이름이 우리 DB 의 지금 팀과 같을 때만.
 * 서버 시작 12분 뒤, 이후 10분마다 아직 안 찾아본 선수 400명씩 (전체 약 3,100명이 1시간 20분쯤에 한 번 돎).
 * 다른 사람 사진이 붙지 않게 영문 이름 + 생년월일이 둘 다 맞는 축구 선수만 (생년월일을 모르면 넣지 않음).
 * 못 찾은 선수는 30일, 찾은 선수는 90일 뒤에 다시 확인 (사진이 바뀌거나 새로 올라올 수 있어서).
 * 얼굴 위치: 새로 찾은 사진 + 예전에 찾은 사진을 한 번에 FACE_PER_RUN 장씩 내려받아 FaceLocator 로 분석 (이미지는 저장 안 함)
 */
@Slf4j
@Service
public class PlayerPhotoSyncService {

    static final int PER_RUN = 400;
    static final int FACE_PER_RUN = 150;
    /** Wikidata 에 한 번에 묻는 선수 수 (작을수록 질의가 가벼워 시간 초과 · 한도 초과가 줄어듦) */
    private static final int BATCH = 20;
    /** 질의 사이 쉬는 시간 */
    private static final long BATCH_GAP_MS = 1_500;
    private static final String USER_AGENT = "FC1878/1.0 (https://github.com/Eojinn/FC1878; football community side project)";

    private final PlayerRepository playerRepository;
    private final WikidataClient wikidata;
    private final TransactionTemplate tx;
    private final FaceLocator faceLocator;
    private final RestClient images;

    /** 선수 사진 동기화에 필요한 것들 준비 */
    public PlayerPhotoSyncService(PlayerRepository playerRepository, WikidataClient wikidata,
                                  TransactionTemplate tx, FaceLocator faceLocator) {
        this.playerRepository = playerRepository;
        this.wikidata = wikidata;
        this.tx = tx;
        this.faceLocator = faceLocator;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.images = RestClient.builder().requestFactory(factory).defaultHeader("User-Agent", USER_AGENT).build();
    }

    /** 주기적으로 실행: 사진이 없는 선수의 사진 찾기 → 사진은 있는데 얼굴 위치를 모르는 선수의 얼굴 찾기 */
    @Scheduled(initialDelay = 720_000, fixedDelay = 600_000)
    public void fillPhotos() {
        findPhotos();
        locateFaces();
    }

    /** 사진 · 등번호가 없는 선수를 조금씩 골라 Wikidata 에서 사진 파일 이름과 지금 팀의 등번호를 찾음 */
    private void findPhotos() {
        LocalDateTime now = LocalDateTime.now();
        List<Player> targets = playerRepository.findNeedingPhoto(now.minusDays(30), now.minusDays(90), PageRequest.of(0, PER_RUN));
        if (targets.isEmpty()) return;
        int[] found = new int[2];   // 사진, 등번호
        for (int i = 0; i < targets.size(); i += BATCH) {
            if (i > 0 && !rest()) return;
            List<Player> batch = targets.subList(i, Math.min(i + BATCH, targets.size()));
            Map<String, List<Map<String, String>>> byName = lookup(batch);
            if (byName == null) return; // Wikidata 연결 실패 → 다음 차례에
            int[] n = tx.execute(s -> save(batch, byName, now));
            found[0] += n[0];
            found[1] += n[1];
        }
        log.info("선수 사진 · 등번호 찾기: {}명 중 사진 {}명, 등번호 {}명 찾음", targets.size(), found[0], found[1]);
    }

    /** 사진은 있는데 얼굴 위치를 아직 안 찾은 선수 → 이미지를 받아 얼굴 찾기 */
    private void locateFaces() {
        if (!faceLocator.available()) return;
        List<Player> targets = playerRepository.findNeedingFace(PageRequest.of(0, FACE_PER_RUN));
        if (targets.isEmpty()) return;
        int faces = 0;
        int done = 0;
        for (Player p : targets) {
            byte[] image = download(p.getPhoto());
            if (image == null) continue;   // 이번엔 못 받음 → 다음 차례에
            Optional<FaceLocator.Analysis> result = faceLocator.analyze(image);
            Double ratio = result.map(FaceLocator.Analysis::ratio).orElse(0.0);   // 0 = 이미지를 못 읽음 (다시 시도 안 함)
            PhotoFocus face = result.map(FaceLocator.Analysis::face).orElse(null);
            tx.executeWithoutResult(s -> playerRepository.findById(p.getId()).ifPresent(fresh -> {
                if (Objects.equals(fresh.getPhoto(), p.getPhoto())) fresh.markFace(ratio, face);
            }));
            done++;
            if (face != null) faces++;
        }
        log.info("선수 사진 얼굴 찾기: {}장 중 {}장 얼굴 찾음", done, faces);
    }

    /** 얼굴 인식용 큰 사진 받기 (실패하면 null) */
    private byte[] download(String file) {
        try {
            return images.get().uri(PlayerPhoto.url(file, PlayerPhoto.LARGE)).retrieve().body(byte[].class);
        } catch (RestClientException e) {
            log.debug("선수 사진 받기 실패 ({}): {}", file, e.getMessage());
            return null;
        }
    }

    /** 영문 이름 → [{img, dob}] (사진이 있는 축구 선수만) */
    private Map<String, List<Map<String, String>>> lookup(List<Player> batch) {
        String values = batch.stream().map(Player::getName).distinct()
                .map(n -> "\"" + n.replace("\\", "\\\\").replace("\"", "\\\"") + "\"@en")
                .collect(Collectors.joining(" "));
        // 사진 · 생년월일 · (끝나지 않은 소속팀 기록의) 등번호와 그 팀 영문 이름
        List<Map<String, String>> rows = wikidata.query("""
                SELECT ?name ?p ?img ?dob ?num ?teamName WHERE {
                  VALUES ?name { %s }
                  { ?p rdfs:label ?name } UNION { ?p skos:altLabel ?name }
                  ?p wdt:P106 wd:Q937857 .
                  OPTIONAL { ?p wdt:P18 ?img }
                  OPTIONAL { ?p wdt:P569 ?dob }
                  OPTIONAL {
                    ?p p:P54 ?st . ?st ps:P54 ?team ; pq:P1618 ?num .
                    FILTER NOT EXISTS { ?st pq:P582 ?end }
                    ?team rdfs:label ?teamName . FILTER(LANG(?teamName) = "en")
                  }
                }
                """.formatted(values));
        if (rows == null) return null;
        return rows.stream().filter(r -> r.get("name") != null)
                .collect(Collectors.groupingBy(r -> r.get("name").toLowerCase(Locale.ROOT)));
    }

    /** 찾은 사진 · 등번호를 선수에게 저장 (생년월일 · 팀 이름이 맞는 사람만). @return [사진 찾은 수, 등번호 찾은 수] */
    private int[] save(List<Player> batch, Map<String, List<Map<String, String>>> byName, LocalDateTime now) {
        int[] n = new int[2];
        for (Player detached : batch) {
            Player p = playerRepository.findById(detached.getId()).orElse(null);
            if (p == null) continue;
            List<Map<String, String>> candidates = byName.getOrDefault(p.getName().toLowerCase(Locale.ROOT), List.of());
            String file = pick(candidates, p);
            p.markPhoto(file, now);
            if (file != null) n[0]++;
            Integer number = pickNumber(candidates, p);
            p.markShirtNumber(number, now);
            if (number != null) n[1]++;
        }
        return n;
    }

    /**
     * 실제 등번호: 생년월일이 같은 한 사람의 끝나지 않은 소속팀 기록 중, 팀 이름이 우리 DB 의 지금 팀과 같은 기록의 번호.
     * (대표팀 번호 · 예전 팀 번호는 팀 이름이 달라서 빠짐) 번호가 둘 이상으로 갈리면 넣지 않음
     */
    static Integer pickNumber(List<Map<String, String>> candidates, Player p) {
        if (p.getDateOfBirth() == null) return null;
        List<String> ours = p.teamNames().stream().map(PlayerPhotoSyncService::teamKey).filter(k -> !k.isEmpty()).toList();
        if (ours.isEmpty()) return null;
        String dob = p.getDateOfBirth().toString();
        List<Map<String, String>> same = candidates.stream()
                .filter(r -> r.get("dob") != null && r.get("dob").startsWith(dob))
                .toList();
        if (same.stream().map(r -> r.get("p")).filter(Objects::nonNull).distinct().count() != 1) return null;
        Set<Integer> numbers = same.stream()
                .filter(r -> r.get("num") != null && r.get("teamName") != null)
                .filter(r -> sameTeam(teamKey(r.get("teamName")), ours))
                .map(r -> parseNumber(r.get("num")))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return numbers.size() == 1 ? numbers.iterator().next() : null;
    }

    /** 팀 이름 비교용: 소문자, 악센트 · 점 · 기호 제거, FC · AFC · CF 같은 꼬리 떼기 ("Tottenham Hotspur F.C." → "tottenham hotspur") */
    public static String teamKey(String name) {
        if (name == null) return "";
        String s = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replace(".", "").replaceAll("[^a-z0-9가-힣 ]", " ");
        s = s.replaceAll("\\b(fc|afc|cf|sc|ac|ssc|as|club|de|futbol|football|calcio|1|04|05|09)\\b", " ")
                .replaceAll("\\s+", " ").trim();
        return s;
    }

    /**
     * 같은 팀인지: 정리한 이름이 같거나, 한쪽 단어가 다른 쪽 단어에 모두 들어 있음 ("bayern munchen" ⊂ "bayern munchen fussball").
     * 글자 일부만 겹치는 건 아님 ("roma" ≠ "romania"), 대표팀 기록은 제외
     */
    public static boolean sameTeam(String theirs, List<String> ours) {
        if (theirs.isEmpty() || theirs.contains("national")) return false;
        Set<String> t = Set.of(theirs.split(" "));
        return ours.stream().anyMatch(o -> {
            if (o.equals(theirs)) return true;
            Set<String> w = Set.of(o.split(" "));
            return t.containsAll(w) || w.containsAll(t);
        });
    }

    /** "7" 이나 "7.0" 같은 값을 등번호로 (1~99 가 아니면 null) */
    private static Integer parseNumber(String raw) {
        try {
            int n = (int) Double.parseDouble(raw.trim());
            return n > 0 && n < 100 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 생년월일이 같은 후보의 사진. 그런 사람이 여럿(서로 다른 Wikidata 항목)이면 누구인지 몰라서 넣지 않음.
     * 한 사람에게 사진이 여러 장이면 첫 장
     */
    static String pick(List<Map<String, String>> candidates, Player p) {
        if (p.getDateOfBirth() == null) return null;
        String dob = p.getDateOfBirth().toString();
        List<Map<String, String>> same = candidates.stream()
                .filter(r -> r.get("dob") != null && r.get("dob").startsWith(dob) && r.get("img") != null)
                .toList();
        long people = same.stream().map(r -> r.getOrDefault("p", r.get("img"))).distinct().count();
        if (people != 1) return null;
        return PlayerPhoto.fileName(same.getFirst().get("img"));
    }

    /**
     * 질의 사이 잠깐 쉬기: Wikidata 는 IP 마다 1분에 쓸 수 있는 질의 시간이 정해져 있어서,
     * 몰아서 보내면 그 사이 선수 페이지의 커리어 조회가 느려짐. @return 서버가 꺼지는 중이면 false
     */
    private static boolean rest() {
        try {
            Thread.sleep(BATCH_GAP_MS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
