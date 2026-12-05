package Eojinn.FC1878.lineup;

import Eojinn.FC1878.player.PhotoFocus;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerPhoto;

public class LineupDtos {

    /** 팀빌더 선수 카드 (자리에 넣는 선수) */
    public record PlayerCard(Long id, String name, String koreanName, String role, String position, Integer number,
                             String nationality, Long teamId, String teamName, String teamLogoUrl,
                             String photoUrl, PhotoFocus photoFocus) {
        public static PlayerCard from(Player p) {
            return new PlayerCard(p.getId(), p.getName(), p.getKoreanName(), p.getRole(), p.getPosition(), p.getShirtNumber(),
                    p.getNationality(), p.getTeam() == null ? null : p.getTeam().getId(), p.getTeamName(), p.getTeamLogoUrl(),
                    p.photoUrl(PlayerPhoto.SMALL), p.photoFocus());
        }
    }
}
