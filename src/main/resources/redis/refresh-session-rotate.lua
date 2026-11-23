-- 제출된 Refresh 토큰을 판정하고 회전한다. Redis는 스크립트를 한 번에 하나만 실행하므로
-- 같은 토큰으로 동시에 요청해도 ROTATED는 한 요청만 받는다.
-- KEYS[1]: 세션 키
-- ARGV: 세션 ID, 제출된 토큰 해시, 새 토큰 해시, 유휴 TTL(ms), 재시도 유예 시간(ms)
-- 반환: { 상태, 사용자 ID }. 상태는 ROTATED, GRACE, REUSE_DETECTED, NOT_FOUND

local function format(value)
  return string.format('%.0f', value)
end

local fields = redis.call('HMGET', KEYS[1],
  'userId', 'currentHash', 'previousHash', 'rotatedAt', 'absoluteAt')
local userId, currentHash, previousHash, rotatedAt, absoluteAt =
  fields[1], fields[2], fields[3], fields[4], fields[5]

if not userId then
  return { 'NOT_FOUND', '' }
end

local indexKey = 'auth:user:' .. userId .. ':sessions'
local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)

if ARGV[2] == currentHash then
  local expireAt = math.min(now + tonumber(ARGV[4]), tonumber(absoluteAt))
  redis.call('HSET', KEYS[1],
    'previousHash', currentHash,
    'currentHash', ARGV[3],
    'rotatedAt', format(now))
  redis.call('PEXPIREAT', KEYS[1], format(expireAt))

  redis.call('ZADD', indexKey, format(expireAt), ARGV[1])
  redis.call('ZREMRANGEBYSCORE', indexKey, '-inf', '(' .. format(now))
  local latest = redis.call('ZRANGE', indexKey, -1, -1, 'WITHSCORES')
  redis.call('PEXPIREAT', indexKey, format(tonumber(latest[2])))
  return { 'ROTATED', userId }
end

if previousHash and ARGV[2] == previousHash and now - tonumber(rotatedAt) < tonumber(ARGV[5]) then
  return { 'GRACE', userId }
end

redis.call('DEL', KEYS[1])
redis.call('ZREM', indexKey, ARGV[1])
return { 'REUSE_DETECTED', userId }
