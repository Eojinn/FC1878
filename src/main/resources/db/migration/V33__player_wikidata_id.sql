-- 선수의 Wikidata 번호(Q…): 커리어를 한 번 정확히 찾으면(생년월일로 확인) 저장해 두고, 다음부터는 이름 검색 없이 바로 가져옴
ALTER TABLE player ADD COLUMN wikidata_id VARCHAR(20);
