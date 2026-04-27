package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  12:41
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
 * SingleFlight 测试
 *
 * 测试点：
 * 1. 多线程同时查同一个 key
 * 2. loader 只执行一次
 * 3. 所有线程都拿到同样的结果
 */
public class MiniCacheSingleFlightTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) throws Exception {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(100)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= SingleFlight 测试开始 =========");

        // 用来模拟“数据库被查询了几次”
        AtomicInteger dbLoadCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(10);

        Callable<Object> task = () -> cache.getOrLoad("user:1", 5000, () -> {
            // 模拟数据库查询
            dbLoadCount.incrementAndGet();

            // 故意 sleep，让多个线程更容易并发重叠
            Thread.sleep(1000);

            return "mock-user-data";
        });

        Future<?>[] futures = new Future[10];

        for (int i = 0; i < 10; i++) {
            futures[i] = executor.submit(task);
        }

        for (Future<?> future : futures) {
            System.out.println("result = " + future.get()); // 预期：都是 mock-user-data
        }

        // 关键验证点：理论上应该只查一次“数据库”
        System.out.println("dbLoadCount = " + dbLoadCount.get()); // 预期：1

        executor.shutdown();
        cache.shutdown();

        System.out.println("========= SingleFlight 测试结束 =========");
    }
}
