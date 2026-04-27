package com.hmdp.utils.minicache.eviction;

import com.hmdp.utils.minicache.CacheEntry;

import java.util.concurrent.ConcurrentHashMap;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.eviction
 * @Author: Max
 * @CreateTime: 2026-03-26  08:04
 * @Description:
 * @Version: 1.0
 */
public interface EvictionPolicy {
    String selectEvictKey(ConcurrentHashMap<String, CacheEntry> cache);
}
