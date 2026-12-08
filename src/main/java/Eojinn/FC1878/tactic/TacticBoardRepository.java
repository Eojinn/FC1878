package Eojinn.FC1878.tactic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 전술판 DB 조회 */
public interface TacticBoardRepository extends JpaRepository<TacticBoard, Long> {

    /** 내 전술판 목록 (최근 수정 순) */
    List<TacticBoard> findByMemberIdOrderByUpdatedAtDesc(Long memberId);

    /** 한 회원의 전술판 수 (저장 개수 제한용) */
    long countByMemberId(Long memberId);

    /** 공유 코드로 찾기 */
    Optional<TacticBoard> findByShareCode(String shareCode);

    /** 이 공유 코드를 이미 쓰고 있는지 */
    boolean existsByShareCode(String shareCode);
}
