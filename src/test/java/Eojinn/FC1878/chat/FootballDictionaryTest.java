package Eojinn.FC1878.chat;

import Eojinn.FC1878.chat.FootballDictionary.Derby;
import Eojinn.FC1878.chat.FootballDictionary.Result;
import Eojinn.FC1878.chat.FootballDictionary.Term;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 챗봇의 축구 사전 검색. 데이터는 frontend/src/data/dictionary.json (build.gradle 이 classpath 로 복사)
 */
class FootballDictionaryTest {

    static FootballDictionary dictionary;

    /** 모든 테스트 전에 축구 사전 파일을 한 번 읽어 둠 */
    @BeforeAll
    static void load() {
        dictionary = new FootballDictionary(JsonMapper.builder().build());
    }

    @Test
    @DisplayName("사전 파일이 classpath 에 복사되어 있음 (build.gradle processResources)")
    void loaded() {
        assertThat(dictionary.term("offside")).isPresent();
    }

    @Test
    @DisplayName("용어 이름이 같으면 맨 위")
    void exactTerm() {
        Result r = dictionary.search("오프사이드", 3, 2);
        assertThat(r.terms()).extracting(Term::id).first().isEqualTo("offside");
        assertThat(r.terms()).extracting(Term::id).contains("offside-trap");
    }

    @Test
    @DisplayName("괄호 속 약어 · 영문으로도 찾음 (xG, PK, Gegenpressing)")
    void aliases() {
        assertThat(dictionary.search("PK", 3, 2).terms()).extracting(Term::id).first().isEqualTo("penalty");
        assertThat(dictionary.search("gegenpressing", 3, 2).terms()).extracting(Term::id).first().isEqualTo("gegenpressing");
        assertThat(dictionary.search("xG", 3, 2).terms()).isNotEmpty();
    }

    @Test
    @DisplayName("두 팀 이름만 말해도 그 더비를 찾음")
    void derbyByTeams() {
        Result r = dictionary.search("아스널 토트넘", 3, 2);
        assertThat(r.derbies()).extracting(Derby::id).first().isEqualTo("north-london");
    }

    @Test
    @DisplayName("더비 이름으로 찾기")
    void derbyByName() {
        assertThat(dictionary.search("로즈 더비", 3, 2).derbies()).extracting(Derby::id).first().isEqualTo("roses");
    }

    @Test
    @DisplayName("없는 말은 빈 결과")
    void notFound() {
        Result r = dictionary.search("qwerty", 3, 2);
        assertThat(r.terms()).isEmpty();
        assertThat(r.derbies()).isEmpty();
    }

    @Test
    @DisplayName("비교용 이름: 악센트 · 띄어쓰기 · 대소문자 무시")
    void key() {
        assertThat(FootballDictionary.key("Barça")).isEqualTo("barca");
        assertThat(FootballDictionary.key("노스 런던 더비")).isEqualTo("노스런던더비");
        assertThat(FootballDictionary.key(null)).isEmpty();
    }
}
