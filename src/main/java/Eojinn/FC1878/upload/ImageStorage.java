package Eojinn.FC1878.upload;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 게시글 이미지 저장 (서버 디스크).
 * - 확장자 · Content-Type 대신 파일 앞부분(매직 바이트)으로 JPG · PNG · GIF · WEBP 만 받음 (SVG 는 스크립트가 들어갈 수 있어 제외)
 * - 저장 이름은 무작위(UUID)라 원래 파일 이름 · 경로 조작(../) 이 끼어들 수 없음
 * - 주소: /uploads/posts/2026/11/{uuid}.jpg → app.upload.dir/posts/2026/11/{uuid}.jpg (WebConfig 가 서빙)
 * 서버를 여러 대로 늘리면 S3 같은 공용 저장소로 바꿔야 함
 */
@Slf4j
@Component
public class ImageStorage {

    public static final String URL_PREFIX = "/uploads/";
    private static final Pattern OUR_URL = Pattern.compile(
            "^/uploads/posts/\\d{4}/\\d{2}/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|gif|webp)$");

    private final Path root;
    private final long maxBytes;

    /** 업로드 폴더 위치와 한 장 최대 크기(기본 5MB) 설정 */
    public ImageStorage(@Value("${app.upload.dir:uploads}") String dir,
                        @Value("${app.upload.max-image-bytes:5242880}") long maxBytes) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    /** 업로드 폴더의 절대 경로 */
    public Path root() {
        return root;
    }

    /** 저장하고 주소를 돌려줌 */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(ErrorCode.INVALID_IMAGE);
        if (file.getSize() > maxBytes) throw new BusinessException(ErrorCode.IMAGE_TOO_LARGE);
        byte[] head = new byte[12];
        int n;
        try (InputStream in = file.getInputStream()) {
            n = in.readNBytes(head, 0, head.length);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE);
        }
        String ext = detect(head, n);
        if (ext == null) throw new BusinessException(ErrorCode.INVALID_IMAGE);

        LocalDate today = LocalDate.now();
        String relative = "posts/%d/%02d/%s.%s".formatted(today.getYear(), today.getMonthValue(), UUID.randomUUID(), ext);
        Path target = root.resolve(relative).normalize();
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("이미지 저장 실패: {}", target, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
        return URL_PREFIX + relative;
    }

    /** 우리가 저장한 이미지 주소이고 파일이 실제로 있는지 (글에 붙이기 전에 확인) */
    public boolean isStored(String url) {
        if (url == null || !OUR_URL.matcher(url).matches()) return false;
        Path p = root.resolve(url.substring(URL_PREFIX.length())).normalize();
        return p.startsWith(root) && Files.isRegularFile(p);
    }

    /** 파일 앞부분으로 형식 판별. 모르는 형식이면 null */
    static String detect(byte[] h, int n) {
        if (n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        if (n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) return "png";
        if (n >= 6 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8' && (h[4] == '7' || h[4] == '9') && h[5] == 'a') return "gif";
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
        return null;
    }
}
