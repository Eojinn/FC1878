package Eojinn.FC1878.overseas;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.overseas.OverseasDtos.OverseasResponse;
import Eojinn.FC1878.overseas.OverseasDtos.PlayerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** 해외파 목록: GET /api/overseas */
@Tag(name = "해외파")
@RestController
@RequestMapping("/api/overseas")
@RequiredArgsConstructor
public class OverseasController {

    private final OverseasPlayerRepository repository;

    /** 해외파 한국 선수 목록과 목록 기준 날짜 */
    @GetMapping
    @Transactional(readOnly = true)
    public OverseasResponse list() {
        List<OverseasPlayer> players = repository.findAllByOrderBySortOrderAscIdAsc();
        LocalDate asOf = players.stream()
                .map(p -> p.getUpdatedAt().toLocalDate())
                .max(LocalDate::compareTo)
                .orElse(null);
        return new OverseasResponse(asOf, players.stream().map(PlayerResponse::from).toList());
    }
}
