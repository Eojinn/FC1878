package Eojinn.FC1878.global.error;

import lombok.Getter;

/** "없는 글", "권한 없음"처럼 예상 가능한 오류를 알릴 때 던지는 예외. 어떤 오류인지는 ErrorCode 로 구분 */
@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;

    /** ErrorCode 에 정해 둔 기본 메시지로 예외 만들기 */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /** 기본 문구 대신 상황에 맞는 문구를 보여줄 때 (예: "3분 후에 다시 시도해 주세요") */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
