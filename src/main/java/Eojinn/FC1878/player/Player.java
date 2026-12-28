package Eojinn.FC1878.player;

import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 선수 한 명. football-data.org 스쿼드 동기화로 채워짐 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Player extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer externalId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 40)
    private String position;

    /** GK / DF / MF / FW */
    @Column(nullable = false, length = 2)
    private String role;

    private Integer shirtNumber;

    @Column(length = 60)
    private String nationality;

    private LocalDate dateOfBirth;

    /** 한글 이름 (Wikidata 에서 찾아서 채움, 못 찾으면 null) */
    @Column(length = 60)
    private String koreanName;

    private LocalDateTime koreanNameCheckedAt;

    /** Wikidata 번호 (Q…, 커리어를 생년월일로 확인해 찾았을 때 저장 → 다음부터 이름 검색 없이 바로) */
    @Column(length = 20)
    private String wikidataId;

    /** 등번호를 Wikidata 에서 찾아본 시각 (football-data 무료 데이터엔 등번호가 거의 없음) */
    private LocalDateTime shirtNumberCheckedAt;

    /** 등번호 출처: FD(football-data) > AF(API-Football 스쿼드) > WD(Wikidata). 앞쪽이 넣은 번호는 뒤쪽이 덮어쓰지 않음 */
    @Column(length = 2)
    private String shirtNumberSource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    /** 팀이 아직 DB에 없을 때도 보여줄 수 있게 이름·엠블럼을 같이 저장 */
    @Column(length = 100)
    private String teamName;

    private String teamLogoUrl;

    /** 마지막으로 스쿼드에서 확인된 시각 (오래 안 보이면 삭제) */
    @Column(nullable = false)
    private LocalDateTime syncedAt;

    /** 사진: 위키미디어 공용 파일 이름 (PlayerPhoto 로 주소를 만듦) */
    @Column(length = 255)
    private String photo;

    private LocalDateTime photoCheckedAt;

    /** 사진 속 얼굴 위치 (FaceLocator, 사진 크기에 대한 비율). photoRatio 가 있으면 분석을 마친 것 */
    // 이름이 대문자 한 글자로 끝나면(photoFaceX) 기본 규칙이 photo_facex 로 바꿔서 칸 이름을 직접 적음
    @Column(name = "photo_face_x")
    private Double photoFaceX;
    @Column(name = "photo_face_y")
    private Double photoFaceY;
    @Column(name = "photo_face_w")
    private Double photoFaceW;
    @Column(name = "photo_ratio")
    private Double photoRatio;

    /** 사진 조회 결과 기록 (못 찾았으면 사진은 그대로 두고 시각만). 사진이 바뀌면 얼굴 위치를 다시 찾게 비움 */
    public void markPhoto(String file, LocalDateTime checkedAt) {
        if (file != null && !file.isBlank() && !file.equals(this.photo)) {
            this.photo = file;
            markFace(null, null);
        }
        this.photoCheckedAt = checkedAt;
    }

    /** 얼굴 분석 결과 (ratio 만 있고 face 가 null 이면 얼굴을 못 찾은 사진) */
    public void markFace(Double ratio, PhotoFocus face) {
        this.photoRatio = ratio;
        this.photoFaceX = face == null ? null : face.x();
        this.photoFaceY = face == null ? null : face.y();
        this.photoFaceW = face == null ? null : face.w();
    }

    /** 사진은 있는데 아직 얼굴 위치를 찾지 않았는지 */
    public boolean needsFaceAnalysis() {
        return photo != null && photoRatio == null;
    }

    /** 얼굴을 찾은 사진이면 그 위치, 아니면 null (화면은 위쪽 가운데 기준) */
    public PhotoFocus photoFocus() {
        if (photo == null || photoFaceW == null || photoRatio == null) return null;
        return new PhotoFocus(photoFaceX, photoFaceY, photoFaceW, photoRatio);
    }

    /** 원하는 폭(px)의 사진 주소 */
    public String photoUrl(int width) {
        return PlayerPhoto.url(photo, width);
    }

    /** 한글 이름 조회 결과 기록 (못 찾았으면 koreanName 은 그대로 두고 시각만) */
    /** 커리어로 확인한 Wikidata 번호 저장 */
    public void markWikidataId(String qid) {
        if (qid != null && qid.matches("Q\\d+")) this.wikidataId = qid;
    }

    public void markKoreanName(String koreanName, LocalDateTime checkedAt) {
        if (koreanName != null && !koreanName.isBlank()) this.koreanName = koreanName.trim();
        this.koreanNameCheckedAt = checkedAt;
    }

    /** 등번호 조회 결과 기록 (못 찾았으면 번호는 그대로 두고 시각만) */
    /** 지금 팀 이름 후보 (등번호를 찾을 때 Wikidata 의 소속팀과 비교): 영문 이름 · 화면 이름 */
    public List<String> teamNames() {
        List<String> names = new ArrayList<>();
        if (team != null && team.getName() != null) names.add(team.getName());
        if (teamName != null) names.add(teamName);
        return names;
    }

    /** Wikidata 등번호 조회 결과 기록 (1~99 만, football-data · API-Football 이 넣은 번호는 그대로). 조회한 시각은 항상 기록 */
    public void markShirtNumber(Integer number, LocalDateTime checkedAt) {
        if (validNumber(number) && (shirtNumberSource == null || SOURCE_WIKIDATA.equals(shirtNumberSource))) {
            this.shirtNumber = number;
            this.shirtNumberSource = SOURCE_WIKIDATA;
        }
        this.shirtNumberCheckedAt = checkedAt;
    }

    /** API-Football 스쿼드의 지금 등번호 (1~99 만, football-data 가 넣은 번호는 그대로). @return 넣었으면 true */
    public boolean markApiShirtNumber(Integer number) {
        if (!validNumber(number) || SOURCE_FOOTBALL_DATA.equals(shirtNumberSource)) return false;
        this.shirtNumber = number;
        this.shirtNumberSource = SOURCE_API_FOOTBALL;
        return true;
    }

    public static final String SOURCE_FOOTBALL_DATA = "FD";
    public static final String SOURCE_API_FOOTBALL = "AF";
    public static final String SOURCE_WIKIDATA = "WD";

    private static boolean validNumber(Integer n) {
        return n != null && n > 0 && n < 100;
    }

    /** "2001-09-05" → 날짜 (형식이 다르면 null) */
    public static LocalDate parseDate(String s) {
        try {
            return s == null || s.length() < 10 ? null : LocalDate.parse(s.substring(0, 10));
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    /** 새 선수 만들기 (football-data.org 선수 id) */
    public static Player create(Integer externalId) {
        Player p = new Player();
        p.externalId = externalId;
        return p;
    }

    /** football-data.org 에서 받은 최신 정보로 갱신 (팀이 바뀌면 예전 등번호는 지움) */
    public void update(String name, String position, Integer shirtNumber, String nationality, LocalDate dateOfBirth,
                       Team team, String teamName, String teamLogoUrl, LocalDateTime syncedAt) {
        this.name = name;
        if (dateOfBirth != null) this.dateOfBirth = dateOfBirth;
        this.position = position;
        this.role = PlayerRole.of(position);
        String newTeamName = team != null ? team.getDisplayName() : teamName;
        boolean moved = this.teamName != null && newTeamName != null && !this.teamName.equals(newTeamName);
        if (shirtNumber != null) {
            this.shirtNumber = shirtNumber;
            this.shirtNumberSource = SOURCE_FOOTBALL_DATA;
        } else if (moved) {
            // 이적: 예전 팀 등번호는 버리고 곧 다시 찾게 (API-Football 스쿼드 · Wikidata)
            this.shirtNumber = null;
            this.shirtNumberSource = null;
            this.shirtNumberCheckedAt = null;
        }
        this.nationality = nationality;
        this.team = team;
        this.teamName = newTeamName;
        this.teamLogoUrl = team != null && team.getLogoUrl() != null ? team.getLogoUrl() : teamLogoUrl;
        this.syncedAt = syncedAt;
    }
}