package Eojinn.FC1878.oauth;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 소셜 계정 연결 DB 조회 */
public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

    /** 소셜 로그인 종류 + 그쪽 회원 id 로 연결된 계정 찾기 (회원 정보도 함께) */
    @EntityGraph(attributePaths = "member")
    Optional<SocialAccount> findByProviderAndProviderUserId(String provider, String providerUserId);

    /** 한 회원에게 연결된 소셜 계정들 */
    List<SocialAccount> findByMemberId(Long memberId);

    /** 한 회원의 소셜 연결 모두 지우기 (탈퇴) */
    void deleteByMemberId(Long memberId);
}
