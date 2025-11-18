-- 文件：scripts/reschedule.lua
-- 说明：用于“改时间/取消后重排”场景。先从旧的 store/prepare 清理该 member，再按 newScore 加入新的 store。
-- KEYS[1] = oldStoreKey
-- KEYS[2] = oldPrepareKey
-- KEYS[3] = newStoreKey
-- ARGV[1] = member (jobId)
-- ARGV[2] = newScore (ms)

local member   = ARGV[1]
local newScore = tonumber(ARGV[2]) or 0

-- 清理旧位置
redis.call('ZREM', KEYS[1], member)
redis.call('ZREM', KEYS[2], member)

-- 加入新位置（注意：newStoreKey 要按 newScore 所在“桶”来构）
redis.call('ZADD', KEYS[3], newScore, member)

return 1
