package Eojinn.FC1878.community.post;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostReportRepository extends JpaRepository<PostReport, Long> {

    boolean existsByPostIdAndMemberId(Long postId, Long memberId);
}
