-- 일반 리그 순위표에 조 이름 대신 "Matchday" 같은 값이 저장돼서 화면에 "Matchday조" 가 보이던 것 정리.
-- 진짜 조 이름(알파벳 1~2자: A ~ L)만 남기고 나머지는 NULL (다음 순위 동기화부터는 FootballSyncService.groupOf 가 걸러 냄)
UPDATE standing
SET group_name = NULL
WHERE group_name IS NOT NULL
  AND NOT (CHAR_LENGTH(group_name) BETWEEN 1 AND 2 AND group_name REGEXP '^[A-Za-z]+$');
