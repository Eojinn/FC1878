package Eojinn.FC1878.badge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MemberBadgeRepository extends JpaRepository<MemberBadge, Long> {

    List<MemberBadge> findByMemberId(Long memberId);

    boolean existsByMemberIdAndBadge(Long memberId, Badge badge);
}
