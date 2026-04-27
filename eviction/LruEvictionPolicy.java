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
 * LRU：最近最少使用
 *
 * 规则：
 * - 谁最久没有被访问，谁先被淘汰
 */
public class LruEvictionPolicy implements EvictionPolicy {

    @Override
    public String selectEvictKey(ConcurrentHashMap<String, CacheEntry> cache) {
        String evictKey = null;
        long oldestAccessOrder = Long.MAX_VALUE;

        for (Map.Entry<String, CacheEntry> entry : cache.entrySet()) {
            CacheEntry cacheEntry = entry.getValue();

            // 如果发现过期数据，优先淘汰过期数据
            if (cacheEntry.isExpired()) {
                return entry.getKey();
            }

            if (cacheEntry.getLastAccessOrder() < oldestAccessOrder) {
                oldestAccessOrder = cacheEntry.getLastAccessOrder();
                evictKey = entry.getKey();
            }
        }

        return evictKey;
    }
}
