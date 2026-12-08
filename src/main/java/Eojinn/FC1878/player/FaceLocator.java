package Eojinn.FC1878.player;

import lombok.extern.slf4j.Slf4j;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.MatOfRect;
import org.opencv.core.Rect;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

/**
 * 사진에서 얼굴 위치 찾기 (OpenCV Haar 얼굴 인식, 정면 · 반측면 얼굴).
 * 얼굴이 여럿이면 가장 큰 얼굴. OpenCV 를 못 불러오는 환경이면 꺼지고(로그 한 번) 사진은 위쪽 가운데 기준으로 보임
 */
@Slf4j
@Component
public class FaceLocator {

    private static final String CASCADE = "/face/haarcascade_frontalface_default.xml";
    /** 너무 작은 얼굴(관중 · 배경 사람)은 무시: 사진 짧은 변의 6% 미만 */
    private static final double MIN_FACE = 0.06;

    /** @param face 얼굴을 못 찾았으면 null */
    public record Analysis(double ratio, PhotoFocus face) {
    }

    private final boolean enabled;
    private CascadeClassifier classifier;
    private boolean unavailable;

    /** 얼굴 인식 켜기 / 끄기 설정값 */
    public FaceLocator(@Value("${app.player-photo.face-detect:true}") boolean enabled) {
        this.enabled = enabled;
    }

    /** 이미지 파일(JPG · PNG 등) → 사진 비율과 얼굴 위치. 이미지를 못 읽거나 인식을 못 쓰면 empty */
    public synchronized Optional<Analysis> analyze(byte[] image) {
        if (!enabled || image == null || image.length == 0) return Optional.empty();
        CascadeClassifier c = classifier();
        if (c == null) return Optional.empty();
        Mat gray = Imgcodecs.imdecode(new MatOfByte(image), Imgcodecs.IMREAD_GRAYSCALE);
        MatOfRect found = new MatOfRect();
        try {
            if (gray.empty()) return Optional.empty();
            int w = gray.cols();
            int h = gray.rows();
            Imgproc.equalizeHist(gray, gray);
            int min = Math.max(24, (int) (Math.min(w, h) * MIN_FACE));
            c.detectMultiScale(gray, found, 1.1, 5, 0, new Size(min, min), new Size());
            Rect best = Arrays.stream(found.toArray())
                    .max(Comparator.comparingInt(r -> r.width * r.height)).orElse(null);
            double ratio = round((double) h / w);
            PhotoFocus face = best == null ? null : new PhotoFocus(
                    round((best.x + best.width / 2.0) / w),
                    round((best.y + best.height / 2.0) / h),
                    round((double) best.width / w),
                    ratio);
            return Optional.of(new Analysis(ratio, face));
        } finally {
            gray.release();
            found.release();
        }
    }

    /** 얼굴 인식을 쓸 수 있는지 (설정이 켜져 있고 OpenCV 를 불러왔는지) */
    public boolean available() {
        return enabled && classifier() != null;
    }

    /** OpenCV 얼굴 인식기를 처음 한 번만 준비 (실패하면 다시 시도하지 않음) */
    private CascadeClassifier classifier() {
        if (classifier != null || unavailable) return classifier;
        try {
            nu.pattern.OpenCV.loadLocally();   // 운영체제에 맞는 OpenCV 네이티브 라이브러리를 꺼내서 불러옴
            Path file = Files.createTempFile("fc1878-face-", ".xml");
            file.toFile().deleteOnExit();
            try (InputStream in = FaceLocator.class.getResourceAsStream(CASCADE)) {
                if (in == null) throw new IllegalStateException(CASCADE + " 없음");
                Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
            }
            CascadeClassifier c = new CascadeClassifier(file.toString());
            if (c.empty()) throw new IllegalStateException("얼굴 인식 모델을 읽지 못함");
            classifier = c;
        } catch (Throwable e) {   // 네이티브 라이브러리 로드 실패(UnsatisfiedLinkError 등)까지
            unavailable = true;
            log.warn("얼굴 인식(OpenCV)을 쓸 수 없어서 선수 사진은 위쪽 가운데 기준으로 보여요: {}", e.toString());
        }
        return classifier;
    }

    /** 소수점 넷째 자리까지 반올림 */
    private static double round(double v) {
        return Math.round(v * 10000) / 10000.0;
    }
}
