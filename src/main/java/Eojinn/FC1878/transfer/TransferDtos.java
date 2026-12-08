package Eojinn.FC1878.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** 이적시장 응답 형식 모음 */
public final class TransferDtos {

    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private TransferDtos() {
    }

    /**
     * windows: 고를 수 있는 이적시장 (최신순), window: 지금 보고 있는 이적시장 ("all" 이면 전체)
     * leagues: 리그 필터에 보여줄 리그 (이적이 많은 순)
     */
    public record TransfersResponse(String window, List<WindowOption> windows, List<String> leagues,
                                    Summary summary, List<TransferResponse> items) {
    }

    /** 이적시장 선택지 (키 예: 2026-summer, 이름, 이적 건수) */
    public record WindowOption(String key, String label, long count) {
    }

    /** 걸러진 목록 기준 합계 (총 이적료는 공개된 기본 이적료만 더함) */
    public record Summary(long count, long koreanCount, BigDecimal totalFeeMillionEur) {
    }

    /** 이적 한 건 응답 */
    public record TransferResponse(Long id, String playerName, String playerNameEn, String nationality,
                                   boolean korean, String position, String fromClub, String fromLeague,
                                   String toClub, String toLeague, String type, BigDecimal feeMillionEur,
                                   String feeNote, LocalDate transferDate, LocalDate contractUntil) {
        /** 이적 엔티티를 응답으로 */
        public static TransferResponse from(Transfer t) {
            return new TransferResponse(t.getId(), t.getPlayerName(), t.getPlayerNameEn(), t.getNationality(),
                    t.isKorean(), t.getPosition().name(), t.getFromClub(), t.getFromLeague(),
                    t.getToClub(), t.getToLeague(), t.getType().name(), t.getFeeMillionEur(),
                    t.getFeeNote(), t.getTransferDate(), t.getContractUntil());
        }
    }
}
