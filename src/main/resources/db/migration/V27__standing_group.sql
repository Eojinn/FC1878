-- 월드컵 · 유로처럼 조가 나뉜 대회의 순위표: 조 이름 ("A", "B" …). 일반 리그는 NULL
ALTER TABLE standing
    ADD COLUMN group_name VARCHAR(20);
