package com.hmdp.utils.minicache.config;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.config
 * @Author: Max
 * @CreateTime: 2026-03-26  09:08
 * @Description:
 * @Version: 1.0
 */
/**
 * SingleFlight：同一个 key 的并发请求合并
 *
 * 作用：
 * - 同一时刻，对于相同 key，只允许一个线程真正执行加载逻辑
 * - 其他线程等待第一个线程的结果
 *
 * 典型场景：
 * - 热点 key 失效后，多个线程同时回源查数据库
 * - 用 singleflight 避免数据库被重复打爆
 */
public class SingleFlight {
    /**
     * inFlight 表示“当前正在加载中的 key”
     *
     * key:   正在加载的缓存 key
     * value: 对应加载任务的 future 结果
     *
     * 为什么用 CompletableFuture？
     * - 第一个线程负责执行任务并 complete
     * - 其他线程直接等待已有 future 的结果即可
     */
    private final ConcurrentHashMap<String, CompletableFuture<Object>> inFlight = new ConcurrentHashMap<>();
    /**
     * 对某个 key 执行“只允许一个并发加载”的逻辑
     *
     * 逻辑：
     * 1. 先尝试把一个新的 future 放进 inFlight
     * 2. 如果放成功，说明当前线程是第一个线程，负责真正执行 task
     * 3. 如果放失败，说明已经有线程在处理这个 key 了，当前线程只需要等结果
     */
    public Object execute(String key, Callable<Object> task) {
        // 当前线程自己创建一个 future，准备尝试注册为“这个 key 的加载任务”
        CompletableFuture<Object> future = new CompletableFuture<>();
        // putIfAbsent 是原子操作：
        // - 如果 key 不存在，则放入 newFuture，并返回 null
        // - 如果 key 已存在，则返回已存在的 future
        CompletableFuture<Object> existing = inFlight.putIfAbsent(key, future);
        // existingFuture == null，说明当前线程抢到了执行权
        if (existing == null) {
            try {
                // 真正执行加载逻辑，比如查数据库
                Object result = task.call();

                // 执行成功后，把结果通知所有等待这个 future 的线程
                future.complete(result);
                return result;
            } catch (Exception e) {
                // 如果执行失败，也要把异常传播给等待线程
                future.completeExceptionally(e);
                throw new RuntimeException("SingleFlight task failed for key: " + key, e);
            } finally {
                // 无论成功失败，任务结束后都要清理 inFlight，避免内存泄漏
                inFlight.remove(key);
            }
        }
        // 走到这里，说明这个 key 已经有别的线程在加载了
        // 当前线程不再重复执行 task，而是等待那个线程的结果
        try {
            return existing.get();
        } catch (Exception e) {
            throw new RuntimeException("SingleFlight wait failed for key: " + key, e);
        }
    }
}
