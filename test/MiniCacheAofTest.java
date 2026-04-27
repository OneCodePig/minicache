package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  12:40
 * @Description:
 * @Version: 1.0
 */

import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.eviction.LruEvictionPolicy;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * AOF 持久化与恢复测试
 *
 * 测试点：
 * 1. put/remove/clear 是否会写入 AOF
 * 2. 重建 MiniCache 后，是否能从 AOF 恢复数据
 * 3. rewriteAof 是否能正常执行
 */
public class MiniCacheAofTest {

    private static final String TEST_AOF_PATH = "src/main/java/com/hmdp/utils/minicache/data/test-appendonly.aof";

    public static void main(String[] args) throws Exception {
        // 先删除旧文件，保证测试环境干净
        new File(TEST_AOF_PATH).delete();

        System.out.println("========= AOF 测试开始 =========");

        // 第一次启动：写入数据
        CacheConfig config1 = new CacheConfig()
                .setMaxSize(10)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(true)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(1)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache1 = new MiniCache(config1);

        cache1.put("name", "binh");
        cache1.put("city", "tokyo");
        cache1.put("job", "developer", 5000);

        System.out.println("first run - name = " + cache1.get("name")); // 预期：binh
        System.out.println("first run - city = " + cache1.get("city")); // 预期：tokyo
        System.out.println("first run - job = " + cache1.get("job"));   // 预期：developer

        // 删除一个 key，验证 remove 命令也会写 AOF
        cache1.remove("city");

        // 触发 rewrite
        cache1.rewriteAof();

        cache1.shutdown();

        // 第二次启动：模拟服务重启，从 AOF 恢复
        CacheConfig config2 = new CacheConfig()
                .setMaxSize(10)
                .setEvictionPolicy(new LruEvictionPolicy())
                .setEnableAof(true)
                .setAofFilePath(TEST_AOF_PATH)
                .setCleanInterval(1)
                .setCleanIntervalUnit(TimeUnit.SECONDS);

        MiniCache cache2 = new MiniCache(config2);

        System.out.println("after restart - name = " + cache2.get("name")); // 预期：binh
        System.out.println("after restart - city = " + cache2.get("city")); // 预期：null
        System.out.println("after restart - job = " + cache2.get("job"));   // 预期：developer

        cache2.shutdown();

        System.out.println("========= AOF 测试结束 =========");
    }
}
