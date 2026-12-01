-- 관리자 신고 처리: 관리자가 마지막으로 확인했을 때의 신고 수
-- 처리 대기 = report_count > report_reviewed_count
-- 관리자가 "그대로 두기(가림 해제)" 한 글은 그 뒤로 새 신고가 기준(기본 5건)만큼 다시 쌓여야 가려짐
ALTER TABLE post ADD COLUMN report_reviewed_count INT NOT NULL DEFAULT 0;

-- 신고 처리 화면: 처리 대기 · 가려진 글을 빨리 찾게
CREATE INDEX idx_post_report_pending ON post (deleted, report_count, report_reviewed_count);
