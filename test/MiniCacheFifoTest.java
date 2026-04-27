package com.hmdp.utils.minicache.test;

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.FifoEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  12:39
 * @Description:
 * @Version: 1.0
 */

/**
 * FIFO 淘汰策略测试
 * <p>
 * 场景：
 * - maxSize = 3
 * - 先放 A、B、C
 * - 再放 D
 * - 应该淘汰最早进入缓存的 A
 */
public class MiniCacheFifoTest {
    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(3)
                .setEvictionPolicy(new FifoEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= FIFO 测试开始 =========");

        cache.put("A", "valueA");
        cache.put("B", "valueB");
        cache.put("C", "valueC");
        cache.put("D", "valueD");

        System.out.println("A = " + cache.get("A")); // 预期：null
        System.out.println("B = " + cache.get("B")); // 预期：valueB
        System.out.println("C = " + cache.get("C")); // 预期：valueC
        System.out.println("D = " + cache.get("D")); // 预期：valueD

        cache.shutdown();

        System.out.println("========= FIFO 测试结束 =========");
    }
}
