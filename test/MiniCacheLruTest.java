package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  10:48
 * @Description:
 * @Version: 1.0
 */

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * LRU 淘汰策略测试
 *
 * 场景：
 * - maxSize = 3
 * - 放入 A、B、C
 * - 访问 A，让 A 变成“最近使用”
 * - 再放入 D，应该淘汰最久未访问的 B
 */
public class MiniCacheLruTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) throws InterruptedException {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(3)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= LRU 测试开始 =========");

        cache.put("A", "valueA");
        cache.put("B", "valueB");
        cache.put("C", "valueC");
        // 访问 A，让 A 变成最近使用
        cache.get("A");
        // 新增 D，应该淘汰 B
        cache.put("D", "valueD");

        System.out.println("A = " + cache.get("A")); // 预期：valueA
        System.out.println("B = " + cache.get("B")); // 预期：null
        System.out.println("C = " + cache.get("C")); // 预期：valueC
        System.out.println("D = " + cache.get("D")); // 预期：valueD

        cache.shutdown();

        System.out.println("========= LRU 测试结束 =========");
    }
}
