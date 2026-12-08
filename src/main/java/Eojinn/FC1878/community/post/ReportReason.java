package Eojinn.FC1878.community.post;

/** 게시글 신고 사유 (ETC 는 내용을 꼭 적어야 함) */
public enum ReportReason {
    SPAM("광고 · 도배"),
    ABUSE("욕설 · 비하"),
    ADULT("음란물"),
    ILLEGAL("불법 정보"),
    PRIVACY("개인정보 노출"),
    ETC("기타");

    private final String label;

    ReportReason(String label) {
        this.label = label;
    }

    /** 화면에 보여 줄 한국어 이름 */
    public String label() {
        return label;
    }
}
