-- AI 경기 리뷰: 경기 결과 + 팬 평점으로 Gemini 가 쓴 짧은 리뷰 (경기당 하나, 평점이 많이 늘면 다시 씀)
CREATE TABLE match_review (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    fixture_id   BIGINT       NOT NULL,
    title        VARCHAR(200) NOT NULL,
    body         TEXT         NOT NULL,
    model        VARCHAR(60)  NULL,
    rating_count INT          NOT NULL,     -- 리뷰를 쓸 때 팬 평점 참여자 수
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    CONSTRAINT uk_match_review_fixture UNIQUE (fixture_id),
    CONSTRAINT fk_match_review_fixture FOREIGN KEY (fixture_id) REFERENCES fixture (id)
);
