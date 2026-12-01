package Eojinn.FC1878.player;

import Eojinn.FC1878.career.WikidataClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 선수 사진 채우기 (Wikidata 의 사진 P18 → 위키미디어 공용 파일).
 * 서버 시작 12분 뒤, 이후 10분마다 아직 안 찾아본 선수 400명씩 (전체 약 3,100명이 1시간 20분쯤에 한 번 돎).
 * 다른 사람 사진이 붙지 않게 영문 이름 + 생년월일이 둘 다 맞는 축구 선수만 (생년월일을 모르면 넣지 않음).
 * 못 찾은 선수는 30일, 찾은 선수는 90일 뒤에 다시 확인 (사진이 바뀌거나 새로 올라올 수 있어서)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerPhotoSyncService {

    static final int PER_RUN = 400;
    private static final int BATCH = 40;

    private final PlayerRepository playerRepository;
    private final WikidataClient wikidata;
    private final TransactionTemplate tx;

    @Scheduled(initialDelay = 720_000, fixedDelay = 600_000)
    public void fillPhotos() {
        LocalDateTime now = LocalDateTime.now();
        List<Player> targets = playerRepository.findNeedingPhoto(now.minusDays(30), now.minusDays(90), PageRequest.of(0, PER_RUN));
        if (targets.isEmpty()) return;
        int found = 0;
        for (int i = 0; i < targets.size(); i += BATCH) {
            List<Player> batch = targets.subList(i, Math.min(i + BATCH, targets.size()));
            Map<String, List<Map<String, String>>> byName = lookup(batch);
            if (byName == null) return; // Wikidata 연결 실패 → 다음 차례에
            found += tx.execute(s -> save(batch, byName, now));
        }
        log.info("선수 사진 찾기: {}명 중 {}명 찾음", targets.size(), found);
    }

    /** 영문 이름 → [{img, dob}] (사진이 있는 축구 선수만) */
    private Map<String, List<Map<String, String>>> lookup(List<Player> batch) {
        String values = batch.stream().map(Player::getName).distinct()
                .map(n -> "\"" + n.replace("\\", "\\\\").replace("\"", "\\\"") + "\"@en")
                .collect(Collectors.joining(" "));
        List<Map<String, String>> rows = wikidata.query("""
                SELECT ?name ?p ?img ?dob WHERE {
                  VALUES ?name { %s }
                  { ?p rdfs:label ?name } UNION { ?p skos:altLabel ?name }
                  ?p wdt:P106 wd:Q937857 ; wdt:P18 ?img .
                  OPTIONAL { ?p wdt:P569 ?dob }
                }
                """.formatted(values));
        if (rows == null) return null;
        return rows.stream().filter(r -> r.get("name") != null)
                .collect(Collectors.groupingBy(r -> r.get("name").toLowerCase(Locale.ROOT)));
    }

    private int save(List<Player> batch, Map<String, List<Map<String, String>>> byName, LocalDateTime now) {
        int n = 0;
        for (Player detached : batch) {
            Player p = playerRepository.findById(detached.getId()).orElse(null);
            if (p == null) continue;
            String file = pick(byName.getOrDefault(p.getName().toLowerCase(Locale.ROOT), List.of()), p);
            p.markPhoto(file, now);
            if (file != null) n++;
        }
        return n;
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
}
