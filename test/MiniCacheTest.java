package com.hmdp.utils.minicache.test;

import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.util.concurrent.TimeUnit;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  08:05
 * @Description:
 * @Version: 1.0
 */
public class MiniCacheTest {
    public static void main(String[] args) throws Exception {
        CacheConfig config = new CacheConfig()
                .setMaxSize(3)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(true)
                .setAofFilePath("src/main/java/com/hmdp/utils/minicache/data/appendonly.aof")
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        cache.put("name", "binh");
        cache.put("city", "tokyo", 3000);
        cache.put("job", "developer");
        System.out.println("name = " + cache.get("name"));
        System.out.println("city = " + cache.get("city"));

        Thread.sleep(4000);
        System.out.println("city after expire = " + cache.get("city"));

        cache.put("k1", "v1");
        cache.put("k2", "v2");
        System.out.println("size = " + cache.size());

        cache.rewriteAof();
        cache.shutdown();
    }
}
