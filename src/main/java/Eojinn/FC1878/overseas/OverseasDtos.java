package Eojinn.FC1878.overseas;

import java.time.LocalDate;
import java.util.List;

/** 해외파 응답 형식 모음 */
public final class OverseasDtos {

    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private OverseasDtos() {
    }

    /** asOf: 목록이 마지막으로 바뀐 날짜 (화면에 "○월 ○일 기준"으로 표시) */
    public record OverseasResponse(LocalDate asOf, List<PlayerResponse> players) {
    }

    /** 해외파 선수 한 명 (소속팀, 임대면 원소속팀, 리그, 지도에 찍을 도시 좌표) */
    public record PlayerResponse(Long id, String name, String nameEn, String position, String club, String parentClub,
                                 boolean onLoan, String league, String countryCode, String countryName,
                                 String city, double latitude, double longitude) {
        /** 해외파 엔티티를 응답으로 */
        public static PlayerResponse from(OverseasPlayer p) {
            return new PlayerResponse(p.getId(), p.getName(), p.getNameEn(), p.getPosition().name(), p.getClub(), p.getParentClub(),
                    p.isOnLoan(), p.getLeague(), p.getCountryCode(), p.getCountryName(),
                    p.getCity(), p.getLatitude(), p.getLongitude());
        }
    }
}
