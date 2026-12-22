-- API-Football 무료 플랜은 page 를 3까지만 받아서(리그 전체 선수 60명까지), 리그 대신 팀별로 선수 기록을 받도록 바꿈
-- team_ids: 이번에 돌아가며 받을 팀 ID 목록(쉼표로 구분), team_index: 지금 받는 팀 순서, next_page: 그 팀의 다음 페이지
ALTER TABLE api_football_sync
    ADD COLUMN team_ids   VARCHAR(2000),
    ADD COLUMN team_index INT NOT NULL DEFAULT 0;

-- 리그 전체로 받던 진행 상황과 "page 는 3까지" 오류는 지우고 처음부터 팀별로 받기
UPDATE api_football_sync SET next_page = 1, total_pages = NULL, last_error = NULL;
