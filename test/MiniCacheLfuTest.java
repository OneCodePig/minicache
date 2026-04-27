package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  12:38
 * @Description:
 * @Version: 1.0
 */

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LfuEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * LFU 淘汰策略测试
 *
 * 场景：
 * - maxSize = 3
 * - 放入 A、B、C
 * - 访问 A 两次，访问 B 一次，C 不访问
 * - 再放入 D，应该淘汰访问次数最少的 C
 */
public class MiniCacheLfuTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) {
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(3)
                .setEvictionPolicy(new LfuEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= LFU 测试开始 =========");

        cache.put("A", "valueA");
        cache.put("B", "valueB");
        cache.put("C", "valueC");

        cache.get("A");
        cache.get("A");
        cache.get("B");

        // 新增 D，应该淘汰访问次数最少的 C
        cache.put("D", "valueD");

        System.out.println("A = " + cache.get("A")); // 预期：valueA
        System.out.println("B = " + cache.get("B")); // 预期：valueB
        System.out.println("C = " + cache.get("C")); // 预期：null
        System.out.println("D = " + cache.get("D")); // 预期：valueD

        cache.shutdown();

        System.out.println("========= LFU 测试结束 =========");
    }
}
