package Eojinn.FC1878.player;

/**
 * 사진 속 얼굴 위치 (모두 사진 크기에 대한 비율, 화면이 이 값으로 얼굴 중심 확대)
 * @param x     얼굴 가운데 가로 위치 (0 = 왼쪽 끝, 1 = 오른쪽 끝)
 * @param y     얼굴 가운데 세로 위치 (0 = 위, 1 = 아래)
 * @param w     얼굴 너비 / 사진 너비
 * @param ratio 사진 높이 / 사진 너비
 */
public record PhotoFocus(double x, double y, double w, double ratio) {
}
