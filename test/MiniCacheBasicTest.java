package com.hmdp.utils.minicache.test;

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  10:42
 * @Description:
 * @Version: 1.0
 */
/**
 * 基础功能测试
 *
 * 测试点：
 * 1. put / get 是否正常
 * 2. remove 是否生效
 * 3. clear 是否生效
 */
public class MiniCacheBasicTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) {
        // 删除旧测试文件，避免历史数据干扰
        new File(TEST_AOF_PATH).delete();

        CacheConfig config = new CacheConfig()
                .setMaxSize(10)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(false)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(2)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache = new MiniCache(config);

        System.out.println("========= 基础功能测试开始 =========");

        cache.put("name", "binh");
        cache.put("city", "tokyo");

        System.out.println("name = " + cache.get("name")); // 预期：binh
        System.out.println("city = " + cache.get("city")); // 预期：tokyo
        System.out.println("size = " + cache.size());      // 预期：2

        cache.remove("city");
        System.out.println("city after remove = " + cache.get("city")); // 预期：null
        System.out.println("size after remove = " + cache.size());      // 预期：1

        cache.clear();
        System.out.println("name after clear = " + cache.get("name"));  // 预期：null
        System.out.println("size after clear = " + cache.size());       // 预期：0

        cache.shutdown();

        System.out.println("========= 基础功能测试结束 =========");
    }
}
