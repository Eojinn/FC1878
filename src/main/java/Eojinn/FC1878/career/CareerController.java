package Eojinn.FC1878.career;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.career.CareerDtos.CareerResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 선수 커리어 (Wikidata)
 * - GET /api/players/{id}/career          : DB에 있는 선수 (영문 이름 + 생년월일로 정확히 찾음)
 * - GET /api/career?name=손흥민&lang=ko&korea=true : 해외파·이적시장처럼 DB에 없는 선수
 */
@Tag(name = "커리어", description = "선수 커리어 (Wikidata)")
@RestController
@RequiredArgsConstructor
public class CareerController {

    private final CareerService careerService;
    private final PlayerRepository playerRepository;

    /**
     * DB 선수의 커리어 (선수 페이지): 저장해 둔 Wikidata 번호가 있으면 바로, 없으면 이름 · 생년월일 · 한국 선수 여부로 찾음.
     * 생년월일로 확인해서 찾았으면 그 번호를 저장해 다음부터 검색 없이 (이름 표기가 달라 매번 못 찾는 일을 줄임)
     */
    @GetMapping("/api/players/{id}/career")
    public CareerResponse playerCareer(@PathVariable Long id) {
        Player p = playerRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "선수를 찾을 수 없어요."));
        boolean korea = p.getNationality() != null && p.getNationality().toLowerCase(Locale.ROOT).contains("korea");
        CareerResponse res = p.getWikidataId() != null
                ? careerService.lookupById(p.getWikidataId())
                : careerService.lookup(p.getName(), "en", p.getDateOfBirth(), korea);
        if (!res.found()) return res;
        boolean changed = false;
        // 커리어에서 한글 이름을 알게 됐으면 저장 → 다음부터 한글로 검색 가능
        if (res.koreanName() != null && p.getKoreanName() == null) {
            p.markKoreanName(res.koreanName(), LocalDateTime.now());
            changed = true;
        }
        // 생년월일로 확인한 사람만 번호를 저장 (생년월일을 모르면 동명이인일 수 있어서 저장하지 않음)
        if (p.getWikidataId() == null && p.getDateOfBirth() != null && res.wikidataId() != null
                && p.getDateOfBirth().toString().equals(res.birthDate())) {
            p.markWikidataId(res.wikidataId());
            changed = true;
        }
        if (changed) playerRepository.save(p);
        return res;
    }

    /** 이름으로 커리어 찾기 (해외파 등 DB 에 없는 선수). lang: 이름 언어, birth: 동명이인 구분용 생년월일 */
    @GetMapping("/api/career")
    public CareerResponse career(@RequestParam String name,
                                 @RequestParam(defaultValue = "en") String lang,
                                 @RequestParam(required = false) LocalDate birth,
                                 @RequestParam(defaultValue = "false") boolean korea) {
        if (name.isBlank() || name.length() > 60) throw new BusinessException(ErrorCode.INVALID_INPUT, "이름을 확인해 주세요.");
        return careerService.lookup(name, lang, birth, korea);
    }
}
