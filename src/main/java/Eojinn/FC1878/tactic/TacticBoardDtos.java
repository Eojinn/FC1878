package Eojinn.FC1878.tactic;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 전술판 저장 · 공유 요청 · 응답 형식 모음 */
public final class TacticBoardDtos {

    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private TacticBoardDtos() {
    }

    /** data: 전술판 화면의 판 전체 (JSON 문자열, 200KB 까지) */
    public record TacticSaveRequest(@NotBlank @Size(max = 100) String title,
                                    @NotBlank @Size(max = TacticBoardService.MAX_DATA_CHARS) String data) {
    }

    /** 내 목록용 (data 없이). summary: "토트넘 4-3-3 vs 아스널 4-4-2" */
    public record TacticSummary(Long id, String title, String shareCode, String summary, LocalDateTime updatedAt) {
    }

    /** 공유 보기 · 불러오기용 (data 포함). mine: 내가 저장한 판인지 */
    public record TacticDetail(Long id, String title, String shareCode, String data, String authorNickname,
                               boolean mine, LocalDateTime updatedAt) {
    }
}
