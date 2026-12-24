package Eojinn.FC1878.career;

import Eojinn.FC1878.career.CareerDtos.CareerResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** 선수 커리어: Wikidata 가 느릴 때(시간 초과)는 "찾지 못함"과 구분하고 저장하지 않음, 성공 · 못 찾음은 저장 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CareerServiceTest {

    private static final LocalDate DOB = LocalDate.parse("1992-07-08");

    @Mock WikidataClient wikidata;
    CareerService service;

    /** true 로 바꾸면 그 질의는 시간 초과(null)처럼 동작 */
    final AtomicBoolean pickFails = new AtomicBoolean();
    final AtomicBoolean careerFails = new AtomicBoolean();

    @BeforeEach
    void setUp() {
        service = new CareerService(wikidata);
        when(wikidata.search(eq("Son Heung-min"), anyString())).thenReturn(List.of("Q439722"));
        // 질의 내용으로 어떤 질의인지 구분해서 답함
        when(wikidata.query(anyString())).thenAnswer(inv -> {
            String q = inv.getArgument(0);
            if (q.contains("VALUES ?p")) {   // 후보 고르기
                return pickFails.get() ? null : List.of(Map.of("p", "http://www.wikidata.org/entity/Q439722",
                        "dob", "1992-07-08T00:00:00Z", "kr", "true"));
            }
            if (q.contains("p:P54")) {        // 소속팀 이력
                return careerFails.get() ? null : List.of(Map.of("st", "s1", "en", "Tottenham Hotspur F.C.",
                        "ko", "토트넘 홋스퍼 FC", "start", "2015-08-28T00:00:00Z", "startPrecision", "11",
                        "loan", "false", "national", "false"));
            }
            if (q.contains("P1532")) {        // 국적
                return List.of(Map.of("ko", "대한민국", "en", "South Korea"));
            }
            return List.of(Map.of("label", "Son Heung-min", "ko", "손흥민", "dob", "1992-07-08T00:00:00Z")); // 프로필
        });
    }

    @Test
    @DisplayName("성공하면 커리어를 돌려주고 저장해 둠 (두 번째는 Wikidata 를 다시 부르지 않음)")
    void foundIsCached() {
        CareerResponse r = service.lookup("Son Heung-min", "en", DOB, true);
        assertThat(r.found()).isTrue();
        assertThat(r.unavailable()).isFalse();
        assertThat(r.koreanName()).isEqualTo("손흥민");
        assertThat(r.nationality()).isEqualTo("대한민국");
        assertThat(r.clubs()).extracting(CareerDtos.CareerEntry::team).containsExactly("토트넘 홋스퍼 FC");

        service.lookup("Son Heung-min", "en", DOB, true);
        verify(wikidata, times(1)).search(anyString(), anyString());
    }

    @Test
    @DisplayName("이름 검색이 실패(null)하면 unavailable, 저장하지 않아 다음에 다시 시도")
    void searchFailureIsNotCached() {
        when(wikidata.search(eq("Son Heung-min"), anyString())).thenReturn(null);
        CareerResponse r = service.lookup("Son Heung-min", "en", DOB, true);
        assertThat(r.found()).isFalse();
        assertThat(r.unavailable()).isTrue();

        service.lookup("Son Heung-min", "en", DOB, true);
        verify(wikidata, times(2)).search(anyString(), anyString());
    }

    @Test
    @DisplayName("후보 고르기 질의가 시간 초과면 '찾지 못함'으로 저장하지 않음 → Wikidata 가 돌아오면 바로 찾음")
    void pickTimeoutIsNotCachedAsNotFound() {
        pickFails.set(true);
        CareerResponse first = service.lookup("Son Heung-min", "en", DOB, true);
        assertThat(first.unavailable()).isTrue();

        pickFails.set(false);
        CareerResponse second = service.lookup("Son Heung-min", "en", DOB, true);
        assertThat(second.found()).isTrue();
    }

    @Test
    @DisplayName("동시에 보낸 세 질의 중 소속팀 이력이 시간 초과면 unavailable")
    void careerTimeoutIsUnavailable() {
        careerFails.set(true);
        CareerResponse r = service.lookup("Son Heung-min", "en", DOB, true);
        assertThat(r.unavailable()).isTrue();
        assertThat(r.found()).isFalse();
    }

    @Test
    @DisplayName("검색 결과가 정말 없으면 '찾지 못함'으로 저장 (unavailable 아님)")
    void notFoundIsCached() {
        when(wikidata.search(eq("Nobody"), anyString())).thenReturn(List.of());
        CareerResponse r = service.lookup("Nobody", "en", null, false);
        assertThat(r.found()).isFalse();
        assertThat(r.unavailable()).isFalse();

        service.lookup("Nobody", "en", null, false);
        verify(wikidata, times(1)).search(eq("Nobody"), anyString());
    }

    @Test
    @DisplayName("이름 검색으로 못 고르면 생년월일이 같은 축구 선수 중 성이 같은 사람으로 찾음 (흔한 이름 · 표기 차이)")
    void fallbackByBirthDate() {
        LocalDate dob = LocalDate.parse("2001-02-12");
        when(wikidata.searchFootballers("Joao Gomes")).thenReturn(List.of());
        when(wikidata.search(eq("Joao Gomes"), anyString())).thenReturn(List.of());
        // setUp 의 답(질의 내용으로 구분)보다 먼저: 생년월일 질의에는 후보 두 명
        doReturn(List.of(
                Map.of("p", "http://www.wikidata.org/entity/Q100", "label", "João Gomes", "alt", "João Victor Gomes da Silva"),
                Map.of("p", "http://www.wikidata.org/entity/Q200", "label", "Someone Else")))
                .when(wikidata).query(contains("wdt:P569 \"2001-02-12"));

        CareerResponse r = service.lookup("Joao Gomes", "en", dob, false);

        assertThat(r.found()).isTrue();
        assertThat(r.wikidataId()).isEqualTo("Q100");
    }

    @Test
    @DisplayName("저장해 둔 Wikidata 번호로 바로 가져옴 (이름 검색 안 함)")
    void lookupById() {
        CareerResponse r = service.lookupById("Q439722");
        assertThat(r.found()).isTrue();
        assertThat(r.wikidataId()).isEqualTo("Q439722");
        verify(wikidata, never()).search(anyString(), anyString());
        assertThat(service.lookupById("abc").found()).isFalse();
    }

    @Test
    @DisplayName("같은 생년월일 후보 고르기: 성이 겹치는 사람이 하나면 그 사람, 여럿이면 두 낱말 이상 겹칠 때만")
    void pickByName() {
        assertThat(CareerService.pickByName("Nicolás Domínguez", Map.of(
                "Q1", java.util.Set.of("Nicolas Dominguez"), "Q2", java.util.Set.of("Other Player")))).isEqualTo("Q1");
        assertThat(CareerService.pickByName("Joao Gomes", Map.of(
                "Q1", java.util.Set.of("João Gomes"), "Q2", java.util.Set.of("Pedro Gomes")))).isEqualTo("Q1");
        assertThat(CareerService.pickByName("Danny Ward", Map.of(
                "Q1", java.util.Set.of("Ward"), "Q2", java.util.Set.of("Joel Ward")))).isNull();
        assertThat(CareerService.words("Heung-Min Son")).containsExactly("heung", "min", "son");
    }
}
