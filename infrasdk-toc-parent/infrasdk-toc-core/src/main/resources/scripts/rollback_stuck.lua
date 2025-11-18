-- 说明：将 Prepare 中 “score <= cutoff” 的滞留成员回滚到 Store（score=retryScore）。
-- KEYS[1] = prepareKey
-- KEYS[2] = storeKey
-- ARGV[1] = cutoff (ms)  —— 判定为滞留的截止时间（一般 now - prepareTimeoutMs）
-- ARGV[2] = retryScore (ms) —— 回滚后写入 store 的分数（一般 now+1000，或不早于原 actionTime）
-- ARGV[3] = limit (批量上限)

local cutoff     = tonumber(ARGV[1]) or 0
local retryScore = tonumber(ARGV[2]) or 0
local limit      = tonumber(ARGV[3]) or 500
if limit < 1 then limit = 1 end

-- 找到滞留成员（<= cutoff）
local jobs = redis.call('ZRANGEBYSCORE', KEYS[1], '-inf', cutoff, 'LIMIT', 0, limit)
if #jobs == 0 then
  return {}
end

-- 回滚：prepare ZREM；store ZADD(retryScore)
for i = 1, #jobs do
  local j = jobs[i]
  redis.call('ZREM', KEYS[1], j)
  redis.call('ZADD', KEYS[2], retryScore, j)
end

return jobs
