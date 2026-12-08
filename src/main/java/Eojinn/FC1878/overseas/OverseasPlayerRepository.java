package Eojinn.FC1878.overseas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 해외파 DB 조회 */
public interface OverseasPlayerRepository extends JpaRepository<OverseasPlayer, Long> {

    /** 전체 목록 (정해 둔 순서대로) */
    List<OverseasPlayer> findAllByOrderBySortOrderAscIdAsc();

    /** 이름 검색 (최대 10명) */
    List<OverseasPlayer> findTop10ByNameContainingOrderBySortOrder(String name);
}
