-- 기기별 Refresh 세션을 만든다. 저장과 TTL 설정을 한 번에 실행해 TTL 없는 키가 남지 않게 한다.
-- KEYS[1]: 세션 키, KEYS[2]: 사용자별 세션 목록 키
-- ARGV: 세션 ID, 사용자 ID, 토큰 해시, 유휴 TTL(ms), 절대 TTL(ms)

local function format(value)
  return string.format('%.0f', value)
end

local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
local absoluteAt = now + tonumber(ARGV[5])
local expireAt = math.min(now + tonumber(ARGV[4]), absoluteAt)

redis.call('HSET', KEYS[1],
  'userId', ARGV[2],
  'currentHash', ARGV[3],
  'absoluteAt', format(absoluteAt),
  'createdAt', format(now))
redis.call('PEXPIREAT', KEYS[1], format(expireAt))

redis.call('ZADD', KEYS[2], format(expireAt), ARGV[1])
redis.call('ZREMRANGEBYSCORE', KEYS[2], '-inf', '(' .. format(now))
local latest = redis.call('ZRANGE', KEYS[2], -1, -1, 'WITHSCORES')
redis.call('PEXPIREAT', KEYS[2], format(tonumber(latest[2])))

return 1
