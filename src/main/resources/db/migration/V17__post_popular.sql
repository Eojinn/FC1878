-- 인기글: 글마다 댓글 수를 저장 (인기 점수 = 좋아요 x3 + 댓글 x2 + 조회수 x0.1), 기간 필터용 인덱스
ALTER TABLE post ADD COLUMN comment_count INT NOT NULL DEFAULT 0;

UPDATE post p SET comment_count = (SELECT COUNT(*) FROM comment c WHERE c.post_id = p.id);

CREATE INDEX idx_post_deleted_created ON post (deleted, created_at);
