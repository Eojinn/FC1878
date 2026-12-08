package Eojinn.FC1878.upload;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/** /uploads/** → app.upload.dir 의 파일 (이름이 무작위라 바뀌지 않으므로 오래 캐시) */
@Configuration
@RequiredArgsConstructor
public class UploadWebConfig implements WebMvcConfigurer {

    private final ImageStorage storage;

    /** /uploads/... 주소로 업로드 폴더의 이미지 파일을 그대로 내려 줌 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 폴더가 아직 없으면 toUri() 끝에 / 가 안 붙어서 직접 붙임 (없으면 스프링이 경고를 남기고 붙임)
        String location = storage.root().toUri().toString();
        if (!location.endsWith("/")) location += "/";
        registry.addResourceHandler(ImageStorage.URL_PREFIX + "**")
                .addResourceLocations(location)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic());
    }
}
