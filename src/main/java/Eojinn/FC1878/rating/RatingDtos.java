package Eojinn.FC1878.rating;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** 팬 평점 요청 · 응답 형식 모음 */
public final class RatingDtos {

    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private RatingDtos() {
    }

    /** 내 평점 저장. 셋 다 비우면 내 평점 삭제 */
    public record RatingRequest(@Min(1) @Max(5) Integer fun,
                                Long momPlayerId,
                                @Size(max = 40) List<@Valid PlayerScore> ratings) {
    }

    /** 선수 한 명의 평점 (1~10) */
    public record PlayerScore(@NotNull Long playerId, @NotNull @Min(1) @Max(10) Integer score) {
    }

    /**
     * 경기 팬 평점.
     * open: 지금 평점을 매길 수 있는지 (경기 종료 후 14일까지), closedReason: 못 매기는 이유
     * homeSquad · awaySquad: 로그인했고 열려 있을 때만 (평점 매길 선수 고르기용)
     */
    public record RatingsResponse(Long fixtureId, boolean open, String closedReason, LocalDate closesOn,
                                  long participants, Double funAverage, long funCount,
                                  List<MomVote> mom, List<PlayerAverage> home, List<PlayerAverage> away,
                                  Mine mine, List<SquadPlayer> homeSquad, List<SquadPlayer> awaySquad) {
    }

    /** MOM 투표 결과 한 줄 (선수, 홈 / 원정, 득표 수, 득표율) */
    public record MomVote(Long playerId, String name, String koreanName, String side, long votes, int percent) {
    }

    /** 선수 평균 평점 (평균, 매긴 사람 수) */
    public record PlayerAverage(Long playerId, String name, String koreanName, String role, double average, long count) {
    }

    /** 내 평점 (재미도, MOM, 선수 평점들) */
    public record Mine(Integer fun, Long momPlayerId, List<PlayerScore> ratings) {
    }

    /** 평점을 매길 수 있는 선수 (선수단) */
    public record SquadPlayer(Long playerId, String name, String koreanName, String role, String position) {
    }
}
