-- 관리자의 회원 이용 정지
ALTER TABLE member
    ADD COLUMN suspended_until DATETIME(6),    -- 정지가 끝나는 시각 (NULL = 정지 아님, 9999-12-31 = 영구)
    ADD COLUMN suspend_reason  VARCHAR(200);   -- 정지 사유 (본인이 로그인할 때 보여 줌)
