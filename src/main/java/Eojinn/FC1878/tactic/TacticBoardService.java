package Eojinn.FC1878.tactic;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticDetail;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticSaveRequest;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;

/**
 * 전술판 저장 · 공유.
 * - 회원당 MAX_PER_MEMBER 개까지, 판 데이터는 JSON 객체(teams 포함)인지 확인하고 그대로 저장
 * - 공유 코드: 무작위 10글자 (영문 대소문자 + 숫자), 링크 /tactics/{code} 로 누구나 읽기 전용 열람
 */
@Service
@RequiredArgsConstructor
public class TacticBoardService {

    static final int MAX_PER_MEMBER = 30;
    static final int MAX_DATA_CHARS = 200_000;
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"; // 헷갈리는 0 O 1 l I 제외
    private static final int CODE_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TacticBoardRepository repository;
    private final MemberService memberService;
    private final ObjectMapper objectMapper;

    /** 내 전술판 목록 */
    @Transactional(readOnly = true)
    public List<TacticSummary> mine(Long memberId) {
        return repository.findByMemberIdOrderByUpdatedAtDesc(memberId).stream().map(this::summary).toList();
    }

    /** 전술판 저장 (회원당 개수 제한, 내용 크기 · 형식 확인, 공유 코드 발급) */
    @Transactional
    public TacticDetail create(Long memberId, TacticSaveRequest req) {
        if (repository.countByMemberId(memberId) >= MAX_PER_MEMBER) throw new BusinessException(ErrorCode.TOO_MANY_TACTICS);
        String data = checkedData(req.data());
        TacticBoard b = repository.save(TacticBoard.of(memberService.getMember(memberId), req.title().strip(), data, newCode()));
        return detail(b, memberId);
    }

    /** 전술판 수정 (내 것만) */
    @Transactional
    public TacticDetail update(Long memberId, Long id, TacticSaveRequest req) {
        TacticBoard b = owned(memberId, id);
        b.update(req.title().strip(), checkedData(req.data()));
        return detail(b, memberId);
    }

    /** 전술판 삭제 (내 것만) */
    @Transactional
    public void delete(Long memberId, Long id) {
        repository.delete(owned(memberId, id));
    }

    /** 공유 코드로 보기 (누구나) */
    @Transactional(readOnly = true)
    public TacticDetail shared(String code, Long memberIdOrNull) {
        return detail(find(code), memberIdOrNull);
    }

    /** 게시글에 붙일 전술판이 있는지 (PostService 가 씀) */
    @Transactional(readOnly = true)
    public boolean exists(String code) {
        return code != null && repository.existsByShareCode(code);
    }

    /** 공유 코드로 찾기 (없으면 오류) */
    private TacticBoard find(String code) {
        return repository.findByShareCode(code).orElseThrow(() -> new BusinessException(ErrorCode.TACTIC_NOT_FOUND));
    }

    /** 내 전술판 찾기 (남의 것이면 오류) */
    private TacticBoard owned(Long memberId, Long id) {
        TacticBoard b = repository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.TACTIC_NOT_FOUND));
        if (!b.isOwnedBy(memberId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return b;
    }

    /** JSON 객체이고 teams(객체)가 있어야 전술판 데이터로 인정 (다시 직렬화해서 공백 등 정리) */
    String checkedData(String data) {
        if (data == null || data.length() > MAX_DATA_CHARS) throw new BusinessException(ErrorCode.INVALID_TACTIC);
        Map<?, ?> root;
        try {
            root = objectMapper.readValue(data, Map.class);
        } catch (RuntimeException e) {
            throw new BusinessException(ErrorCode.INVALID_TACTIC);
        }
        if (root == null || !(root.get("teams") instanceof Map<?, ?>)) throw new BusinessException(ErrorCode.INVALID_TACTIC);
        return objectMapper.writeValueAsString(root);
    }

    /** 겹치지 않는 공유 코드 만들기 (무작위, 겹치면 다시 시도) */
    private String newCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            if (!repository.existsByShareCode(sb.toString())) return sb.toString();
        }
        throw new BusinessException(ErrorCode.INTERNAL_ERROR);
    }

    /** 목록용 요약 (팀 · 포메이션 설명 포함) */
    private TacticSummary summary(TacticBoard b) {
        return new TacticSummary(b.getId(), b.getTitle(), b.getShareCode(), describe(b.getData()), b.getUpdatedAt());
    }

    /** 상세 응답 (내 것인지 포함) */
    private TacticDetail detail(TacticBoard b, Long memberIdOrNull) {
        return new TacticDetail(b.getId(), b.getTitle(), b.getShareCode(), b.getData(), b.getMember().getNickname(),
                memberIdOrNull != null && b.isOwnedBy(memberIdOrNull), b.getUpdatedAt());
    }

    /** "토트넘 4-3-3 vs 아스널 4-4-2" (한 팀만 보이는 판이면 그 팀만) */
    String describe(String data) {
        try {
            Map<?, ?> root = objectMapper.readValue(data, Map.class);
            Map<?, ?> teams = root.get("teams") instanceof Map<?, ?> m ? m : Map.of();
            String home = team(teams.get("home"));
            String away = team(teams.get("away"));
            Object show = root.get("show");
            if ("home".equals(show)) return home;
            if ("away".equals(show)) return away;
            return (home + " vs " + away).strip();
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** 판 데이터의 팀 하나를 "토트넘 4-3-3" 같은 설명으로 */
    private static String team(Object t) {
        if (!(t instanceof Map<?, ?> m)) return "";
        Object name = m.get("name");
        Object formation = m.get("formation");
        return ((name == null ? "" : name) + " " + (formation == null ? "" : formation)).strip();
    }
}
