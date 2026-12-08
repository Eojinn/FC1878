package Eojinn.FC1878.lineup;

import Eojinn.FC1878.lineup.LineupDtos.PlayerCard;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import Eojinn.FC1878.player.PlayerStatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 팀빌더(베스트 11 만들기)용 선수 조회. 라인업 자체는 저장하지 않음
 * (브라우저에 저장, 공유는 링크에 선수 id 를 넣어서)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LineupService {

    static final int MAX_IDS = 30;
    static final int MAX_POPULAR = 30;
    static final List<String> ROLES = List.of("GK", "DF", "MF", "FW");

    private final PlayerRepository playerRepository;
    private final PlayerStatRepository statRepository;

    /** 공유 링크의 선수 id → 카드 (요청한 순서대로, 없는 id 는 빠짐) */
    public List<PlayerCard> cards(List<Long> ids) {
        List<Long> wanted = ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().limit(MAX_IDS).toList();
        if (wanted.isEmpty()) return List.of();
        Map<Long, Player> found = playerRepository.findAllById(wanted).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        return wanted.stream().map(found::get).filter(Objects::nonNull).map(PlayerCard::from).toList();
    }

    /** 그 포지션의 인기 선수 (골 + 도움 → 출전 → 사진 있는 선수) */
    public List<PlayerCard> popular(String role, int limit) {
        String r = role == null ? "" : role.toUpperCase(Locale.ROOT);
        if (!ROLES.contains(r)) return List.of();
        int size = Math.min(Math.max(limit, 1), MAX_POPULAR);
        return playerRepository.findPopular(r, PageRequest.of(0, size)).stream().map(PlayerCard::from).toList();
    }

    /** 팀 선수단 (포지션 순 → 많이 뛴 순 → 등번호 순). 화면이 포메이션에 맞게 11명을 고름 */
    public List<PlayerCard> team(Long teamId) {
        List<Player> players = playerRepository.findByTeamId(teamId);
        if (players.isEmpty()) return List.of();
        Map<Long, Long> played = statRepository.sumPlayed(players.stream().map(Player::getId).toList()).stream()
                .collect(Collectors.toMap(PlayerStatRepository.PlayedCount::getPlayerId,
                        c -> c.getPlayed() == null ? 0L : c.getPlayed()));
        return players.stream()
                .sorted(Comparator.comparingInt((Player p) -> roleOrder(p.getRole()))
                        .thenComparing((Player p) -> played.getOrDefault(p.getId(), 0L), Comparator.reverseOrder())
                        .thenComparing(p -> p.getShirtNumber() == null ? 999 : p.getShirtNumber())
                        .thenComparing(Player::getId))
                .map(PlayerCard::from)
                .toList();
    }

    /** 포지션 정렬 순서 (GK → DF → MF → FW, 모르는 값은 맨 뒤) */
    static int roleOrder(String role) {
        int i = ROLES.indexOf(role);
        return i < 0 ? ROLES.size() : i;
    }
}
