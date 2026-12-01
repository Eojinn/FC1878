package Eojinn.FC1878.tactic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TacticBoardRepository extends JpaRepository<TacticBoard, Long> {

    List<TacticBoard> findByMemberIdOrderByUpdatedAtDesc(Long memberId);

    long countByMemberId(Long memberId);

    Optional<TacticBoard> findByShareCode(String shareCode);

    boolean existsByShareCode(String shareCode);
}
