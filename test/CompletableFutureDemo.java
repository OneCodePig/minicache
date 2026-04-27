package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  22:03
 * @Description:
 * @Version: 1.0
 */
import java.util.concurrent.CompletableFuture;

public class CompletableFutureDemo {
    public static void main(String[] args) throws Exception {
        CompletableFuture<String> future = new CompletableFuture<>();

        new Thread(() -> {
            try {
                Thread.sleep(1000);
                future.complete("异步完成");
            } catch (Exception e) {
                future.completeExceptionally(e);
            }
        }).start();

        System.out.println("等待结果...");
        System.out.println("结果：" + future.get());
    }
}
