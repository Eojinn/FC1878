package Eojinn.FC1878.football.domain;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 리그 · 대회 엔티티 (프리미어리그, 챔피언스리그 등). externalId 는 football-data.org 의 대회 id */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class League extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 외부 데이터(football-data.org)의 대회 ID */
    @Column(nullable = false, unique = true)
    private Integer externalId;

    @Column(nullable = false, length = 100)
    private String name;

    /** 화면 표시용 한글 이름 (없으면 name 사용) */
    @Column(length = 100)
    private String koreanName;

    private String country;
    private String logoUrl;

    /** 새 리그 만들기 */
    public static League of(Integer externalId, String name, String country, String logoUrl) {
        League l = new League();
        l.externalId = externalId;
        l.update(name, country, logoUrl);
        return l;
    }

    /** 한글 이름 정하기 */
    public void changeKoreanName(String koreanName) {
        this.koreanName = koreanName;
    }

    /** 화면에 보여 줄 이름 (한글 이름이 있으면 한글) */
    public String getDisplayName() {
        return koreanName != null && !koreanName.isBlank() ? koreanName : name;
    }

    /** football-data.org 에서 받은 최신 이름 · 국가 · 엠블럼으로 갱신 */
    public void update(String name, String country, String logoUrl) {
        this.name = name;
        this.country = country;
        this.logoUrl = logoUrl;
    }
}
