package Eojinn.FC1878.lineup;

import Eojinn.FC1878.player.PhotoFocus;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerPhoto;

/** 팀빌더 응답 형식 모음 */
public class LineupDtos {

    /** 팀빌더 선수 카드 (자리에 넣는 선수) */
    public record PlayerCard(Long id, String name, String koreanName, String role, String position, Integer number,
                             String nationality, Long teamId, String teamName, String teamLogoUrl,
                             String photoUrl, PhotoFocus photoFocus) {
        /** 선수 엔티티를 카드로 (작은 사진 주소와 얼굴 위치 포함) */
        public static PlayerCard from(Player p) {
            return new PlayerCard(p.getId(), p.getName(), p.getKoreanName(), p.getRole(), p.getPosition(), p.getShirtNumber(),
                    p.getNationality(), p.getTeam() == null ? null : p.getTeam().getId(), p.getTeamName(), p.getTeamLogoUrl(),
                    p.photoUrl(PlayerPhoto.SMALL), p.photoFocus());
        }
    }
}
