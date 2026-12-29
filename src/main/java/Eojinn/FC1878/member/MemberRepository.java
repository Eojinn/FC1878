package Eojinn.FC1878.member;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** 회원 DB 조회 */
public interface MemberRepository extends JpaRepository<Member, Long> {
    /** 이메일로 회원 찾기 (로그인) */
    Optional<Member> findByEmail(String email);

    /** 이 이메일로 가입한 회원이 있는지 */
    boolean existsByEmail(String email);

    /** 회원을 잠그고 읽기 (뱃지 구매: 같은 회원이 동시에 두 개를 사서 포인트가 모자라게 되는 일 막기) */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);

    /** 이 닉네임을 쓰는 회원이 있는지 */
    boolean existsByNickname(String nickname);

    /** 포인트가 이 값보다 많은 회원들 */
    List<Member> findByPointGreaterThan(int point);

    // ===== 관리자 =====

    /** 이메일 목록에 해당하는 회원들 (관리자 지정용) */
    List<Member> findByEmailIn(java.util.Collection<String> emails);

    /** 이 권한을 가진 회원 수 */
    long countByRole(Role role);

    /** 이 권한이 아닌 회원 수 (예: 탈퇴 제외 전체 회원 수) */
    long countByRoleNot(Role role);

    /** 이 권한이 아니고 이 시각 이후에 가입한 회원 수 (예: 오늘 가입) */
    long countByRoleNotAndCreatedAtGreaterThanEqual(Role role, java.time.LocalDateTime from);

    /** 회원 검색: 닉네임 · 이메일 일부, 권한 (q · role 이 null 이면 전체) */
    @org.springframework.data.jpa.repository.Query("""
            select m from Member m
             where (:q is null or m.nickname like concat('%', :q, '%') or m.email like concat('%', :q, '%'))
               and (:role is null or m.role = :role)
               and (:suspendedAt is null or m.suspendedUntil > :suspendedAt)""")
    org.springframework.data.domain.Page<Member> search(@org.springframework.data.repository.query.Param("q") String q,
                                                       @org.springframework.data.repository.query.Param("role") Role role,
                                                       @org.springframework.data.repository.query.Param("suspendedAt") java.time.LocalDateTime suspendedAt,
                                                       org.springframework.data.domain.Pageable pageable);

    /** 지금 이용 정지 중인 회원 수 (now 보다 뒤까지 정지) */
    long countBySuspendedUntilAfter(java.time.LocalDateTime now);
}
