package Eojinn.FC1878.member.email;

/** 메일 링크 토큰의 쓰임새 */
public enum EmailTokenPurpose {
    /** 가입한 이메일이 내 것인지 확인 */
    VERIFY_EMAIL,
    /** 비밀번호를 잊었을 때 새로 정하기 */
    RESET_PASSWORD
}
