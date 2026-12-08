package Eojinn.FC1878.lineup;

import Eojinn.FC1878.player.PlayerPhoto;
import Eojinn.FC1878.player.PlayerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 팀빌더 "이미지로 저장"용 선수 사진 전달.
 * 브라우저가 다른 사이트(위키미디어) 사진을 캔버스에 그리면 저장이 막혀서, 우리 서버가 받아 같은 주소로 돌려줌.
 * 최근 200장은 메모리에 두고 씀 (장당 수십 KB)
 */
@Slf4j
@Service
public class LineupPhotoService {

    private static final int CACHE_SIZE = 200;
    private static final int MAX_BYTES = 2_000_000;
    private static final String USER_AGENT = "FC1878/1.0 (https://github.com/Eojinn/FC1878; football community side project)";

    /** 받아 둔 사진 (바이트, 이미지 형식) */
    public record Photo(byte[] bytes, MediaType type) {
    }

    private final PlayerRepository playerRepository;
    private final RestClient http;
    private final Map<String, Photo> cache = new LinkedHashMap<>(64, 0.75f, true) {
        /** 캐시가 가득 차면 가장 오래 안 쓴 사진부터 버림 */
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Photo> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    /** 위키미디어에서 사진을 받아 올 연결 준비 (시간 제한) */
    public LineupPhotoService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).defaultHeader("User-Agent", USER_AGENT).build();
    }

    /** 선수 사진 (목록 크기). 사진이 없거나 못 받으면 empty */
    public Optional<Photo> photo(Long playerId) {
        String file = playerRepository.findById(playerId).map(p -> p.getPhoto()).orElse(null);
        if (file == null) return Optional.empty();
        synchronized (cache) {
            Photo hit = cache.get(file);
            if (hit != null) return Optional.of(hit);
        }
        try {
            ResponseEntity<byte[]> res = http.get().uri(PlayerPhoto.url(file, PlayerPhoto.SMALL)).retrieve().toEntity(byte[].class);
            byte[] body = res.getBody();
            MediaType type = res.getHeaders().getContentType();
            if (body == null || body.length == 0 || body.length > MAX_BYTES || type == null || !"image".equals(type.getType())) {
                return Optional.empty();
            }
            Photo photo = new Photo(body, type);
            synchronized (cache) {
                cache.put(file, photo);
            }
            return Optional.of(photo);
        } catch (RestClientException e) {
            log.debug("팀빌더 사진 받기 실패 ({}): {}", file, e.getMessage());
            return Optional.empty();
        }
    }
}
