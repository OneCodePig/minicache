package com.hmdp.utils.minicache.test;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.test
 * @Author: Max
 * @CreateTime: 2026-03-26  22:03
 * @Description:
 * @Version: 1.0
 */
import java.util.concurrent.*;

public class CallableDemo {
    public static void main(String[] args) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);

        Callable<String> task = () -> {
            Thread.sleep(1000);
            return "数据库查询结果";
        };

        Future<String> future = executor.submit(task);

        System.out.println("任务已提交，先做别的事");

        String result = future.get();
        System.out.println("拿到结果：" + result);

        executor.shutdown();
    }
}
