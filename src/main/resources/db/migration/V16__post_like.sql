-- 게시글 좋아요: 회원 한 명이 글 하나에 한 번만. 목록 정렬 · 표시용으로 글에 좋아요 수를 함께 저장
ALTER TABLE post ADD COLUMN like_count INT NOT NULL DEFAULT 0;

CREATE TABLE post_like (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id    BIGINT      NOT NULL,
    member_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_post_like UNIQUE (post_id, member_id),
    CONSTRAINT fk_post_like_post FOREIGN KEY (post_id) REFERENCES post (id),
    CONSTRAINT fk_post_like_member FOREIGN KEY (member_id) REFERENCES member (id),
    INDEX idx_post_like_member (member_id)
);
