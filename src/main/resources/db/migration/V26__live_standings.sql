-- 실시간 순위표: 끝났지만 순위표에 아직 안 들어간 경기를 가려내기 위한 시각
ALTER TABLE fixture
    ADD COLUMN finished_at DATETIME(6);          -- 처음 FINISHED 가 된 시각 (이전 경기는 비워 둠 = 이미 반영된 것으로 봄)

ALTER TABLE standing
    ADD COLUMN played_changed_at DATETIME(6);    -- 경기 수(played)가 마지막으로 바뀐 시각

UPDATE standing SET played_changed_at = updated_at;
