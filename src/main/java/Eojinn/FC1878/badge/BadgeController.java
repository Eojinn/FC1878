package Eojinn.FC1878.badge;

import Eojinn.FC1878.badge.BadgeService.ShopResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "뱃지", description = "포인트로 뱃지 사기 · 닉네임 옆에 달기")
@RestController
@RequiredArgsConstructor
public class BadgeController {

    private final BadgeService badgeService;

    /** 닉네임 옆 뱃지 바꾸기 요청 (code 가 null · 빈 값이면 떼기) */
    public record EquipRequest(String code) {
    }

    @Operation(summary = "뱃지 상점 (쓸 수 있는 포인트 · 뱃지 목록 · 가진 것 · 단 것)")
    @GetMapping("/api/members/me/badges")
    public ShopResponse shop(@AuthenticationPrincipal Long memberId) {
        return badgeService.shop(memberId);
    }

    @Operation(summary = "뱃지 사기 (처음 산 뱃지는 바로 닮)")
    @PostMapping("/api/members/me/badges/{code}")
    public ShopResponse buy(@AuthenticationPrincipal Long memberId, @PathVariable String code) {
        return badgeService.buy(memberId, code);
    }

    @Operation(summary = "닉네임 옆 뱃지 바꾸기 · 떼기")
    @PutMapping("/api/members/me/badge")
    public ShopResponse equip(@AuthenticationPrincipal Long memberId, @RequestBody EquipRequest req) {
        return badgeService.equip(memberId, req == null ? null : req.code());
    }
}
