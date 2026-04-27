package com.hmdp.utils.minicache.test;

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  09:47
 * @Description:
 * @Version: 1.0
 */
/**
 * 测试 singleflight 是否生效
 *
 * 思路：
 * - 10 个线程同时查询同一个 key
 * - 如果没有 singleflight，理论上会触发 10 次 loader
 * - 如果有 singleflight，理论上只会触发 1 次 loader
 */
public class SingleFlightTest {
    public static void main(String[] args) throws Exception {
        CacheConfig config = new CacheConfig()
                .setMaxSize(100)
                .setAofFilePath("src/main/java/com/hmdp/utils/minicache/data/appendonly.aof")
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(true);

        MiniCache cache = new MiniCache(config);

        /**
         * 模拟“数据库查询次数”
         * 最终如果 singleflight 生效，这个值应该接近 1
         */
        AtomicInteger dbCount = new AtomicInteger(0);
        ExecutorService executor = Executors.newFixedThreadPool(10);

        Callable<Object> task = () -> cache.getOrLoad("user:1", 5000, () -> {
            dbCount.incrementAndGet();
            Thread.sleep(1000);
            return "mock-user-data";
        });

        Future<?>[] futures = new Future[10];
        for (int i = 0; i < 10; i++) {
            futures[i] = executor.submit(task);
        }

        for (Future<?> future : futures) {
            System.out.println(future.get());
        }

        System.out.println("db load count = " + dbCount.get());

        executor.shutdown();
        cache.shutdown();
    }
}
