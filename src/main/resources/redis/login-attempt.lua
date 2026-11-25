-- 이메일별 로그인 시도를 센다. 확인과 증가를 한 번에 실행해 동시 요청이 한도를 넘어 비밀번호를 확인하지 못하게 한다.
-- 성공하면 서버가 키를 지우므로, 남아 있는 횟수는 연속 실패 횟수와 같다.
-- KEYS[1]: 시도 횟수 키
-- ARGV: 최대 시도 횟수, 집계 기간(ms)
-- 반환: 허용하면 0, 한도에 도달했으면 다시 시도할 수 있을 때까지 남은 시간(ms)

local count = tonumber(redis.call('GET', KEYS[1]) or '0')

if count >= tonumber(ARGV[1]) then
  local ttl = redis.call('PTTL', KEYS[1])
  if ttl > 0 then
    return ttl
  end
  -- TTL이 없는 키는 영구 잠금이 되므로 집계 기간을 다시 건다
  redis.call('PEXPIRE', KEYS[1], ARGV[2])
  return tonumber(ARGV[2])
end

redis.call('INCR', KEYS[1])
-- 첫 시도에만 기간을 건다. 이후 시도가 기간을 늘리지 않아야 고정된 시간 뒤에 풀린다
if redis.call('PTTL', KEYS[1]) < 0 then
  redis.call('PEXPIRE', KEYS[1], ARGV[2])
end
return 0
