package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  12:42
 * @Description:
 * @Version: 1.0
 */

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.io.File;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 覆盖：
 * 1. 基础读写
 * 2. TTL 过期
 * 3. 淘汰策略
 * 4. AOF 持久化与恢复
 * 5. SingleFlight
 */
public class MiniCacheAllInOneTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";
    public static void main(String[] args) throws Exception {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(3)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(true)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(1)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= 综合测试开始 =========");

        // 1. 基础读写
        cache.put("name", "binh");
        System.out.println("name = " + cache.get("name")); // 预期：binh

        // 2. TTL
        cache.put("city", "tokyo", 2000);
        System.out.println("city before expire = " + cache.get("city")); // 预期：tokyo
        Thread.sleep(2500);
        System.out.println("city after expire = " + cache.get("city"));  // 预期：null

        // 3. LRU 淘汰
        cache.put("A", "valueA");
        cache.put("B", "valueB");
        cache.get("A"); // A 最近使用
        cache.put("C", "valueC"); // 此时容量可能达到上限
        cache.put("D", "valueD"); // 触发淘汰

        System.out.println("A = " + cache.get("A"));
        System.out.println("B = " + cache.get("B"));
        System.out.println("C = " + cache.get("C"));
        System.out.println("D = " + cache.get("D"));

        // 4. AOF rewrite
        cache.rewriteAof();
        cache.shutdown();

        // 模拟重启恢复
        MiniCache newCache = new MiniCache(config);
        System.out.println("after restart - name = " + newCache.get("name"));

        // 5. SingleFlight
        AtomicInteger dbLoadCount = new AtomicInteger(0);
        ExecutorService executor = Executors.newFixedThreadPool(5);

        Callable<Object> task = () -> newCache.getOrLoad("hotKey", 5000, () -> {
            dbLoadCount.incrementAndGet();
            Thread.sleep(1000);
            return "hotValue";
        });

        Future<?>[] futures = new Future[5];
        for (int i = 0; i < 5; i++) {
            futures[i] = executor.submit(task);
        }

        for (Future<?> future : futures) {
            System.out.println("hotKey result = " + future.get());
        }

        System.out.println("dbLoadCount = " + dbLoadCount.get()); // 预期：1

        executor.shutdown();
        newCache.shutdown();

        System.out.println("========= 综合测试结束 =========");
    }
}
