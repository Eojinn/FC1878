package Eojinn.FC1878.badge;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 뱃지 상점: 승부예측으로 번 포인트로 뱃지를 사고(한 번만), 산 뱃지 중 하나를 닉네임 옆에 담.
 * 산 포인트는 member.spent_point 에 쌓여서 번 포인트(랭킹 점수)는 줄지 않음
 */
@Service
@RequiredArgsConstructor
public class BadgeService {

    private final MemberBadgeRepository memberBadgeRepository;
    private final MemberRepository memberRepository;
    private final MemberService memberService;

    /** 상점 한 칸: 뱃지 정보 + 내가 가졌는지 · 달았는지 */
    public record BadgeItem(String code, String emoji, String name, String description, int price, String tier,
                            boolean owned, boolean equipped) {
    }

    /** 내 상점 화면: 쓸 수 있는 포인트(번 - 쓴)와 뱃지 목록 */
    public record ShopResponse(int point, int spentPoint, int walletPoint, String equipped, List<BadgeItem> badges) {
    }

    @Transactional(readOnly = true)
    public ShopResponse shop(Long memberId) {
        return toShop(memberService.getMember(memberId));
    }

    /** 뱃지 사기: 잠그고 포인트 확인 → 산 기록 + 쓴 포인트. 처음 산 뱃지는 바로 달아 줌 */
    @Transactional
    public ShopResponse buy(Long memberId, String code) {
        Badge badge = find(code);
        Member member = memberRepository.findByIdForUpdate(memberId)
                .filter(m -> !m.isWithdrawn())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (memberBadgeRepository.existsByMemberIdAndBadge(memberId, badge)) {
            throw new BusinessException(ErrorCode.BADGE_ALREADY_OWNED);
        }
        if (!member.spend(badge.price())) throw new BusinessException(ErrorCode.NOT_ENOUGH_POINT);
        memberBadgeRepository.save(MemberBadge.of(member, badge));
        if (member.getBadge() == null) member.equipBadge(badge);
        return toShop(member);
    }

    /** 닉네임 옆 뱃지 바꾸기 (code 가 비어 있으면 떼기) */
    @Transactional
    public ShopResponse equip(Long memberId, String code) {
        Member member = memberService.getMember(memberId);
        if (code == null || code.isBlank()) {
            member.equipBadge(null);
        } else {
            Badge badge = find(code);
            if (!memberBadgeRepository.existsByMemberIdAndBadge(memberId, badge)) {
                throw new BusinessException(ErrorCode.BADGE_NOT_OWNED);
            }
            member.equipBadge(badge);
        }
        return toShop(member);
    }

    private static Badge find(String code) {
        Badge b = Badge.of(code);
        if (b == null) throw new BusinessException(ErrorCode.BADGE_NOT_FOUND);
        return b;
    }

    private ShopResponse toShop(Member m) {
        Set<Badge> owned = memberBadgeRepository.findByMemberId(m.getId()).stream()
                .map(MemberBadge::getBadge).collect(Collectors.toSet());
        List<BadgeItem> items = Arrays.stream(Badge.values())
                .map(b -> new BadgeItem(b.name(), b.emoji(), b.label(), b.description(), b.price(),
                        b.tier().name().toLowerCase(), owned.contains(b), b == m.getBadge()))
                .toList();
        return new ShopResponse(m.getPoint(), m.getSpentPoint(), m.getWalletPoint(),
                m.getBadge() == null ? null : m.getBadge().name(), items);
    }
}
