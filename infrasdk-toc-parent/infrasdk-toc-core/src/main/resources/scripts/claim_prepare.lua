-- 说明：从 Prepare 中原子“取出一批到期成员并删除”（抢占成功即 ZREM），返回已抢占的成员列表。
-- KEYS[1] = prepareKey
-- ARGV[1] = now (ms)
-- ARGV[2] = limit (批量上限)

local now   = tonumber(ARGV[1]) or 0
local limit = tonumber(ARGV[2]) or 500
if limit < 1 then limit = 1 end

-- 只取到期成员（<= now）
local jobs = redis.call('ZRANGEBYSCORE', KEYS[1], '-inf', now, 'LIMIT', 0, limit)
if #jobs == 0 then
  return {}
end

-- 抢占即删除，保证并发下不会被重复消费
for i = 1, #jobs do
  redis.call('ZREM', KEYS[1], jobs[i])
end

return jobs
