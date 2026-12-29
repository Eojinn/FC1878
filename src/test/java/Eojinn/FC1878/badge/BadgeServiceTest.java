package Eojinn.FC1878.badge;

import Eojinn.FC1878.badge.BadgeService.ShopResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BadgeServiceTest {

    @Mock MemberBadgeRepository memberBadgeRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberService memberService;
    @InjectMocks BadgeService badgeService;

    Member me;
    /** 저장된 뱃지 (save 하면 쌓이고 findByMemberId 로 돌려줌) */
    final List<MemberBadge> owned = new ArrayList<>();

    @BeforeEach
    void setUp() {
        me = member(1, "me");
        me.addPoint(250);
        when(memberRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(me));
        when(memberService.getMember(1L)).thenReturn(me);
        when(memberBadgeRepository.findByMemberId(1L)).thenAnswer(i -> List.copyOf(owned));
        when(memberBadgeRepository.existsByMemberIdAndBadge(eq(1L), any()))
                .thenAnswer(i -> owned.stream().anyMatch(mb -> mb.getBadge() == i.getArgument(1)));
        when(memberBadgeRepository.save(any())).thenAnswer(i -> {
            owned.add(i.getArgument(0));
            return i.getArgument(0);
        });
    }

    private static void assertError(Runnable r, ErrorCode code) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("사기: 쓴 포인트만 늘고 번 포인트(랭킹 점수)는 그대로, 처음 산 뱃지는 바로 닮")
    void buy() {
        ShopResponse res = badgeService.buy(1L, "FIRE");

        assertThat(me.getPoint()).isEqualTo(250);
        assertThat(me.getSpentPoint()).isEqualTo(100);
        assertThat(me.getWalletPoint()).isEqualTo(150);
        assertThat(me.getBadge()).isEqualTo(Badge.FIRE);
        assertThat(res.walletPoint()).isEqualTo(150);
        assertThat(res.equipped()).isEqualTo("FIRE");
        assertThat(res.badges()).filteredOn(BadgeService.BadgeItem::owned).extracting(BadgeService.BadgeItem::code)
                .containsExactly("FIRE");

        // 두 번째로 산 뱃지는 달고 있던 뱃지를 안 바꿈
        badgeService.buy(1L, "ROOKIE");
        assertThat(me.getBadge()).isEqualTo(Badge.FIRE);
        assertThat(me.getWalletPoint()).isEqualTo(120);
    }

    @Test
    @DisplayName("사기: 포인트가 모자라면 · 이미 가졌으면 · 없는 뱃지면 막고 아무것도 안 바꿈")
    void buyRejected() {
        assertError(() -> badgeService.buy(1L, "KING"), ErrorCode.NOT_ENOUGH_POINT);
        assertThat(me.getSpentPoint()).isZero();
        verify(memberBadgeRepository, never()).save(any());

        badgeService.buy(1L, "FIRE");
        assertError(() -> badgeService.buy(1L, "FIRE"), ErrorCode.BADGE_ALREADY_OWNED);
        assertThat(me.getSpentPoint()).isEqualTo(100);

        assertError(() -> badgeService.buy(1L, "NOPE"), ErrorCode.BADGE_NOT_FOUND);
    }

    @Test
    @DisplayName("달기: 가진 뱃지만, 빈 값이면 떼기")
    void equip() {
        assertError(() -> badgeService.equip(1L, "SNIPER"), ErrorCode.BADGE_NOT_OWNED);

        badgeService.buy(1L, "ROOKIE");
        badgeService.buy(1L, "SNIPER");
        assertThat(badgeService.equip(1L, "SNIPER").equipped()).isEqualTo("SNIPER");
        assertThat(me.getBadge()).isEqualTo(Badge.SNIPER);

        assertThat(badgeService.equip(1L, null).equipped()).isNull();
        assertThat(me.getBadge()).isNull();
    }

    @Test
    @DisplayName("회원: 쓸 수 있는 포인트는 0 아래로 안 내려가고, 모자라면 안 씀, 탈퇴하면 뱃지를 뗌")
    void memberWallet() {
        Member m = member(2, "other");
        m.addPoint(50);
        assertThat(m.spend(60)).isFalse();
        assertThat(m.spend(50)).isTrue();
        assertThat(m.getWalletPoint()).isZero();
        m.addPoint(-30);                              // 정산을 되돌려 번 포인트가 줄어도
        assertThat(m.getWalletPoint()).isZero();      // 음수가 되지 않음

        m.equipBadge(Badge.ROOKIE);
        m.withdraw("x");
        assertThat(m.getBadge()).isNull();
    }

    @Test
    @DisplayName("상점 목록: 가격 순서대로 9종, 이름으로 찾기")
    void catalog() {
        assertThat(Badge.values()).hasSize(9);
        for (int i = 1; i < Badge.values().length; i++) {
            assertThat(Badge.values()[i].price()).isGreaterThanOrEqualTo(Badge.values()[i - 1].price());
        }
        assertThat(Badge.of("KING")).isEqualTo(Badge.KING);
        assertThat(Badge.of("king")).isNull();
        assertThat(BadgeTag.of(Badge.KING)).isEqualTo(new BadgeTag("KING", "👑", "킹", "legendary"));
        assertThat(BadgeTag.of(Badge.ROOKIE).tier()).isEqualTo("common");
        assertThat(BadgeTag.of(null)).isNull();
    }
}
