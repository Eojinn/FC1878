package Eojinn.FC1878.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** 서비스에서 쓰는 오류 종류 목록. 각 오류마다 HTTP 상태 코드와 사용자에게 보여 줄 한국어 메시지를 정해 둠 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "없는 주소예요. 서버를 최신 코드로 다시 실행했는지 확인해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에서 오류가 났어요. 서버 로그를 확인해 주세요."),
    NEWS_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "뉴스를 불러오지 못했어요. 잠시 후 다시 시도해 주세요."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),
    RESERVED_NICKNAME(HttpStatus.BAD_REQUEST, "사용할 수 없는 닉네임입니다."),
    DUPLICATE_DATA(HttpStatus.CONFLICT, "이미 등록된 정보와 겹칩니다. 잠시 후 다시 시도해 주세요."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    LOGIN_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "로그인 시도가 너무 많아요. 잠시 후 다시 시도해 주세요."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "로그인이 만료되었습니다. 다시 로그인해 주세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),
    ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 쓸 수 있어요."),
    CANNOT_CHANGE_OWN_ROLE(HttpStatus.BAD_REQUEST, "내 권한은 직접 바꿀 수 없어요."),
    INVALID_ROLE(HttpStatus.BAD_REQUEST, "일반 회원 · 관리자로만 바꿀 수 있어요."),
    WITHDRAWN_MEMBER(HttpStatus.BAD_REQUEST, "탈퇴한 회원이에요."),
    ACCOUNT_SUSPENDED(HttpStatus.FORBIDDEN, "이용이 정지된 계정이에요."),
    CANNOT_SUSPEND(HttpStatus.BAD_REQUEST, "나 자신과 관리자는 정지할 수 없어요. 관리자는 먼저 일반 회원으로 바꿔 주세요."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),
    WRONG_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    SOCIAL_ONLY_ACCOUNT(HttpStatus.BAD_REQUEST, "소셜 로그인으로 가입한 계정은 비밀번호가 없어요."),
    WEAK_PASSWORD(HttpStatus.BAD_REQUEST, "비밀번호 규칙을 확인해 주세요."),
    INVALID_EMAIL_TOKEN(HttpStatus.BAD_REQUEST, "링크가 만료됐거나 이미 사용됐어요. 메일을 다시 받아 주세요."),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "이메일 인증을 마쳐야 쓸 수 있어요. 받은 메일함을 확인해 주세요."),
    MAIL_TOO_SOON(HttpStatus.TOO_MANY_REQUESTS, "메일을 방금 보냈어요. 잠시 후 다시 시도해 주세요."),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "새 비밀번호가 지금 비밀번호와 같습니다."),
    TEAM_NOT_FOUND(HttpStatus.NOT_FOUND, "팀을 찾을 수 없습니다."),
    LEAGUE_NOT_FOUND(HttpStatus.NOT_FOUND, "리그를 찾을 수 없습니다."),
    FIXTURE_NOT_FOUND(HttpStatus.NOT_FOUND, "경기를 찾을 수 없습니다."),
    PREDICTION_CLOSED(HttpStatus.BAD_REQUEST, "킥오프 이후에는 예측할 수 없습니다."),
    RATING_CLOSED(HttpStatus.BAD_REQUEST, "지금은 평점을 매길 수 없어요."),
    RATING_PLAYER_NOT_IN_MATCH(HttpStatus.BAD_REQUEST, "이 경기의 두 팀 선수에게만 평점을 매길 수 있어요."),
    SCORE_PICK_MISMATCH(HttpStatus.BAD_REQUEST, "스코어와 승무패 예측이 맞지 않아요. (예: 2:1 이면 홈 승)"),
    CANNOT_LIKE_OWN_POST(HttpStatus.BAD_REQUEST, "내 글에는 좋아요를 누를 수 없어요."),
    CANNOT_REPORT_OWN_POST(HttpStatus.BAD_REQUEST, "내 글은 신고할 수 없어요."),
    REPORT_DETAIL_REQUIRED(HttpStatus.BAD_REQUEST, "기타 사유는 내용을 적어 주세요."),
    ALREADY_REPORTED(HttpStatus.CONFLICT, "이미 신고한 글이에요."),
    POST_BLINDED(HttpStatus.FORBIDDEN, "신고가 많이 들어와 가려진 글이에요."),
    INVALID_IMAGE(HttpStatus.BAD_REQUEST, "JPG · PNG · GIF · WEBP 이미지만 올릴 수 있어요."),
    IMAGE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "이미지는 한 장에 5MB 까지 올릴 수 있어요."),
    TOO_MANY_IMAGES(HttpStatus.BAD_REQUEST, "이미지는 5장까지 올릴 수 있어요."),
    TOO_MANY_TAGS(HttpStatus.BAD_REQUEST, "태그는 5개까지 달 수 있어요."),
    TAG_NOT_FOUND(HttpStatus.BAD_REQUEST, "태그한 팀이나 선수를 찾을 수 없어요."),
    TACTIC_NOT_FOUND(HttpStatus.NOT_FOUND, "전술판을 찾을 수 없어요. 삭제됐을 수 있어요."),
    TOO_MANY_TACTICS(HttpStatus.BAD_REQUEST, "전술판은 30개까지 저장할 수 있어요. 안 쓰는 판을 지워 주세요."),
    INVALID_TACTIC(HttpStatus.BAD_REQUEST, "전술판 데이터가 올바르지 않아요."),
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),
    BADGE_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 뱃지예요."),
    BADGE_ALREADY_OWNED(HttpStatus.CONFLICT, "이미 가지고 있는 뱃지예요."),
    BADGE_NOT_OWNED(HttpStatus.BAD_REQUEST, "가지고 있는 뱃지만 달 수 있어요."),
    NOT_ENOUGH_POINT(HttpStatus.BAD_REQUEST, "포인트가 모자라요. 승부예측으로 포인트를 모아 보세요.");

    private final HttpStatus status;
    private final String message;
}
