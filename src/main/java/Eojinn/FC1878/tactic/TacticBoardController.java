package Eojinn.FC1878.tactic;

import Eojinn.FC1878.tactic.TacticBoardDtos.TacticDetail;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticSaveRequest;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 전술판 저장 · 공유 (공유 보기만 로그인 없이) */
@Tag(name = "전술판", description = "전술판 저장 · 불러오기 · 공유 링크 (회원당 30개)")
@RestController
@RequestMapping("/api/tactics")
@RequiredArgsConstructor
public class TacticBoardController {

    private final TacticBoardService service;

    @Operation(summary = "내 전술판 목록 (최근 수정 순)")
    @GetMapping("/me")
    public List<TacticSummary> mine(@AuthenticationPrincipal Long memberId) {
        return service.mine(memberId);
    }

    @Operation(summary = "저장", description = "응답의 shareCode 로 공유 링크 /tactics/{shareCode}")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TacticDetail create(@AuthenticationPrincipal Long memberId, @Valid @RequestBody TacticSaveRequest req) {
        return service.create(memberId, req);
    }

    @Operation(summary = "덮어쓰기 (내 판만)")
    @PutMapping("/{id}")
    public TacticDetail update(@AuthenticationPrincipal Long memberId, @PathVariable Long id,
                               @Valid @RequestBody TacticSaveRequest req) {
        return service.update(memberId, id, req);
    }

    @Operation(summary = "삭제 (내 판만)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        service.delete(memberId, id);
    }

    @Operation(summary = "공유 코드로 보기 (누구나)")
    @GetMapping("/shared/{code}")
    public TacticDetail shared(@PathVariable String code, @AuthenticationPrincipal Long memberId) {
        return service.shared(code, memberId);
    }
}
