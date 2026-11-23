-- 한 기기의 세션을 삭제하고 사용자별 세션 목록에서도 뺀다.
-- KEYS[1]: 세션 키
-- ARGV: 세션 ID

local userId = redis.call('HGET', KEYS[1], 'userId')
if not userId then
  return 0
end

redis.call('DEL', KEYS[1])
redis.call('ZREM', 'auth:user:' .. userId .. ':sessions', ARGV[1])
return 1
