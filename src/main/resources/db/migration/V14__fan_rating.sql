-- 팬 평점: 회원 한 명이 경기 하나에 남기는 평점 묶음 (재미도 · MOM) + 선수별 점수
CREATE TABLE match_rating (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id       BIGINT       NOT NULL,
    fixture_id      BIGINT       NOT NULL,
    fun             INT          NULL,          -- 경기 재미도 1~5
    mom_player_id   BIGINT       NULL,
    mom_player_name VARCHAR(100) NULL,          -- 선수 데이터가 지워져도 이름은 남김
    mom_side        VARCHAR(4)   NULL,          -- HOME / AWAY
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    CONSTRAINT uk_match_rating UNIQUE (member_id, fixture_id),
    CONSTRAINT fk_match_rating_member FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT fk_match_rating_fixture FOREIGN KEY (fixture_id) REFERENCES fixture (id),
    CONSTRAINT fk_match_rating_mom FOREIGN KEY (mom_player_id) REFERENCES player (id) ON DELETE SET NULL,
    INDEX idx_match_rating_fixture (fixture_id)
);

CREATE TABLE player_rating (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    match_rating_id BIGINT       NOT NULL,
    fixture_id      BIGINT       NOT NULL,
    player_id       BIGINT       NULL,
    player_name     VARCHAR(100) NOT NULL,
    player_role     VARCHAR(2)   NULL,          -- GK / DF / MF / FW
    side            VARCHAR(4)   NOT NULL,      -- HOME / AWAY (평점 매길 때 소속)
    score           INT          NOT NULL,      -- 1~10
    CONSTRAINT fk_player_rating_match FOREIGN KEY (match_rating_id) REFERENCES match_rating (id) ON DELETE CASCADE,
    CONSTRAINT fk_player_rating_fixture FOREIGN KEY (fixture_id) REFERENCES fixture (id),
    CONSTRAINT fk_player_rating_player FOREIGN KEY (player_id) REFERENCES player (id) ON DELETE SET NULL,
    INDEX idx_player_rating_fixture (fixture_id)
);
