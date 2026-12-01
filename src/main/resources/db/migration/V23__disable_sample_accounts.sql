-- 샘플 데이터 기능(DevDataSeeder)을 없애면서, 예전에 그 기능이 만든 회원이 남아 있으면 로그인할 수 없게 정리
-- (sample1~N@fc1878.dev, 비밀번호가 코드에 공개돼 있었음). 없으면 아무 일도 하지 않음
-- 회원 탈퇴와 같은 방식: 이메일 · 닉네임 · 비밀번호를 바꾸고 WITHDRAWN. 비밀번호 칸은 BCrypt 형식이 아니라 어떤 값으로도 로그인 불가
UPDATE post
   SET deleted = TRUE
 WHERE member_id IN (SELECT id FROM (SELECT id FROM member WHERE email LIKE 'sample%@fc1878.dev') s);

UPDATE member
   SET email            = CONCAT('withdrawn-', id, '@deleted.fc1878'),
       nickname         = CONCAT('탈퇴한회원', id),
       password         = 'disabled-sample-account',
       role             = 'WITHDRAWN',
       point            = 0,
       favorite_team_id = NULL
 WHERE email LIKE 'sample%@fc1878.dev';
