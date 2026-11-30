-- 게시글 이미지 (글 하나에 최대 5장). 파일은 서버 디스크(app.upload.dir)에 두고 주소만 저장
CREATE TABLE post_image (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id    BIGINT       NOT NULL,
    url        VARCHAR(300) NOT NULL,
    sort_order INT          NOT NULL,
    CONSTRAINT fk_post_image_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    INDEX idx_post_image_post (post_id, sort_order)
);
