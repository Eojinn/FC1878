package Eojinn.FC1878.upload;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** 이미지 올리기 (로그인 필요). 받은 url 을 글 저장 요청의 imageUrls 에 넣음 */
@Tag(name = "업로드", description = "게시글 이미지 (JPG · PNG · GIF · WEBP, 5MB 까지)")
@RestController
@RequiredArgsConstructor
public class UploadController {

    private final ImageStorage storage;

    @Operation(summary = "이미지 올리기", description = "응답 url 을 게시글 저장 요청의 imageUrls 에 넣으면 글에 붙음 (최대 5장)")
    @PostMapping(value = "/api/uploads/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) {
        return Map.of("url", storage.store(file));
    }
}
