-- 게시글 신고: 회원 한 명이 글 하나에 한 번. 신고가 app.community.blind-report-count(기본 5) 건 쌓이면 글을 가림(blinded)
ALTER TABLE post
    ADD COLUMN report_count INT    NOT NULL DEFAULT 0,
    ADD COLUMN blinded      BIT(1) NOT NULL DEFAULT 0;

CREATE TABLE post_report (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id    BIGINT       NOT NULL,
    member_id  BIGINT       NOT NULL,
    reason     VARCHAR(20)  NOT NULL,
    detail     VARCHAR(300) NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT uk_post_report UNIQUE (post_id, member_id),
    CONSTRAINT fk_post_report_post FOREIGN KEY (post_id) REFERENCES post (id),
    CONSTRAINT fk_post_report_member FOREIGN KEY (member_id) REFERENCES member (id)
);
