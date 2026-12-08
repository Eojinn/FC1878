package Eojinn.FC1878.tactic;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticDetail;
import Eojinn.FC1878.tactic.TacticBoardDtos.TacticSaveRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** 전술판 저장 · 공유: 데이터 검증, 개수 제한, 공유 코드, 내 판만 수정 · 삭제, 요약 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TacticBoardServiceTest {

    static final String BOARD = """
            {"show":"both","teams":{"home":{"name":"토트넘","formation":"4-3-3","players":[]},
             "away":{"name":"아스널","formation":"4-4-2","players":[]}},"ball":null,"drawings":[]}""";

    @Mock TacticBoardRepository repository;
    @Mock MemberService memberService;

    TacticBoardService service;

    @BeforeEach
    void setUp() {
        service = new TacticBoardService(repository, memberService, JsonMapper.builder().build());
        when(memberService.getMember(1L)).thenReturn(member(1, "me"));
        when(repository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 10));
    }

    /** 이 코드를 실행하면 이 ErrorCode 의 BusinessException 이 나는지 확인 */
    private static void expectError(Runnable r, ErrorCode code) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("저장: 공유 코드는 헷갈리는 글자 없이 10자, 데이터는 정리해서 저장, 내 판으로 표시")
    void create() {
        TacticDetail d = service.create(1L, new TacticSaveRequest("  북런던 더비 대비  ", BOARD));

        ArgumentCaptor<TacticBoard> saved = ArgumentCaptor.forClass(TacticBoard.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo("북런던 더비 대비");
        assertThat(saved.getValue().getShareCode()).matches("^[A-HJ-NP-Za-km-z2-9]{10}$");
        assertThat(saved.getValue().getData()).doesNotContain("\n").contains("\"formation\":\"4-3-3\"");
        assertThat(d.mine()).isTrue();
        assertThat(d.authorNickname()).isEqualTo("me");
    }

    @Test
    @DisplayName("전술판 데이터가 아니면 거절 (JSON 아님 · 배열 · teams 없음)")
    void invalidData() {
        expectError(() -> service.create(1L, new TacticSaveRequest("t", "not json")), ErrorCode.INVALID_TACTIC);
        expectError(() -> service.create(1L, new TacticSaveRequest("t", "[1,2]")), ErrorCode.INVALID_TACTIC);
        expectError(() -> service.create(1L, new TacticSaveRequest("t", "{\"drawings\":[]}")), ErrorCode.INVALID_TACTIC);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("회원당 30개까지")
    void limit() {
        when(repository.countByMemberId(1L)).thenReturn(30L);
        expectError(() -> service.create(1L, new TacticSaveRequest("t", BOARD)), ErrorCode.TOO_MANY_TACTICS);
    }

    @Test
    @DisplayName("수정 · 삭제는 내 판만")
    void ownerOnly() {
        TacticBoard others = withId(TacticBoard.of(member(2, "other"), "남의 판", BOARD, "Abcdefgh23"), 20);
        when(repository.findById(20L)).thenReturn(Optional.of(others));

        expectError(() -> service.update(1L, 20L, new TacticSaveRequest("t", BOARD)), ErrorCode.FORBIDDEN);
        expectError(() -> service.delete(1L, 20L), ErrorCode.FORBIDDEN);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("공유 보기: 누구나, 다른 사람에게는 mine=false, 없는 코드는 오류")
    void shared() {
        TacticBoard b = withId(TacticBoard.of(member(2, "other"), "공유 판", BOARD, "Abcdefgh23"), 20);
        when(repository.findByShareCode("Abcdefgh23")).thenReturn(Optional.of(b));

        assertThat(service.shared("Abcdefgh23", null).mine()).isFalse();
        assertThat(service.shared("Abcdefgh23", 2L).mine()).isTrue();
        when(repository.findByShareCode(anyString())).thenReturn(Optional.empty());
        expectError(() -> service.shared("nope", null), ErrorCode.TACTIC_NOT_FOUND);
    }

    @Test
    @DisplayName("목록 요약: 두 팀이면 'A 4-3-3 vs B 4-4-2', 한 팀만 보이면 그 팀만")
    void describe() {
        assertThat(service.describe(BOARD)).isEqualTo("토트넘 4-3-3 vs 아스널 4-4-2");
        assertThat(service.describe(BOARD.replace("\"both\"", "\"away\""))).isEqualTo("아스널 4-4-2");
        assertThat(service.describe("broken")).isEmpty();
    }
}
