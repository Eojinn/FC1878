-- 선수 사진: Wikidata(P18)의 위키미디어 공용 파일 이름. 화면은 이 이름으로 작은 크기 이미지 주소를 만들어 씀
ALTER TABLE player
    ADD COLUMN photo            VARCHAR(255) NULL,
    ADD COLUMN photo_checked_at DATETIME(6)  NULL;   -- 사진을 찾아본 시각 (못 찾아도 기록)

CREATE INDEX idx_player_photo_checked ON player (photo_checked_at);
