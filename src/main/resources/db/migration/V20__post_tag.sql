-- 게시글 팀 · 선수 태그 (글 하나에 최대 5개). 이름은 태그한 때 기준으로 함께 저장 (팀 · 선수 데이터가 바뀌어도 글에 남음)
CREATE TABLE post_tag (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id    BIGINT       NOT NULL,
    type       VARCHAR(10)  NOT NULL,   -- TEAM / PLAYER
    ref_id     BIGINT       NOT NULL,   -- team.id 또는 player.id
    name       VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL,
    CONSTRAINT uk_post_tag UNIQUE (post_id, type, ref_id),
    CONSTRAINT fk_post_tag_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    INDEX idx_post_tag_ref (type, ref_id)
);
