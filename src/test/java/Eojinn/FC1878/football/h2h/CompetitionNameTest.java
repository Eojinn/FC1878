package Eojinn.FC1878.football.h2h;

import Eojinn.FC1878.external.FootballDataDtos.Competition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 상대 전적의 대회 이름: 아는 대회는 한글로 */
class CompetitionNameTest {

    @Test
    @DisplayName("아는 대회 코드는 한글 이름, 모르는 대회는 받은 이름 그대로, 없으면 null")
    void koreanName() {
        assertThat(HeadToHeadService.competitionName(new Competition(2001, "UEFA Champions League", "CL", null))).isEqualTo("챔피언스리그");
        assertThat(HeadToHeadService.competitionName(new Competition(2021, "Premier League", "PL", null))).isEqualTo("프리미어리그");
        assertThat(HeadToHeadService.competitionName(new Competition(9999, "FA Cup", "FAC", null))).isEqualTo("FA Cup");
        assertThat(HeadToHeadService.competitionName(null)).isNull();
    }
}
