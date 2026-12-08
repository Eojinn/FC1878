package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.TagRequest;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.TeamRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 글 저장 요청의 태그(종류 + id)를 실제 팀 · 선수로 확인하고 보여 줄 이름을 붙임 */
@Component
@RequiredArgsConstructor
public class PostTagResolver {

    static final int MAX_TAGS = 5;

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    /** 같은 태그는 한 번만, 최대 5개. 없는 팀 · 선수면 거절 */
    public List<Post.TagValue> resolve(List<TagRequest> tags) {
        if (tags == null || tags.isEmpty()) return List.of();
        Set<String> seen = new LinkedHashSet<>();
        List<Post.TagValue> out = new ArrayList<>();
        for (TagRequest t : tags) {
            if (t == null || t.type() == null || t.id() == null) throw new BusinessException(ErrorCode.INVALID_INPUT);
            if (!seen.add(t.type() + ":" + t.id())) continue;
            if (out.size() >= MAX_TAGS) throw new BusinessException(ErrorCode.TOO_MANY_TAGS);
            out.add(new Post.TagValue(t.type(), t.id(), nameOf(t.type(), t.id())));
        }
        return out;
    }

    /** 태그 대상의 이름 찾기 (팀은 한글 이름, 선수는 한글 이름이 있으면 그것). 없는 대상이면 오류 */
    private String nameOf(TagType type, Long id) {
        return switch (type) {
            case TEAM -> teamRepository.findById(id).map(Team::getDisplayName)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TAG_NOT_FOUND));
            case PLAYER -> playerRepository.findById(id)
                    .map((Player p) -> p.getKoreanName() != null && !p.getKoreanName().isBlank() ? p.getKoreanName() : p.getName())
                    .orElseThrow(() -> new BusinessException(ErrorCode.TAG_NOT_FOUND));
        };
    }
}
