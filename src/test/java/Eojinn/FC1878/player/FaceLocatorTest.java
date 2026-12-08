package Eojinn.FC1878.player;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;

import static Eojinn.FC1878.support.TestEntities.player;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * 얼굴 인식: OpenCV 가 이 환경(윈도우 · 리눅스 CI)에서 실제로 불러와지는지, 사진 비율 계산, 얼굴 없는 사진 · 깨진 파일 처리.
 * (실제 인물 사진은 저장소에 넣지 않아서 "얼굴을 찾는" 경우는 서버 로그로 확인)
 */
class FaceLocatorTest {

    @Test
    @DisplayName("OpenCV 를 불러오고, 얼굴 없는 사진은 비율만 (세로 400 / 가로 320 = 1.25)")
    void noFace() throws IOException {
        FaceLocator locator = new FaceLocator(true);

        assertThat(locator.available()).isTrue();
        var result = locator.analyze(png(320, 400));

        assertThat(result).isPresent();
        assertThat(result.get().ratio()).isEqualTo(1.25);
        assertThat(result.get().face()).isNull();
    }

    @Test
    @DisplayName("이미지가 아닌 파일 · 빈 파일은 empty, 꺼 두면(app.player-photo.face-detect=false) 아무것도 안 함")
    void invalid() throws IOException {
        FaceLocator locator = new FaceLocator(true);
        assertThat(locator.analyze("not an image".getBytes())).isEmpty();
        assertThat(locator.analyze(new byte[0])).isEmpty();
        assertThat(locator.analyze(null)).isEmpty();

        FaceLocator off = new FaceLocator(false);
        assertThat(off.available()).isFalse();
        assertThat(off.analyze(png(100, 100))).isEmpty();
    }

    @Test
    @DisplayName("사진이 바뀌면 얼굴 위치를 비워서 다시 분석, 같은 사진이면 그대로")
    void photoChangeResetsFace() {
        Player p = player(1, "Son Heung-min", "Offence", "Korea Republic", null);
        LocalDateTime now = LocalDateTime.of(2026, 12, 3, 15, 0);
        p.markPhoto("A.jpg", now);
        assertThat(p.needsFaceAnalysis()).isTrue();

        p.markFace(1.25, new PhotoFocus(0.5, 0.3, 0.2, 1.25));
        assertThat(p.needsFaceAnalysis()).isFalse();
        assertThat(p.photoFocus()).isEqualTo(new PhotoFocus(0.5, 0.3, 0.2, 1.25));

        p.markPhoto("A.jpg", now.plusDays(90));          // 같은 사진 다시 확인
        assertThat(p.photoFocus()).isNotNull();

        p.markPhoto("B.jpg", now.plusDays(180));         // 사진이 바뀜
        assertThat(p.needsFaceAnalysis()).isTrue();
        assertThat(p.photoFocus()).isNull();
    }

    @Test
    @DisplayName("얼굴을 못 찾은 사진은 분석은 끝났지만 위치는 없음 (화면은 위쪽 가운데 기준)")
    void analyzedWithoutFace() {
        Player p = player(2, "Someone", "Defence", "England", null);
        p.markPhoto("C.jpg", LocalDateTime.now());
        p.markFace(1.5, null);

        assertThat(p.needsFaceAnalysis()).isFalse();
        assertThat(p.photoFocus()).isNull();
    }

    /** 가로 w, 세로 h 크기의 테스트용 PNG 이미지 만들기 */
    private static byte[] png(int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(40, 90, 140));
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
