-- 선수 세부 기록 (API-Football 무료 플랜에서 받음): 태클 · 가로채기 · 선방 · 평점 같은 수비 · 골키퍼 기록
-- football-data.org 선수(player)와는 이름으로 맞춰 보고, 찾으면 player_id 를 채움 (한글 이름 · 사진 · 선수 페이지 링크용)
CREATE TABLE player_detail_stat (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    league_id         BIGINT       NOT NULL,
    season            INT          NOT NULL,
    api_player_id     INT          NOT NULL,              -- API-Football 선수 ID
    player_id         BIGINT,                             -- 사이트 선수 (이름으로 찾았을 때만)
    name              VARCHAR(100) NOT NULL,
    nationality       VARCHAR(60),
    photo_url         VARCHAR(300),
    position          VARCHAR(20),                        -- Goalkeeper · Defender · Midfielder · Attacker
    role              VARCHAR(2)   NOT NULL,              -- GK · DF · MF · FW
    team_name         VARCHAR(100),
    team_logo_url     VARCHAR(300),
    appearances       INT,
    lineups           INT,
    minutes           INT,
    rating            DOUBLE,                             -- 평균 평점 (출전 시간 가중 아님, API-Football 값 그대로)
    shots_total       INT,
    shots_on          INT,
    goals             INT,
    assists           INT,
    key_passes        INT,
    passes            INT,
    tackles           INT,
    blocks            INT,
    interceptions     INT,
    duels             INT,
    duels_won         INT,
    dribbles          INT,
    dribbles_success  INT,
    fouls_drawn       INT,
    fouls_committed   INT,
    yellow_cards      INT,
    red_cards         INT,                                -- 경고 누적 퇴장 포함
    saves             INT,
    conceded          INT,
    penalties_saved   INT,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    CONSTRAINT uk_player_detail_stat UNIQUE (league_id, season, api_player_id),
    CONSTRAINT fk_player_detail_stat_league FOREIGN KEY (league_id) REFERENCES league (id),
    CONSTRAINT fk_player_detail_stat_player FOREIGN KEY (player_id) REFERENCES player (id) ON DELETE SET NULL
);

CREATE INDEX idx_player_detail_stat_league ON player_detail_stat (league_id, season);

-- API-Football 동기화 진행 상황 (하루 요청 수가 적어서 리그 하나를 여러 번에 나눠 받음)
CREATE TABLE api_football_sync (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    league_id     BIGINT      NOT NULL,
    season        INT         NOT NULL,
    next_page     INT         NOT NULL DEFAULT 1,         -- 다음에 받을 페이지 (1페이지 = 20명)
    total_pages   INT,                                    -- 마지막으로 알려 준 전체 페이지 수
    completed_at  DATETIME(6),                            -- 마지막으로 끝까지 받은 시각
    last_error    VARCHAR(300),                           -- 마지막 오류 (플랜 제한 등)
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    CONSTRAINT uk_api_football_sync UNIQUE (league_id, season),
    CONSTRAINT fk_api_football_sync_league FOREIGN KEY (league_id) REFERENCES league (id)
);
