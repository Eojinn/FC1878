-- API-Football 스쿼드(GET /players/squads?team=): 팀의 지금 선수단과 등번호. 시즌을 고르지 않는 요청이라 무료 플랜도 지금 정보를 줌
-- api_team_id: API-Football 팀 ID, synced_at: 마지막으로 받은 시각(한 달마다 다시), matched: 사이트 선수와 맞춘 수
CREATE TABLE api_football_squad
(
    api_team_id INT          NOT NULL PRIMARY KEY,
    team_name   VARCHAR(100),
    players     INT,
    matched     INT,
    synced_at   DATETIME(6),
    last_error  VARCHAR(300),
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL
);

-- 등번호를 어디서 찾았는지: FD(football-data) > AF(API-Football 스쿼드) > WD(Wikidata). 앞쪽이 있으면 뒤쪽이 덮어쓰지 않음
ALTER TABLE player ADD COLUMN shirt_number_source VARCHAR(2);
UPDATE player SET shirt_number_source = 'WD' WHERE shirt_number IS NOT NULL;
