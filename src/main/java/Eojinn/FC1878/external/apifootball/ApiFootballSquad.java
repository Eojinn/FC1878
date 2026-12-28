package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * API-Football 팀별 스쿼드(지금 선수단 · 등번호) 받은 기록. 팀 하나 = 요청 1회, 한 달마다 다시 받음.
 * 받을 팀은 세부 기록에 저장된 팀 로고 주소에서 꺼낸 팀 ID (따로 팀 목록을 받지 않음)
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiFootballSquad extends BaseTimeEntity {

    @Id
    private Integer apiTeamId;

    @Column(length = 100)
    private String teamName;

    /** 받은 선수 수 */
    private Integer players;

    /** 사이트 선수와 맞춰 등번호를 넣은 수 */
    private Integer matched;

    /** 마지막으로 받은 시각 (못 받았으면 null) */
    private LocalDateTime syncedAt;

    /** API-Football 이 보낸 오류 (하루 쉬고 다시) */
    @Column(length = 300)
    private String lastError;

    public static ApiFootballSquad of(Integer apiTeamId) {
        ApiFootballSquad s = new ApiFootballSquad();
        s.apiTeamId = apiTeamId;
        return s;
    }

    /** 받아서 맞춤 */
    public void done(String teamName, int players, int matched, LocalDateTime now) {
        if (teamName != null) this.teamName = teamName.length() > 100 ? teamName.substring(0, 100) : teamName;
        this.players = players;
        this.matched = matched;
        this.syncedAt = now;
        this.lastError = null;
    }

    /** API-Football 오류 (받은 시각은 그대로 → 하루 쉬고 다시) */
    public void failed(String error) {
        this.lastError = error == null ? null : (error.length() > 300 ? error.substring(0, 300) : error);
    }
}
