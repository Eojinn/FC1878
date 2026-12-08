package Eojinn.FC1878.lineup;

import Eojinn.FC1878.lineup.LineupDtos.PlayerCard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

/** 팀빌더 API (로그인 필요 없음) */
@Tag(name = "팀빌더", description = "베스트 11 만들기용 선수 조회 (로그인 없이)")
@RestController
@RequestMapping("/api/lineup")
@RequiredArgsConstructor
public class LineupController {

    private final LineupService lineupService;
    private final LineupPhotoService photoService;

    @Operation(summary = "선수 카드 여러 명", description = "공유 링크에 담긴 선수 id 들 (최대 30명, 요청한 순서대로)")
    @GetMapping("/players")
    public List<PlayerCard> players(@RequestParam List<Long> ids) {
        return lineupService.cards(ids);
    }

    @Operation(summary = "포지션별 인기 선수", description = "role=GK|DF|MF|FW, 골 + 도움 → 출전 → 사진 있는 선수 순")
    @GetMapping("/popular")
    public List<PlayerCard> popular(@RequestParam String role, @RequestParam(defaultValue = "12") int limit) {
        return lineupService.popular(role, limit);
    }

    @Operation(summary = "팀 선수단 불러오기", description = "포지션 순 → 많이 뛴 순. 화면이 포메이션에 맞게 11명을 고름")
    @GetMapping("/teams/{teamId}")
    public List<PlayerCard> team(@PathVariable Long teamId) {
        return lineupService.team(teamId);
    }

    @Operation(summary = "선수 사진 (이미지로 저장용)", description = "위키미디어 사진을 같은 주소로 전달 (캔버스에 그려서 저장할 수 있게). 사진이 없으면 404")
    @GetMapping("/photo/{playerId}")
    public ResponseEntity<byte[]> photo(@PathVariable Long playerId) {
        return photoService.photo(playerId)
                .map(p -> ResponseEntity.ok().contentType(p.type())
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                        .body(p.bytes()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
