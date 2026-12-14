-- 이메일 인증 · 비밀번호 재설정

-- 회원: 이메일 인증을 마친 시각 (NULL = 아직 안 함)
ALTER TABLE member
    ADD COLUMN email_verified_at DATETIME(6);

-- 이 기능이 생기기 전에 가입한 회원 · 소셜 가입 회원 · 탈퇴 회원은 인증된 것으로 (기존 회원이 갑자기 글을 못 쓰게 되지 않도록)
UPDATE member
SET email_verified_at = created_at;

-- 메일로 보내는 일회용 링크 토큰. 토큰 원문은 메일에만 있고 DB 에는 SHA-256 해시만 저장
CREATE TABLE email_token (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT      NOT NULL,
    purpose    VARCHAR(20) NOT NULL,  -- VERIFY_EMAIL(이메일 인증) · RESET_PASSWORD(비밀번호 재설정)
    token_hash VARCHAR(64) NOT NULL,  -- 토큰의 SHA-256 (16진수 64자)
    expires_at DATETIME(6) NOT NULL,
    used_at    DATETIME(6),           -- 쓰거나 새 링크로 대체되면 채움 (다시 못 씀)
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_email_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_email_token_member FOREIGN KEY (member_id) REFERENCES member (id)
);
CREATE INDEX idx_email_token_member ON email_token (member_id, purpose, created_at);
