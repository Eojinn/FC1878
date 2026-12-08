package Eojinn.FC1878.upload;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 이미지 저장: 파일 내용으로 형식 판별, 크기 제한, 무작위 이름, 우리 주소인지 확인 */
class ImageStorageTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};
    static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1};
    static final byte[] GIF = {'G', 'I', 'F', '8', '9', 'a', 1, 0, 1, 0, 0, 0};
    static final byte[] WEBP = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    @TempDir Path dir;
    ImageStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ImageStorage(dir.toString(), 1024);
    }

    /** 테스트용 업로드 파일 */
    private static MockMultipartFile file(String name, String type, byte[] bytes) {
        return new MockMultipartFile("file", name, type, bytes);
    }

    /** 이 코드를 실행하면 이 ErrorCode 의 BusinessException 이 나는지 확인 */
    private static void expectError(Runnable r, ErrorCode code) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("PNG 를 저장하면 /uploads/posts/연/월/무작위.png 주소, 파일이 실제로 생김")
    void storePng() throws Exception {
        String url = storage.store(file("my photo.png", "image/png", PNG));

        assertThat(url).matches("^/uploads/posts/\\d{4}/\\d{2}/[0-9a-f-]{36}\\.png$");
        assertThat(url).doesNotContain("my photo");
        Path saved = dir.resolve(url.substring("/uploads/".length()));
        assertThat(Files.readAllBytes(saved)).isEqualTo(PNG);
        assertThat(storage.isStored(url)).isTrue();
    }

    @Test
    @DisplayName("확장자가 아니라 내용으로 판별: 이름이 .png 여도 내용이 JPG 면 .jpg 로 저장")
    void detectByContent() {
        assertThat(storage.store(file("a.png", "image/png", JPG))).endsWith(".jpg");
        assertThat(storage.store(file("a", "application/octet-stream", GIF))).endsWith(".gif");
        assertThat(storage.store(file("a.webp", "image/webp", WEBP))).endsWith(".webp");
    }

    @Test
    @DisplayName("이미지가 아니면 거절 (SVG · 텍스트 · 빈 파일)")
    void rejectNonImage() {
        expectError(() -> storage.store(file("x.svg", "image/svg+xml", "<svg onload=alert(1)>".getBytes())), ErrorCode.INVALID_IMAGE);
        expectError(() -> storage.store(file("x.png", "image/png", "hello world!".getBytes())), ErrorCode.INVALID_IMAGE);
        expectError(() -> storage.store(file("x.png", "image/png", new byte[0])), ErrorCode.INVALID_IMAGE);
    }

    @Test
    @DisplayName("최대 크기보다 크면 거절")
    void tooLarge() {
        byte[] big = new byte[2048];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        expectError(() -> storage.store(file("big.png", "image/png", big)), ErrorCode.IMAGE_TOO_LARGE);
    }

    @Test
    @DisplayName("우리 주소 형식이 아니거나 파일이 없으면 isStored=false (경로 조작 · 외부 주소 차단)")
    void isStored() {
        assertThat(storage.isStored(null)).isFalse();
        assertThat(storage.isStored("https://evil.example.com/a.png")).isFalse();
        assertThat(storage.isStored("/uploads/../../etc/passwd")).isFalse();
        assertThat(storage.isStored("/uploads/posts/2026/11/00000000-0000-0000-0000-000000000000.png")).isFalse();
    }
}
