-- 전술판 저장 · 공유: 회원이 저장한 판(JSON)과 공유 코드. 게시글에 전술판을 붙일 수 있게 post.tactic_code 추가
CREATE TABLE tactic_board (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT       NOT NULL,
    title      VARCHAR(100) NOT NULL,
    data       MEDIUMTEXT   NOT NULL,   -- 판 전체 (팀 · 선수 위치 · 그림) JSON
    share_code VARCHAR(12)  NOT NULL,   -- 공유 링크 /tactics/{share_code}
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT uk_tactic_board_share UNIQUE (share_code),
    CONSTRAINT fk_tactic_board_member FOREIGN KEY (member_id) REFERENCES member (id),
    INDEX idx_tactic_board_member (member_id, updated_at)
);

ALTER TABLE post ADD COLUMN tactic_code VARCHAR(12) NULL;
