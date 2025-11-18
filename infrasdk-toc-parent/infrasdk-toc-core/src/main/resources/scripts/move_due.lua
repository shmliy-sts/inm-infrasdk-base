-- 说明：从 Store 有序集合里把 “score <= now” 的成员迁移到 Prepare（score=now），并返回本批迁移的成员列表。
-- KEYS[1] = storeKey
-- KEYS[2] = prepareKey
-- ARGV[1] = now (ms)
-- ARGV[2] = limit (批量上限)

local now   = tonumber(ARGV[1]) or 0
local limit = tonumber(ARGV[2]) or 500
if limit < 1 then limit = 1 end

-- 取出到期成员（带 LIMIT，避免一次拉太多）
local jobs = redis.call('ZRANGEBYSCORE', KEYS[1], '-inf', now, 'LIMIT', 0, limit)
if #jobs == 0 then
  return {}
end

-- 迁移：store ZREM；prepare ZADD(now)
for i = 1, #jobs do
  local j = jobs[i]
  redis.call('ZREM', KEYS[1], j)
  redis.call('ZADD', KEYS[2], now, j)
end

return jobs
