package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  10:44
 * @Description:
 * @Version: 1.0
 */

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * 过期功能测试
 * <p>
 * 测试点：
 * 1. TTL 到期后 get 是否返回 null（惰性删除）
 * 2. 定时清理线程是否会把过期 key 清掉
 */
public class MiniCacheExpireTest {
    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";


    public static void main(String[] args) throws Exception {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(10)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(1)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= 过期功能测试开始 =========");

        // 2 秒后过期
        cache.put("token", "abc123", 2000);

        System.out.println("token before expire = " + cache.get("token")); // 预期：abc123
        System.out.println("size before expire = " + cache.size());         // 预期：1

        Thread.sleep(2500);

        // 惰性删除：访问时发现过期，返回 null 并删除
        System.out.println("token after expire = " + cache.get("token"));   // 预期：null
        // 再等一会儿，给后台定时删除线程时间
        Thread.sleep(1500);

        System.out.println("size after expire = " + cache.size());          // 预期：0

        cache.shutdown();

        System.out.println("========= 过期功能测试结束 =========");
    }
}
