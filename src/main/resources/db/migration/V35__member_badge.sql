-- 뱃지 상점: 승부예측으로 번 포인트로 뱃지를 사서 닉네임 옆에 하나 달기
-- member.point 는 지금처럼 "번 포인트 누적"(랭킹 점수), 쓴 만큼은 spent_point 에 따로 → 써도 랭킹은 그대로
-- 쓸 수 있는 포인트 = point - spent_point
ALTER TABLE member ADD COLUMN spent_point INT NOT NULL DEFAULT 0;
ALTER TABLE member ADD COLUMN badge VARCHAR(20) NULL;   -- 닉네임 옆에 단 뱃지 (Badge enum 이름)

CREATE TABLE member_badge (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT      NOT NULL,
    badge      VARCHAR(20) NOT NULL,
    price      INT         NOT NULL,   -- 산 때의 가격 (나중에 가격이 바뀌어도 쓴 포인트 기록은 그대로)
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_member_badge UNIQUE (member_id, badge),
    CONSTRAINT fk_member_badge_member FOREIGN KEY (member_id) REFERENCES member (id)
);
