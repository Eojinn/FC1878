package Eojinn.FC1878.transfer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 이적 DB 조회 */
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    /** 전체 이적 (최근 순) */
    List<Transfer> findAllByOrderByTransferDateDescIdDesc();

    /** 영문 이름이 같은 선수의 최근 이적 5건 (선수 페이지) */
    List<Transfer> findTop5ByPlayerNameEnIgnoreCaseOrderByTransferDateDesc(String playerNameEn);

    List<Transfer> findTop10ByPlayerNameContainingOrPlayerNameEnContainingIgnoreCaseOrderByTransferDateDesc(
            String playerName, String playerNameEn);
}
