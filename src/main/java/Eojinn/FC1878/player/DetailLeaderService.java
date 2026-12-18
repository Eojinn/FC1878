package Eojinn.FC1878.player;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.apifootball.ApiFootballProperties;
import Eojinn.FC1878.external.apifootball.ApiFootballSync;
import Eojinn.FC1878.external.apifootball.ApiFootballSyncRepository;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.dto.FootballDtos.LeagueResponse;
import Eojinn.FC1878.football.dto.FootballDtos.TeamResponse;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.service.FootballQueryService;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;

/**
 * 선수 세부 기록 순위 (API-Football 에서 받아 둔 player_detail_stat): 평점 · 태클 · 가로채기 · 블록 · 경합 승리 ·
 * 드리블 성공 · 키패스 · 유효 슈팅 · 선방 · 경고. 포지션(GK · DF · MF · FW)으로 거를 수 있음
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DetailLeaderService {

    /** 평점 순위에 들려면 리그 최다 출전 시간의 이만큼 이상 뛰어야 함 (조금 뛰고 평점만 높은 선수 빼기) */
    static final double RATING_MIN_SHARE = 0.4;

    private final LeagueRepository leagueRepository;
    private final PlayerDetailStatRepository statRepository;
    private final ApiFootballSyncRepository syncRepository;
    private final ApiFootballProperties props;
    private final FootballQueryService queryService;
    private final FootballApiProperties footballProps;

    /** 순위 종류: 값 꺼내는 방법과 화면 이름 */
    public enum Type {
        RATING("평점", s -> s.getRating()),
        TACKLES("태클", s -> num(s.getTackles())),
        INTERCEPTIONS("가로채기", s -> num(s.getInterceptions())),
        BLOCKS("블록", s -> num(s.getBlocks())),
        DUELS_WON("경합 승리", s -> num(s.getDuelsWon())),
        DRIBBLES("드리블 성공", s -> num(s.getDribblesSuccess())),
        KEY_PASSES("키패스", s -> num(s.getKeyPasses())),
        SHOTS_ON("유효 슈팅", s -> num(s.getShotsOn())),
        SAVES("선방", s -> num(s.getSaves())),
        YELLOW_CARDS("경고", s -> num(s.getYellowCards()));

        final String label;
        final Function<PlayerDetailStat, Double> value;

        Type(String label, Function<PlayerDetailStat, Double> value) {
            this.label = label;
            this.value = value;
        }

        /** 주소의 type 값 (rating · tackles · duelsWon …) → 종류. 모르면 null */
        public static Type parse(String s) {
            if (s == null) return null;
            String compact = s.replace("_", "").toLowerCase(Locale.ROOT);
            for (Type t : values()) {
                if (t.name().replace("_", "").toLowerCase(Locale.ROOT).equals(compact)) return t;
            }
            return null;
        }
    }

    private static Double num(Integer v) {
        return v == null ? null : v.doubleValue();
    }

    /** 리그의 세부 기록 순위 (상위 size 명, role 을 주면 그 포지션만). 기록이 없으면 빈 목록과 동기화 상태만 */
    public DetailLeadersResponse leaders(Long leagueId, Type type, String role, int size) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEAGUE_NOT_FOUND));
        String onlyRole = role == null ? null : role.toUpperCase(Locale.ROOT);
        if (onlyRole != null && !Set.of("GK", "DF", "MF", "FW").contains(onlyRole)) onlyRole = null;
        Integer season = statRepository.latestSeason(leagueId);
        // 순위표의 이번 시즌 (세부 기록이 무료 플랜이라 지난 시즌이면 화면에서 알려 주려고)
        Integer currentSeason = queryService.defaultSeason(leagueId, footballProps.season());
        Status status = status(league, currentSeason);
        if (season == null) {
            return new DetailLeadersResponse(LeagueResponse.from(league), type.name(), type.label, onlyRole, null, currentSeason,
                    status, List.of(), List.of());
        }

        List<PlayerDetailStat> all = statRepository.findByLeagueAndSeason(leagueId, season);
        int maxMinutes = all.stream().mapToInt(s -> s.getMinutes() == null ? 0 : s.getMinutes()).max().orElse(0);
        int minMinutes = type == Type.RATING ? (int) Math.ceil(maxMinutes * RATING_MIN_SHARE) : 1;
        String r = onlyRole;
        // 값이 있는 선수만 → 값 큰 순 → 같으면 출전 시간 적은 순 → 이름
        List<PlayerDetailStat> sorted = all.stream()
                .filter(s -> r == null || r.equals(s.getRole()))
                .filter(s -> s.getMinutes() != null && s.getMinutes() >= minMinutes)
                .filter(s -> type.value.apply(s) != null && type.value.apply(s) > 0)
                .sorted(Comparator.comparing((PlayerDetailStat s) -> type.value.apply(s)).reversed()
                        .thenComparing(PlayerDetailStat::getMinutes)
                        .thenComparing(PlayerDetailStat::getName))
                .toList();

        List<DetailRow> rows = new ArrayList<>();
        List<DetailRow> koreans = new ArrayList<>();
        Double prev = null;
        int rank = 0;
        for (int i = 0; i < sorted.size(); i++) {
            PlayerDetailStat s = sorted.get(i);
            Double v = type.value.apply(s);
            if (!v.equals(prev)) rank = i + 1; // 같은 기록이면 같은 순위
            prev = v;
            DetailRow row = toRow(rank, s, type, v);
            if (i < size) rows.add(row);
            if (row.korean()) koreans.add(row);
        }
        return new DetailLeadersResponse(LeagueResponse.from(league), type.name(), type.label, onlyRole, season, currentSeason,
                status, rows, koreans);
    }

    /** 동기화 상태: 지금 받도록 설정된 시즌(apifootball.season)의 진행 상황 · 마지막으로 다 받은 시각 · 오류 */
    private Status status(League league, Integer currentSeason) {
        boolean enabled = props.active() && props.leagues().containsKey(league.getExternalId());
        int targetSeason = props.seasonFor(league.getExternalId(), currentSeason == null ? 0 : currentSeason);
        ApiFootballSync sync = syncRepository.findByLeagueIdAndSeason(league.getId(), targetSeason).orElse(null);
        return new Status(enabled, props.active(),
                sync == null ? null : sync.getCompletedAt(),
                sync == null ? null : sync.progressPercent(),
                sync == null ? null : sync.getLastError());
    }

    /** 기록 한 줄을 응답으로 (사이트 선수를 찾았으면 한글 이름 · 사진 · 선수 페이지 링크) */
    private DetailRow toRow(int rank, PlayerDetailStat s, Type type, Double value) {
        Player p = s.getPlayer();
        String nationality = s.getNationality() != null ? s.getNationality() : p == null ? null : p.getNationality();
        Double per90 = type == Type.RATING || s.getMinutes() == null || s.getMinutes() == 0 ? null
                : Math.round(value * 90.0 / s.getMinutes() * 100) / 100.0;
        String photo = p != null && p.photoUrl(PlayerPhoto.SMALL) != null ? p.photoUrl(PlayerPhoto.SMALL) : s.getPhotoUrl();
        return new DetailRow(rank, p == null ? null : p.getId(), s.getName(), p == null ? null : p.getKoreanName(),
                s.getRole(), nationality, LeaderService.isKorean(nationality),
                new TeamResponse(null, s.getTeamName(), s.getTeamLogoUrl(), null),
                s.getAppearances(), s.getMinutes(), value, per90, s.getRating(),
                photo, p == null ? null : p.photoFocus());
    }

    /**
     * enabled: 이 리그의 세부 기록을 받도록 설정됐는지 (키 + 리그 연결). keyConfigured: API-Football 키가 있는지.
     * syncedAt: 마지막으로 끝까지 받은 시각, progress: 받는 중이면 몇 %, error: 플랜 제한 같은 마지막 오류
     */
    public record Status(boolean enabled, boolean keyConfigured, LocalDateTime syncedAt, Integer progress, String error) {
    }

    /** value: 순위 기준 값 (평점은 소수), per90: 90분당 (평점은 null), rating: 평균 평점 (참고용) */
    public record DetailRow(int rank, Long playerId, String name, String koreanName, String role, String nationality,
                            boolean korean, TeamResponse team, Integer appearances, Integer minutes,
                            Double value, Double per90, Double rating, String photoUrl, PhotoFocus photoFocus) {
    }

    /**
     * type: RATING · TACKLES …, label: 화면 이름 (평점 · 태클 …), season: 기록이 있는 가장 최근 시즌 (없으면 null),
     * currentSeason: 순위표의 이번 시즌 (season 이 더 이전이면 무료 플랜이라 지난 시즌 기록이라는 뜻)
     */
    public record DetailLeadersResponse(LeagueResponse league, String type, String label, String role, Integer season,
                                        Integer currentSeason, Status status, List<DetailRow> rows, List<DetailRow> koreans) {
    }
}
