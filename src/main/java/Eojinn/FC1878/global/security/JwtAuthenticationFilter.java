package Eojinn.FC1878.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import Eojinn.FC1878.member.SuspensionGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Authorization: Bearer {token} 헤더를 읽어 SecurityContext 에 memberId(Long)를 principal 로 넣는다. */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final SuspensionGuard suspensionGuard;

    /** 요청마다 한 번 실행: Authorization 헤더의 "Bearer 토큰"이 올바르면 그 회원으로 로그인된 상태로 만들어 줌 (토큰이 없거나 틀리면 비로그인으로 그냥 통과) */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwtProvider.parse(header.substring(7)).ifPresent(claims -> {
                Long memberId = Long.valueOf(claims.getSubject());
                if (suspensionGuard.isBlocked(memberId)) return; // 방금 이용 정지된 회원: 비로그인으로 취급
                String role = claims.get("role", String.class);
                var auth = new UsernamePasswordAuthenticationToken(
                        memberId, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            });
        }
        chain.doFilter(request, response);
    }
}
