-- 승부예측 확장: 정확한 스코어 예측 · 보너스 포인트 · 정산 시각 · 연속 적중
ALTER TABLE prediction
    ADD COLUMN home_score_pick INT NULL,
    ADD COLUMN away_score_pick INT NULL,
    ADD COLUMN earned_point    INT         NOT NULL DEFAULT 0,
    ADD COLUMN exact_hit       BIT(1)      NOT NULL DEFAULT 0,
    ADD COLUMN upset_hit       BIT(1)      NOT NULL DEFAULT 0,
    ADD COLUMN streak_bonus    INT         NOT NULL DEFAULT 0,
    ADD COLUMN settled_at      DATETIME(6) NULL;

-- 이전에 정산된 예측: 적중은 기존 규칙대로 10점, 정산 시각은 마지막 수정 시각으로
UPDATE prediction SET earned_point = 10, settled_at = updated_at WHERE result = 'WIN';
UPDATE prediction SET settled_at = updated_at WHERE result = 'LOSE';

CREATE INDEX idx_prediction_member_result ON prediction (member_id, result);
CREATE INDEX idx_prediction_settled_at ON prediction (settled_at);

ALTER TABLE member
    ADD COLUMN current_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN best_streak    INT NOT NULL DEFAULT 0;
