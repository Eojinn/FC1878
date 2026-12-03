-- 선수 사진의 얼굴 위치 (OpenCV 얼굴 인식). 화면이 얼굴을 중심으로 확대해서 동그라미에 얼굴만 보이게
-- 값은 모두 사진 크기에 대한 비율: x · y = 얼굴 가운데, w = 얼굴 너비 / 사진 너비, ratio = 사진 높이 / 너비
-- photo_ratio 가 있으면 분석을 마친 것 (얼굴을 못 찾았으면 face 칸은 비어 있음)
ALTER TABLE player
    ADD COLUMN photo_face_x DOUBLE NULL,
    ADD COLUMN photo_face_y DOUBLE NULL,
    ADD COLUMN photo_face_w DOUBLE NULL,
    ADD COLUMN photo_ratio  DOUBLE NULL;
