package Eojinn.FC1878.member;

import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 회원 엔티티: 이메일 · 비밀번호(암호화) · 닉네임 · 권한 · 포인트 · 좋아하는 팀 · 예측 연속 적중 기록 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true, length = 30)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private Role role;

    @Column(nullable = false)
    private int point;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "favorite_team_id")
    private Team favoriteTeam;

    /** 이메일+비밀번호로 로그인할 수 있는지. 소셜 로그인으로 가입한 회원은 false */
    @Column(nullable = false)
    private boolean passwordLogin;

    /** 승부예측 연속 적중 (지금 / 최고) */
    @Column(nullable = false)
    private int currentStreak;

    @Column(nullable = false)
    private int bestStreak;

    /** 이메일 인증을 마친 시각 (안 했으면 null). 소셜 가입 · 기능 도입 전 가입 회원은 인증된 것으로 봄 (V29) */
    private LocalDateTime emailVerifiedAt;

    /** 이용 정지가 끝나는 시각 (null = 정지 아님, PERMANENT = 영구 정지). 시각이 지나면 저절로 풀림 */
    private LocalDateTime suspendedUntil;

    /** 이용 정지 사유 (본인이 로그인할 때 보여 줌) */
    @Column(length = 200)
    private String suspendReason;

    /** 영구 정지로 저장하는 시각 (DB DATETIME 의 최댓값 근처) */
    public static final LocalDateTime PERMANENT = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    /** 새 회원 만들기 (일반 회원 권한, 포인트 0) */
    public static Member create(String email, String encodedPassword, String nickname) {
        Member m = new Member();
        m.email = email;
        m.password = encodedPassword;
        m.nickname = nickname;
        m.role = Role.USER;
        m.point = 0;
        m.passwordLogin = true;
        return m;
    }

    /** 소셜 로그인으로 가입 (비밀번호는 아무도 모르는 무작위 값) */
    public static Member createSocial(String email, String randomEncodedPassword, String nickname) {
        Member m = create(email, randomEncodedPassword, nickname);
        m.passwordLogin = false;
        // 소셜 서비스가 확인해 준 계정이라 따로 이메일 인증을 받지 않음
        m.emailVerifiedAt = LocalDateTime.now();
        return m;
    }

    /** 포인트 더하기 (빼려면 음수) */
    public void addPoint(int amount) {
        this.point += amount;
    }

    /** 예측 적중: 연속 적중 +1, 최고 기록 갱신. @return 지금 연속 적중 수 */
    public int recordHit() {
        this.currentStreak++;
        this.bestStreak = Math.max(this.bestStreak, this.currentStreak);
        return this.currentStreak;
    }

    /** 예측 실패: 연속 적중 끊김 */
    public void recordMiss() {
        this.currentStreak = 0;
    }

    /** 비밀번호 바꾸기 (암호화된 값을 받음) */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    /** 닉네임 바꾸기 */
    public void changeNickname(String nickname) {
        this.nickname = nickname;
    }

    /** 탈퇴한 회원인지 */
    public boolean isWithdrawn() {
        return role == Role.WITHDRAWN;
    }

    /**
     * 회원 탈퇴: 게시글·댓글·예측 기록은 남겨두고 개인정보만 지운다.
     * 이메일이 바뀌므로 같은 이메일로 다시 가입할 수 있고, 예전 비밀번호로는 로그인할 수 없다.
     */
    public void withdraw(String randomEncodedPassword) {
        this.email = "withdrawn-" + id + "@deleted.fc1878";
        this.nickname = "탈퇴한회원" + id;
        this.password = randomEncodedPassword;
        this.role = Role.WITHDRAWN;
        this.point = 0;
        this.favoriteTeam = null;
    }

    /** 지금 이용 정지 중인지 (기한이 지났으면 false) */
    public boolean isSuspended(LocalDateTime now) {
        return suspendedUntil != null && now.isBefore(suspendedUntil);
    }

    /** 영구 정지인지 */
    public boolean isPermanentlySuspended() {
        return PERMANENT.equals(suspendedUntil);
    }

    /** 이용 정지 (until 까지, 영구면 PERMANENT) */
    public void suspend(LocalDateTime until, String reason) {
        this.suspendedUntil = until;
        this.suspendReason = reason;
    }

    /** 이용 정지 해제 */
    public void unsuspend() {
        this.suspendedUntil = null;
        this.suspendReason = null;
    }

    /** 이메일 인증을 마쳤는지 */
    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    /** 이메일 인증 완료 표시 (이미 인증했으면 처음 시각 유지) */
    public void markEmailVerified(LocalDateTime when) {
        if (this.emailVerifiedAt == null) this.emailVerifiedAt = when;
    }

    /** 관리자가 권한 바꾸기 (USER ↔ ADMIN) */
    public void changeRole(Role role) {
        this.role = role;
    }

    /** 관리자인지 */
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /** 좋아하는 팀 바꾸기 (null 이면 해제) */
    public void changeFavoriteTeam(Team team) {
        this.favoriteTeam = team;
    }
}
