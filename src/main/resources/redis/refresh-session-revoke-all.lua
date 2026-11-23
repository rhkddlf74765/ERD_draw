-- 사용자의 모든 기기 세션을 삭제한다. 비밀번호 변경처럼 전체 로그아웃이 필요한 기능에서 쓴다.
-- KEYS[1]: 사용자별 세션 목록 키
-- 반환: 실제로 삭제한 세션 수

local sessionIds = redis.call('ZRANGE', KEYS[1], 0, -1)
local deleted = 0

for _, sessionId in ipairs(sessionIds) do
  deleted = deleted + redis.call('DEL', 'auth:session:' .. sessionId)
end

redis.call('DEL', KEYS[1])
return deleted
