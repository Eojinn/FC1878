package Eojinn.FC1878.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);

    List<Member> findByPointGreaterThan(int point);

    // ===== 관리자 =====

    List<Member> findByEmailIn(java.util.Collection<String> emails);

    long countByRole(Role role);

    long countByRoleNot(Role role);

    long countByRoleNotAndCreatedAtGreaterThanEqual(Role role, java.time.LocalDateTime from);

    /** 회원 검색: 닉네임 · 이메일 일부, 권한 (q · role 이 null 이면 전체) */
    @org.springframework.data.jpa.repository.Query("""
            select m from Member m
             where (:q is null or m.nickname like concat('%', :q, '%') or m.email like concat('%', :q, '%'))
               and (:role is null or m.role = :role)""")
    org.springframework.data.domain.Page<Member> search(@org.springframework.data.repository.query.Param("q") String q,
                                                       @org.springframework.data.repository.query.Param("role") Role role,
                                                       org.springframework.data.domain.Pageable pageable);
}
