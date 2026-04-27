package com.hmdp.utils.minicache.eviction;

import com.hmdp.utils.minicache.CacheEntry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.eviction
 * @Author: Max
 * @CreateTime: 2026-03-26  08:05
 * @Description:
 * @Version: 1.0
 */
/**
 * LFU：最不经常使用
 *
 * 规则：
 * - 谁访问次数最少，谁先被淘汰
 */
public class LfuEvictionPolicy implements EvictionPolicy {

    @Override
    public String selectEvictKey(ConcurrentHashMap<String, CacheEntry> cache) {
        String evictKey = null;
        long minAccessCount = Long.MAX_VALUE;

        for (Map.Entry<String, CacheEntry> entry : cache.entrySet()) {
            CacheEntry cacheEntry = entry.getValue();

            // 如果发现过期数据，优先淘汰过期数据
            if (cacheEntry.isExpired()) {
                return entry.getKey();
            }

            if (cacheEntry.getAccessCount() < minAccessCount) {
                minAccessCount = cacheEntry.getAccessCount();
                evictKey = entry.getKey();
            }
        }

        return evictKey;
    }
}
