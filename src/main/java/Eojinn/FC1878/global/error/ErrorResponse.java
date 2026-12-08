package Eojinn.FC1878.global.error;

import java.util.Map;

/** 오류가 났을 때 프론트로 보내는 응답 형식 (오류 코드 · 메시지 · 입력칸별 오류) */
public record ErrorResponse(String code, String message, Map<String, String> fieldErrors) {
    /** ErrorCode 하나로 기본 응답 만들기 */
    public static ErrorResponse of(ErrorCode code) {
        return new ErrorResponse(code.name(), code.getMessage(), Map.of());
    }
}
